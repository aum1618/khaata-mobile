package com.example.khaata.ui.screens.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.AppRepository
import com.example.khaata.data.AppState
import com.example.khaata.data.Bill
import com.example.khaata.data.Currency
import com.example.khaata.data.FriendBalance
import com.example.khaata.data.accountOf
import com.example.khaata.data.friendBalances
import com.example.khaata.data.friends
import com.example.khaata.data.iOwe
import com.example.khaata.data.me
import com.example.khaata.data.myBills
import com.example.khaata.data.owedToMe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecentBill(val bill: Bill, val paidLabel: String)

data class HubSummary(
    val firstName: String,
    val fullName: String,
    val photo: String?,
    val currency: Currency,
    val net: Double,
    val owed: Double,
    val owe: Double,
    val owedCount: Int,
    val oweCount: Int,
    val squadCount: Int,
    val splitCount: Int,
    val totalSplit: Double,
    val recent: List<RecentBill>,
    val owingMe: List<FriendBalance>,
    val iOwe: List<FriendBalance>,
) {
    val isEmpty: Boolean get() = squadCount == 0 && splitCount == 0
}

sealed interface HubUiState {
    data object Loading : HubUiState
    data object Error : HubUiState
    data class Content(val summary: HubSummary) : HubUiState
}

private enum class LoadStatus { Loading, Failed, Loaded }

class HubViewModel : ViewModel() {
    private val status = MutableStateFlow(LoadStatus.Loading)

    val uiState: StateFlow<HubUiState> = combine(AppRepository.state, status) { state, status ->
        when (status) {
            LoadStatus.Loading -> HubUiState.Loading
            LoadStatus.Failed -> HubUiState.Error
            LoadStatus.Loaded -> HubUiState.Content(state.toSummary())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HubUiState.Loading)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            status.value = LoadStatus.Loading
            status.value = try {
                AppRepository.loadDashboard()
                LoadStatus.Loaded
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadStatus.Failed
            }
        }
    }
}

/** "You covered it" / "Maya paid" caption used wherever a bill is listed. */
fun AppState.payerLabel(bill: Bill): String =
    if (bill.payerId == currentUserId) "You covered it"
    else "${accountOf(bill.payerId)?.name?.substringBefore(' ') ?: "Someone"} paid"

private fun AppState.toSummary(): HubSummary {
    val balances = friendBalances()
    val owed = balances.owedToMe
    val owe = balances.iOwe
    val name = me?.name.orEmpty()
    return HubSummary(
        firstName = name.substringBefore(' '),
        fullName = name,
        photo = me?.photo,
        currency = currency,
        net = owed - owe,
        owed = owed,
        owe = owe,
        owedCount = balances.count { it.balance > 0 },
        oweCount = balances.count { it.balance < 0 },
        squadCount = friends.size,
        splitCount = myBills.size,
        totalSplit = myBills.sumOf { it.amount },
        recent = myBills.take(3).map { RecentBill(it, payerLabel(it)) },
        owingMe = balances.filter { it.balance > 0 },
        iOwe = balances.filter { it.balance < 0 },
    )
}
