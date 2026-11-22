package com.example.khaata.data

import kotlin.math.abs
import kotlin.math.roundToLong

enum class Role(val label: String) { ADMIN("Admin"), USER("User") }

data class Account(
    val id: String,
    val name: String,
    val email: String,
    val role: Role = Role.USER,
    val active: Boolean = true,
    /** Profile picture as a base64-encoded JPEG, or null to show initials. */
    val photo: String? = null,
)

enum class FriendStatus { CONNECTED, REQUEST_RECEIVED, REQUEST_SENT }

/** [ownerId]'s relationship with [otherId]. */
data class FriendLink(val ownerId: String, val otherId: String, val status: FriendStatus)

enum class SplitType(val label: String) {
    EQUAL("equal"), UNEQUAL("unequal"), SHARES("shares"), PERCENTAGE("percentage")
}

data class Bill(
    val id: String,
    val title: String,
    val amount: Double,
    val notes: String,
    val date: String,
    val payerId: String,
    val splitType: SplitType,
    /** Raw numbers the user typed for unequal / shares / percentage splits. */
    val inputs: Map<String, Double>,
    /** Final amount owed by every participant (including the payer's own part). */
    val shares: Map<String, Double>,
    /** Epoch millis, used for ordering (newest first). */
    val createdAt: Long = 0L,
)

/** A logged settlement: [amount] is added to [ownerId]'s balance with [friendId]. */
data class Settlement(val ownerId: String, val friendId: String, val amount: Double, val id: String = "")

data class AppState(
    val accounts: List<Account>,
    val currentUserId: String? = null,
    val links: List<FriendLink>,
    /** Newest first. */
    val bills: List<Bill>,
    val settlements: List<Settlement>,
    val currency: Currency = Currency.PKR,
)

data class FriendBalance(val friend: Account, val balance: Double)

fun round2(value: Double): Double = (value * 100).roundToLong() / 100.0

val AppState.me: Account? get() = accounts.firstOrNull { it.id == currentUserId }

fun AppState.accountOf(id: String): Account? = accounts.firstOrNull { it.id == id }

fun AppState.linksWithStatus(status: FriendStatus): List<Account> =
    links.filter { it.ownerId == currentUserId && it.status == status }
        .mapNotNull { accountOf(it.otherId) }

val AppState.friends: List<Account> get() = linksWithStatus(FriendStatus.CONNECTED)
val AppState.incomingRequests: List<Account> get() = linksWithStatus(FriendStatus.REQUEST_RECEIVED)

val AppState.myBills: List<Bill>
    get() = bills.filter { it.payerId == currentUserId || currentUserId in it.shares.keys }

/** Positive = the friend owes me, negative = I owe the friend. */
fun AppState.balanceWith(friendId: String): Double {
    val my = currentUserId ?: return 0.0
    var total = 0.0
    bills.forEach { bill ->
        when (my) {
            bill.payerId -> total += bill.shares[friendId] ?: 0.0
            else -> if (bill.payerId == friendId) total -= bill.shares[my] ?: 0.0
        }
    }
    // A settlement is one shared record: it moves the owner's balance by +amount and the friend's by -amount.
    settlements.forEach {
        if (it.ownerId == my && it.friendId == friendId) total += it.amount
        else if (it.ownerId == friendId && it.friendId == my) total -= it.amount
    }
    return round2(total)
}

fun AppState.billsWith(friendId: String): List<Bill> {
    val my = currentUserId ?: return emptyList()
    return bills.filter {
        (it.payerId == my && friendId in it.shares) || (it.payerId == friendId && my in it.shares)
    }
}

fun AppState.friendBalances(): List<FriendBalance> =
    friends.map { FriendBalance(it, balanceWith(it.id)) }

val List<FriendBalance>.owedToMe: Double get() = filter { it.balance > 0 }.sumOf { it.balance }
val List<FriendBalance>.iOwe: Double get() = filter { it.balance < 0 }.sumOf { abs(it.balance) }
