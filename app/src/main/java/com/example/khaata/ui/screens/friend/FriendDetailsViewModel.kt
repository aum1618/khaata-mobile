package com.example.khaata.ui.screens.friend

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.Account
import com.example.khaata.data.AppRepository
import com.example.khaata.data.AppState
import com.example.khaata.data.Bill
import com.example.khaata.data.Currency
import com.example.khaata.data.accountOf
import com.example.khaata.data.balanceWith
import com.example.khaata.data.billsWith
import com.example.khaata.navigation.Routes
import com.example.khaata.ui.screens.hub.payerLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FriendBill(
    val bill: Bill,
    val paidLabel: String,
    /** True when the friend owes me for this bill, false when I owe the friend. */
    val friendOwesMe: Boolean,
    val shareAmount: Double,
)

data class FriendDetailsUiState(
    val friend: Account? = null,
    val balance: Double = 0.0,
    val currency: Currency = Currency.PKR,
    val bills: List<FriendBill> = emptyList(),
    val settling: Boolean = false,
)

class FriendDetailsViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val friendId: String = checkNotNull(savedStateHandle[Routes.ArgFriendId])
    private val settling = MutableStateFlow(false)

    val uiState: StateFlow<FriendDetailsUiState> = combine(AppRepository.state, settling) { state, isSettling ->
        state.toUiState(friendId, isSettling)
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000),
        // Start from the real current state: an empty initial value (friend = null) would make the
        // screen's "friend disappeared" guard bounce the user straight back.
        AppRepository.state.value.toUiState(friendId, isSettling = false),
    )

    fun settle(onDone: () -> Unit) {
        if (settling.value) return
        viewModelScope.launch {
            settling.value = true
            AppRepository.settleUp(friendId)
            settling.value = false
            onDone()
        }
    }
}

private fun AppState.toUiState(friendId: String, isSettling: Boolean): FriendDetailsUiState {
    val my = currentUserId
    return FriendDetailsUiState(
        friend = accountOf(friendId),
        balance = balanceWith(friendId),
        currency = currency,
        settling = isSettling,
        bills = billsWith(friendId).map { bill ->
            val friendOwesMe = bill.payerId == my
            FriendBill(
                bill = bill,
                paidLabel = payerLabel(bill),
                friendOwesMe = friendOwesMe,
                shareAmount = if (friendOwesMe) bill.shares[friendId] ?: 0.0 else bill.shares[my.orEmpty()] ?: 0.0,
            )
        },
    )
}
