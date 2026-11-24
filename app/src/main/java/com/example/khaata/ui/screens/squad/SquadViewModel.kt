package com.example.khaata.ui.screens.squad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.AppRepository
import com.example.khaata.data.FriendLookup
import com.example.khaata.data.Relation
import com.example.khaata.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddFriendUiState(
    val email: String = "",
    val error: String? = null,
    val loading: Boolean = false,
    val lookup: FriendLookup? = null,
    val requestSent: Boolean = false,
)

class SquadViewModel : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _addFriend = MutableStateFlow(AddFriendUiState())
    val addFriend: StateFlow<AddFriendUiState> = _addFriend.asStateFlow()

    /** Ids of requests currently being accepted/declined, so their buttons can be disabled. */
    private val _busyRequests = MutableStateFlow<Set<String>>(emptySet())
    val busyRequests: StateFlow<Set<String>> = _busyRequests.asStateFlow()

    fun onQuery(value: String) {
        _query.value = value
    }

    fun onEmail(value: String) = _addFriend.update {
        it.copy(email = value, error = null, lookup = null, requestSent = false)
    }

    fun resetAddFriend() {
        _addFriend.value = AddFriendUiState()
    }

    fun find() {
        val s = _addFriend.value
        if (s.loading) return
        val error = when {
            s.email.isBlank() -> "Email is missing"
            !Validators.isEmail(s.email) -> "That email looks off"
            else -> null
        }
        if (error != null) {
            _addFriend.update { it.copy(error = error, lookup = null) }
            return
        }
        viewModelScope.launch {
            _addFriend.update { it.copy(loading = true, lookup = null, error = null) }
            val result = AppRepository.lookupFriend(s.email)
            _addFriend.update {
                when {
                    result == FriendLookup.Offline -> it.copy(loading = false, error = "Can't search while offline")
                    result == FriendLookup.NotFound -> it.copy(loading = false, error = "No user found for that email")
                    result is FriendLookup.Found && result.relation == Relation.REQUEST_SENT ->
                        it.copy(loading = false, error = "A request is already pending")
                    result is FriendLookup.Found && result.relation == Relation.CONNECTED ->
                        it.copy(loading = false, error = "You are already connected")
                    else -> it.copy(loading = false, lookup = result)
                }
            }
        }
    }

    fun sendRequest() {
        val found = _addFriend.value.lookup as? FriendLookup.Found ?: return
        if (found.relation != Relation.NONE || _addFriend.value.loading) return
        viewModelScope.launch {
            _addFriend.update { it.copy(loading = true) }
            AppRepository.sendFriendRequest(found.account.id)
            _addFriend.update { it.copy(loading = false, requestSent = true, lookup = found.copy(relation = Relation.REQUEST_SENT)) }
        }
    }

    /** Accepts a request found through search (the other side already asked us). */
    fun acceptFound(onDone: () -> Unit) {
        val found = _addFriend.value.lookup as? FriendLookup.Found ?: return
        viewModelScope.launch {
            _addFriend.update { it.copy(loading = true) }
            AppRepository.respondToRequest(found.account.id, accept = true)
            _addFriend.update { it.copy(loading = false) }
            onDone()
        }
    }

    fun respond(accountId: String, accept: Boolean) {
        if (accountId in _busyRequests.value) return
        viewModelScope.launch {
            _busyRequests.update { it + accountId }
            AppRepository.respondToRequest(accountId, accept)
            _busyRequests.update { it - accountId }
        }
    }
}
