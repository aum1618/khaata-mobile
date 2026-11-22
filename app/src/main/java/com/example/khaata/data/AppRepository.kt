package com.example.khaata.data

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AuthResult { Success, InvalidCredentials, EmailTaken, Inactive, Offline, Error }

enum class Relation { NONE, REQUEST_SENT, REQUEST_RECEIVED, CONNECTED }

sealed interface FriendLookup {
    data object NotFound : FriendLookup
    /** No connection and nothing cached for that email. */
    data object Offline : FriendLookup
    data class Found(val account: Account, val relation: Relation) : FriendLookup
}

/** What the bill editor hands over when the user saves. */
data class BillDraft(
    val title: String,
    val amount: Double,
    val notes: String,
    val payerId: String,
    val splitType: SplitType,
    val inputs: Map<String, Double>,
    val shares: Map<String, Double>,
)

/**
 * Firebase-backed data layer. Everything the UI needs goes through here.
 *
 * - **Offline:** Firestore's persistent cache serves reads and queues writes. Writes here are
 *   deliberately *not* awaited (a Firestore write task only completes once the server acks it, which
 *   never happens offline); the local snapshot listeners already reflect them instantly and the SDK
 *   uploads them when the connection returns.
 * - **Shared bills:** a bill lists its `participants`; every participant may edit or delete it.
 * - **Push:** actions drop a doc in `notifications/`; the Node server in `/server` turns those into FCM pushes.
 */
object AppRepository {
    private const val USERS = "users"
    private const val BILLS = "bills"
    private const val FRIENDSHIPS = "friendships"
    private const val SETTLEMENTS = "settlements"
    private const val NOTIFICATIONS = "notifications"
    private const val DEVICES = "devices"

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = firestoreSettings {
                setLocalCacheSettings(persistentCacheSettings { setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED) })
            }
        }
    }
    private val users get() = db.collection(USERS)

    private val _state = MutableStateFlow(emptyState(null))
    val state: StateFlow<AppState> = _state.asStateFlow()

    /** One-shot, user-facing confirmations (shown as snackbars). */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun announce(message: String) = toast(message)

    private fun toast(message: String) {
        _messages.tryEmit(message)
    }

    private fun emptyState(uid: String?) = AppState(
        accounts = emptyList(), currentUserId = uid, links = emptyList(), bills = emptyList(), settlements = emptyList(),
    )

    private val currentId: String get() = auth.currentUser?.uid.orEmpty()
    private fun today(): String = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    private fun pairId(a: String, b: String) = listOf(a, b).sorted().joinToString("_")

    // region Session & live data

    private var sessionUid: String? = null
    private val registrations = mutableListOf<ListenerRegistration>()
    private val profileListeners = mutableMapOf<String, ListenerRegistration>()
    private var allUsersListener: ListenerRegistration? = null

    private var me: Account? = null
    private var myCurrency: Currency = Currency.PKR
    private var friendships: List<DocumentSnapshot> = emptyList()
    private var bills: List<Bill> = emptyList()
    private var settlements: List<Settlement> = emptyList()
    private val profiles = mutableMapOf<String, Account>()
    private val allUsers = mutableMapOf<String, Account>()

    private val loaded = MutableStateFlow<Set<String>>(emptySet())
    private var loadError: Exception? = null

    /** Call once from [android.app.Application.onCreate]. */
    fun init(@Suppress("UNUSED_PARAMETER") context: Context) {
        auth.currentUser?.uid?.let { startSession(it) }
        auth.addAuthStateListener { fa ->
            val uid = fa.currentUser?.uid
            if (uid != sessionUid) {
                if (uid == null) stopSession() else startSession(uid)
            }
        }
    }

    private fun startSession(uid: String) {
        stopSession()
        sessionUid = uid
        _state.value = emptyState(uid)

        registrations += users.document(uid).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener fail(err)
            loaded.update { it + "me" }
            if (snap != null && snap.exists()) {
                val account = snap.toAccount()
                me = account
                myCurrency = runCatching { Currency.valueOf(snap.getString("currency").orEmpty()) }.getOrDefault(Currency.PKR)
                if (!account.active) {
                    toast("Your account was deactivated.")
                    logoutNow()
                    return@addSnapshotListener
                }
                syncEmail(snap)
                if (account.role == Role.ADMIN) startAllUsers() else stopAllUsers()
            } else {
                me = null
            }
            publish()
        }
        registrations += db.collection(FRIENDSHIPS).whereArrayContains("members", uid).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener fail(err)
            friendships = snap?.documents.orEmpty()
            loaded.update { it + "friends" }
            syncProfiles()
            publish()
        }
        registrations += db.collection(BILLS).whereArrayContains("participants", uid).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener fail(err)
            bills = snap?.documents.orEmpty().mapNotNull { it.toBill() }.sortedByDescending { it.createdAt }
            loaded.update { it + "bills" }
            syncProfiles()
            publish()
        }
        registrations += db.collection(SETTLEMENTS).whereArrayContains("members", uid).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener fail(err)
            settlements = snap?.documents.orEmpty().mapNotNull { it.toSettlement() }
            loaded.update { it + "settlements" }
            syncProfiles()
            publish()
        }
        registerCurrentToken()
    }

    private fun stopSession() {
        registrations.forEach { it.remove() }
        registrations.clear()
        profileListeners.values.forEach { it.remove() }
        profileListeners.clear()
        stopAllUsers()
        sessionUid = null
        me = null
        friendships = emptyList()
        bills = emptyList()
        settlements = emptyList()
        profiles.clear()
        loaded.value = emptySet()
        loadError = null
        _state.value = emptyState(null)
    }

    private fun fail(error: Exception) {
        loadError = error
        loaded.update { it + "error" }
    }

    private fun startAllUsers() {
        if (allUsersListener != null) return
        allUsersListener = users.addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            allUsers.clear()
            snap.documents.forEach { allUsers[it.id] = it.toAccount() }
            publish()
        }
    }

    private fun stopAllUsers() {
        allUsersListener?.remove()
        allUsersListener = null
        allUsers.clear()
    }

    /** Keeps exactly one profile listener per person who appears in my friendships, bills or settlements. */
    private fun syncProfiles() {
        val uid = sessionUid ?: return
        val needed = buildSet {
            friendships.forEach { addAll(it.members()) }
            bills.forEach { b -> add(b.payerId); addAll(b.shares.keys) }
            settlements.forEach { add(it.ownerId); add(it.friendId) }
            remove(uid)
        }
        (profileListeners.keys - needed).forEach { id ->
            profileListeners.remove(id)?.remove()
            profiles.remove(id)
        }
        (needed - profileListeners.keys).forEach { id ->
            profileListeners[id] = users.document(id).addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) profiles[id] = snap.toAccount() else profiles.remove(id)
                publish()
            }
        }
    }

    private fun publish() {
        val uid = sessionUid ?: return
        val accounts = LinkedHashMap<String, Account>()
        accounts.putAll(profiles)
        accounts.putAll(allUsers)
        me?.let { accounts[uid] = it }
        val links = friendships.mapNotNull { doc ->
            val other = doc.members().firstOrNull { it != uid } ?: return@mapNotNull null
            val status = when {
                doc.getString("status") == "accepted" -> FriendStatus.CONNECTED
                doc.getString("requesterId") == uid -> FriendStatus.REQUEST_SENT
                else -> FriendStatus.REQUEST_RECEIVED
            }
            FriendLink(uid, other, status)
        }
        _state.value = AppState(
            accounts = accounts.values.sortedBy { it.name.lowercase() },
            currentUserId = uid,
            links = links,
            bills = bills,
            settlements = settlements,
            currency = myCurrency,
        )
    }

    /** If the sign-in email changed (after verifying a new one), mirror it into the profile doc. */
    private fun syncEmail(snap: DocumentSnapshot) {
        val authEmail = auth.currentUser?.email ?: return
        if (!authEmail.equals(snap.getString("email"), ignoreCase = false)) {
            snap.reference.update(mapOf("email" to authEmail, "emailLower" to authEmail.lowercase())).ignoreResult()
        }
    }

    private fun DocumentSnapshot.members(): List<String> =
        (get("members") as? List<*>)?.filterIsInstance<String>().orEmpty()

    private fun DocumentSnapshot.toAccount() = Account(
        id = id,
        name = getString("name").orEmpty(),
        email = getString("email").orEmpty(),
        role = if (getString("role") == "ADMIN") Role.ADMIN else Role.USER,
        active = getBoolean("active") != false,
        photo = getString("photoBase64")?.takeIf { it.isNotBlank() },
    )

    private fun DocumentSnapshot.numberMap(key: String): Map<String, Double> =
        (get(key) as? Map<*, *>).orEmpty().entries.mapNotNull { (k, v) ->
            val id = k as? String
            val n = (v as? Number)?.toDouble()
            if (id != null && n != null) id to n else null
        }.toMap()

    private fun DocumentSnapshot.toBill(): Bill? {
        val payer = getString("payerId") ?: return null
        return Bill(
            id = id,
            title = getString("title").orEmpty(),
            amount = getDouble("amount") ?: 0.0,
            notes = getString("notes").orEmpty(),
            date = getString("date").orEmpty(),
            payerId = payer,
            splitType = runCatching { SplitType.valueOf(getString("splitType").orEmpty()) }.getOrDefault(SplitType.EQUAL),
            inputs = numberMap("inputs"),
            shares = numberMap("shares"),
            createdAt = getLong("createdAt") ?: 0L,
        )
    }

    private fun DocumentSnapshot.toSettlement(): Settlement? {
        val owner = getString("ownerId") ?: return null
        val friend = getString("friendId") ?: return null
        return Settlement(owner, friend, getDouble("amount") ?: return null, id)
    }

    /** Fire-and-forget: the local cache already has the change; only warn if the server later rejects it. */
    private fun Task<*>.ignoreResult(failure: String = "Couldn't sync that change. It was not saved.") {
        addOnFailureListener { toast(failure) }
    }

    // endregion

    // region Auth

    suspend fun login(email: String, password: String): AuthResult = try {
        val user = auth.signInWithEmailAndPassword(email.trim(), password).await().user
            ?: return AuthResult.Error
        val doc = runCatching { users.document(user.uid).get().await() }.getOrNull()
        when {
            doc != null && doc.exists() && doc.getBoolean("active") == false -> {
                logoutNow()
                AuthResult.Inactive
            }
            doc != null && !doc.exists() -> {
                createProfile(user, user.email.orEmpty().substringBefore('@'))
                AuthResult.Success
            }
            else -> AuthResult.Success
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        when (e) {
            is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException -> AuthResult.InvalidCredentials
            is FirebaseNetworkException -> AuthResult.Offline
            else -> AuthResult.Error
        }
    }

    suspend fun signUp(name: String, email: String, password: String): AuthResult = try {
        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: return AuthResult.Error
        createProfile(user, name.trim())
        AuthResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        when (e) {
            is FirebaseAuthUserCollisionException -> AuthResult.EmailTaken
            is FirebaseNetworkException -> AuthResult.Offline
            else -> AuthResult.Error
        }
    }

    private fun createProfile(user: FirebaseUser, name: String) {
        val email = user.email.orEmpty()
        users.document(user.uid).set(
            mapOf(
                "name" to name,
                "email" to email,
                "emailLower" to email.lowercase(),
                "role" to Role.USER.name,
                "active" to true,
                "currency" to Currency.PKR.name,
                "createdAt" to System.currentTimeMillis(),
            ),
        ).ignoreResult("Couldn't create your profile yet. It will retry when you're online.")
    }

    /** Signs out without any ceremony (used when an account gets deactivated). */
    private fun logoutNow() {
        runCatching { FirebaseMessaging.getInstance().deleteToken() }
        auth.signOut()
    }

    suspend fun logout() {
        val uid = currentId
        // Best effort: drop this device's push token so the previous user stops receiving pushes here.
        withTimeoutOrNull(1_500) {
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                users.document(uid).collection(DEVICES).document(token).delete().await()
            }
        }
        logoutNow()
        toast("Signed out. You are logged out.")
    }

    /** Returns an error message, or null on success. */
    suspend fun deleteAccount(password: String): String? {
        val user = auth.currentUser ?: return "Please log in again"
        return try {
            user.reauthenticate(EmailAuthProvider.getCredential(user.email.orEmpty(), password)).await()
            val uid = user.uid
            val batch = db.batch()
            db.collection(FRIENDSHIPS).whereArrayContains("members", uid).get().await().forEach { batch.delete(it.reference) }
            users.document(uid).collection(DEVICES).get().await().forEach { batch.delete(it.reference) }
            batch.delete(users.document(uid))
            batch.commit().await()
            user.delete().await()
            toast("Account deleted. Your data is gone.")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            when (e) {
                is FirebaseAuthInvalidCredentialsException -> "Password is incorrect"
                is FirebaseNetworkException -> "You need a connection to delete your account"
                else -> "Couldn't delete the account. Try again"
            }
        }
    }

    // endregion

    // region Data loading

    /** Waits for the first snapshots (cache is fine when offline). Throws if a listener was rejected. */
    suspend fun loadDashboard() {
        if (sessionUid == null) throw IllegalStateException("Not signed in")
        withTimeoutOrNull(8_000) {
            loaded.first { it.containsAll(listOf("me", "friends", "bills", "settlements")) || "error" in it }
        }
        loadError?.let { throw it }
    }

    // endregion

    // region Friends

    suspend fun lookupFriend(email: String): FriendLookup {
        val snap = try {
            users.whereEqualTo("emailLower", email.trim().lowercase()).limit(2).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return FriendLookup.Offline
        }
        val doc = snap.documents.firstOrNull { it.id != currentId }
            ?: return if (snap.metadata.isFromCache) FriendLookup.Offline else FriendLookup.NotFound
        val relation = when (_state.value.links.firstOrNull { it.otherId == doc.id }?.status) {
            FriendStatus.CONNECTED -> Relation.CONNECTED
            FriendStatus.REQUEST_SENT -> Relation.REQUEST_SENT
            FriendStatus.REQUEST_RECEIVED -> Relation.REQUEST_RECEIVED
            null -> Relation.NONE
        }
        return FriendLookup.Found(doc.toAccount(), relation)
    }

    fun sendFriendRequest(accountId: String) {
        val batch = db.batch()
        batch.set(
            db.collection(FRIENDSHIPS).document(pairId(currentId, accountId)),
            mapOf(
                "members" to listOf(currentId, accountId),
                "requesterId" to currentId,
                "status" to "pending",
                "createdAt" to System.currentTimeMillis(),
            ),
        )
        batch.push(accountId, "friend_request", "New friend request", "${myFirstName()} wants to split bills with you")
        batch.commit().ignoreResult("Couldn't send the request. Try again")
        toast("Request sent. Waiting for a reply.")
    }

    fun respondToRequest(accountId: String, accept: Boolean) {
        val ref = db.collection(FRIENDSHIPS).document(pairId(currentId, accountId))
        if (accept) {
            val batch = db.batch()
            batch.update(ref, "status", "accepted")
            batch.push(accountId, "friend_accepted", "Request accepted", "${myFirstName()} accepted your friend request")
            batch.commit().ignoreResult()
            toast("Friend added. You two are linked.")
        } else {
            ref.delete().ignoreResult()
            toast("Request declined. Request removed.")
        }
    }

    fun settleUp(friendId: String) {
        val balance = _state.value.balanceWith(friendId)
        if (balance == 0.0) return
        val batch = db.batch()
        batch.set(
            db.collection(SETTLEMENTS).document(),
            mapOf(
                "ownerId" to currentId,
                "friendId" to friendId,
                "amount" to -balance,
                "members" to listOf(currentId, friendId),
                "createdAt" to System.currentTimeMillis(),
            ),
        )
        batch.push(
            friendId, "settled", "Settled up",
            "${myFirstName()} settled up with you (${Money.format(balance, _state.value.currency)})",
        )
        batch.commit().ignoreResult()
        toast("Settlement logged. Balance updated.")
    }

    // endregion

    // region Bills

    /** Any participant may create, edit or delete a bill; there is no owner. */
    fun saveBill(draft: BillDraft, editingId: String?) {
        val ref = editingId?.let { db.collection(BILLS).document(it) } ?: db.collection(BILLS).document()
        val participants = (draft.shares.keys + draft.payerId).toList()
        val fields = mutableMapOf<String, Any>(
            "title" to draft.title,
            "amount" to draft.amount,
            "notes" to draft.notes,
            "payerId" to draft.payerId,
            "splitType" to draft.splitType.name,
            "inputs" to draft.inputs,
            "shares" to draft.shares,
            "participants" to participants,
            "updatedBy" to currentId,
            "updatedAt" to System.currentTimeMillis(),
        )
        val batch = db.batch()
        if (editingId == null) {
            fields["date"] = today()
            fields["createdAt"] = System.currentTimeMillis()
            batch.set(ref, fields)
        } else {
            batch.update(ref, fields)
        }
        val verb = if (editingId == null) "added" else "updated"
        val currency = _state.value.currency
        participants.filter { it != currentId }.forEach { id ->
            val share = draft.shares[id]?.let { " · your share is ${Money.format(it, currency)}" }.orEmpty()
            batch.push(id, if (editingId == null) "bill_created" else "bill_updated", draft.title, "${myFirstName()} $verb this bill$share", ref.id)
        }
        batch.commit().ignoreResult("Couldn't save the bill. Try again")
        toast(if (editingId == null) "Bill created. Saved and ready." else "Bill updated. Saved and ready.")
    }

    fun deleteBill(id: String) {
        val bill = _state.value.bills.firstOrNull { it.id == id }
        val batch = db.batch()
        batch.delete(db.collection(BILLS).document(id))
        bill?.let { b ->
            (b.shares.keys + b.payerId).filter { it != currentId }.forEach {
                batch.push(it, "bill_deleted", b.title, "${myFirstName()} deleted this bill")
            }
        }
        batch.commit().ignoreResult("Couldn't delete the bill. Try again")
        toast("Bill deleted. That bill is gone.")
    }

    // endregion

    // region Profile & settings

    /** Returns an error message, or null on success. */
    suspend fun updateProfile(name: String, email: String): String? {
        val user = auth.currentUser ?: return "Please log in again"
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        users.document(user.uid).update("name", cleanName).ignoreResult()
        if (!cleanEmail.equals(user.email, ignoreCase = true)) {
            try {
                // The new address only becomes active after the user clicks the link in their inbox.
                user.verifyBeforeUpdateEmail(cleanEmail).await()
                toast("Check $cleanEmail to confirm the new email.")
                return null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return when (e) {
                    is FirebaseAuthUserCollisionException -> "That email is already in use"
                    is FirebaseAuthRecentLoginRequiredException -> "Log out and back in to change your email"
                    is FirebaseNetworkException -> "You need a connection to change your email"
                    else -> "Couldn't change the email"
                }
            }
        }
        toast("Profile updated. Name saved.")
        return null
    }

    /** Pass null to remove the picture. */
    fun updatePhoto(base64: String?) {
        users.document(currentId).update("photoBase64", base64 ?: "").ignoreResult()
        toast(if (base64 == null) "Photo removed. Back to initials." else "Photo updated. Looking good.")
    }

    /** Returns an error message, or null on success. */
    suspend fun changePassword(current: String, new: String): String? {
        val user = auth.currentUser ?: return "Please log in again"
        return try {
            user.reauthenticate(EmailAuthProvider.getCredential(user.email.orEmpty(), current)).await()
            user.updatePassword(new).await()
            toast("Password updated. Password changed.")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            when (e) {
                is FirebaseAuthInvalidCredentialsException -> "Current password is incorrect"
                is FirebaseNetworkException -> "You need a connection to change your password"
                else -> "Couldn't change the password"
            }
        }
    }

    fun setCurrency(currency: Currency) {
        users.document(currentId).update("currency", currency.name).ignoreResult()
    }

    /** A JSON snapshot of everything the signed-in user can see. */
    fun exportJson(): String {
        val s = _state.value
        val name = { id: String -> s.accountOf(id)?.name ?: id }
        return JSONObject().apply {
            put("exportedAt", System.currentTimeMillis())
            put("account", JSONObject().put("name", s.me?.name).put("email", s.me?.email))
            put("currency", s.currency.code)
            put("friends", JSONArray(s.friends.map { JSONObject().put("name", it.name).put("email", it.email).put("balance", s.balanceWith(it.id)) }))
            put("bills", JSONArray(s.myBills.map { b ->
                JSONObject()
                    .put("title", b.title).put("amount", b.amount).put("date", b.date).put("notes", b.notes)
                    .put("paidBy", name(b.payerId)).put("split", b.splitType.label)
                    .put("shares", JSONObject(b.shares.mapKeys { name(it.key) }))
            }))
            put("settlements", JSONArray(s.settlements.map {
                JSONObject().put("from", name(it.ownerId)).put("with", name(it.friendId)).put("amount", it.amount)
            }))
        }.toString(2)
    }

    // endregion

    // region Admin

    fun setRole(accountId: String, role: Role) {
        users.document(accountId).update("role", role.name).ignoreResult("Couldn't change the role")
        toast("Role updated. ${_state.value.accountOf(accountId)?.name?.substringBefore(' ').orEmpty()} is now ${role.label.lowercase()}.")
    }

    fun setActive(accountId: String, active: Boolean) {
        users.document(accountId).update("active", active).ignoreResult("Couldn't change the account")
        toast("Account updated. ${_state.value.accountOf(accountId)?.name?.substringBefore(' ').orEmpty()} is now ${if (active) "active" else "inactive"}.")
    }

    // endregion

    // region Push notifications

    private fun myFirstName() = me?.name?.substringBefore(' ').orEmpty().ifBlank { "Someone" }

    /** Queues a notification request; the server in /server picks it up and sends the FCM push. */
    private fun WriteBatch.push(toId: String, type: String, title: String, body: String, refId: String = ""): WriteBatch =
        set(
            db.collection(NOTIFICATIONS).document(),
            mapOf(
                "toId" to toId,
                "fromId" to currentId,
                "type" to type,
                "title" to title,
                "body" to body,
                "refId" to refId,
                "createdAt" to System.currentTimeMillis(),
            ),
        )

    private fun registerCurrentToken() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { registerToken(it) }
    }

    /** Stores this device's FCM token under the signed-in user. Safe to call repeatedly. */
    fun registerToken(token: String) {
        val uid = auth.currentUser?.uid ?: return
        users.document(uid).collection(DEVICES).document(token).set(
            mapOf("token" to token, "platform" to "android", "updatedAt" to System.currentTimeMillis()),
        )
    }

    // endregion
}
