package com.example.khaata.ui.screens.friend

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.khaata.data.Account
import com.example.khaata.data.Bill
import com.example.khaata.data.Currency
import com.example.khaata.data.Money
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.Avatar
import com.example.khaata.ui.components.BillRow
import com.example.khaata.ui.components.Chip
import com.example.khaata.ui.components.KhaataCard
import com.example.khaata.ui.components.KhaataScaffold
import com.example.khaata.ui.components.KhaataSheet
import com.example.khaata.ui.components.KhaataTopBar
import com.example.khaata.ui.components.MessageState
import com.example.khaata.ui.components.PrimaryButton
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.components.TextAction
import com.example.khaata.ui.components.balanceColor
import com.example.khaata.ui.screens.hub.payerLabel
import com.example.khaata.ui.screens.main.AddBillButton
import com.example.khaata.ui.theme.KhaataColors
import kotlin.math.abs

@Composable
fun FriendDetailsScreen(
    onBack: () -> Unit,
    onOpenBill: (String) -> Unit,
    onAddBill: (friendId: String) -> Unit,
    viewModel: FriendDetailsViewModel = viewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettle by rememberSaveable { mutableStateOf(false) }

    // The friend can disappear (e.g. account removed); don't strand the user on a blank screen.
    LaunchedEffect(ui.friend == null) { if (ui.friend == null) onBack() }
    val friend = ui.friend ?: return

    KhaataScaffold(
        topBar = { KhaataTopBar("Friend details", onBack) },
        floatingActionButton = { AddBillButton(onClick = { onAddBill(friend.id) }) },
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { BalanceHeader(friend, ui.balance, ui.currency, onSettle = { showSettle = true }) }
            item {
                KhaataCard {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("History", style = MaterialTheme.typography.titleMedium, color = KhaataColors.OnBackground, modifier = Modifier.weight(1f))
                        Chip("${ui.bills.size} bills")
                    }
                    if (ui.bills.isEmpty()) {
                        com.example.khaata.ui.screens.squad.EmptyTile(
                            AppIcons.Receipt, "No bills with ${friend.name.substringBefore(' ')} yet",
                            Modifier.padding(vertical = 24.dp),
                        )
                    }
                    ui.bills.forEach { item ->
                        BillRow(
                            bill = item.bill,
                            paidLabel = item.paidLabel,
                            currency = ui.currency,
                            onClick = { onOpenBill(item.bill.id) },
                            footer = { if (ui.balance == 0.0) Chip("Settled", modifier = Modifier.padding(start = 48.dp)) else ShareChip(item, friend, ui.currency) },
                        )
                    }
                }
            }
        }
    }

    if (showSettle) {
        SettleSheet(
            friend = friend,
            balance = ui.balance,
            currency = ui.currency,
            loading = ui.settling,
            onConfirm = { viewModel.settle { showSettle = false } },
            onDismiss = { showSettle = false },
        )
    }
}

@Composable
private fun BalanceHeader(friend: Account, balance: Double, currency: Currency, onSettle: () -> Unit) {
    val container = when {
        balance > 0 -> KhaataColors.PositiveContainer
        balance < 0 -> KhaataColors.NegativeContainer
        else -> KhaataColors.PrimaryContainer
    }
    val color = balanceColor(balance)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(container).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(friend.name, size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(friend.name, style = MaterialTheme.typography.titleLarge, color = KhaataColors.OnBackground)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.Mail, null, tint = KhaataColors.Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(friend.email, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
                }
            }
        }
        Spacer(Modifier.padding(top = 4.dp))
        val settled = balance == 0.0
        Text("Balance", style = MaterialTheme.typography.labelMedium, color = if (settled) KhaataColors.OnPrimaryContainer else color)
        Text(
            if (settled) "All even" else Money.signed(balance, currency),
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp),
            color = if (settled) KhaataColors.Muted else color,
            maxLines = 1,
        )
        if (settled) {
            Chip("all settled", container = KhaataColors.Surface, content = KhaataColors.OnBackground)
            Spacer(Modifier.padding(top = 40.dp))
        } else {
            Text(if (balance > 0) "owes you" else "you owe", style = MaterialTheme.typography.bodyMedium, color = color)
            PrimaryButton("Settle up", onSettle, icon = AppIcons.Money, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun ShareChip(item: FriendBill, friend: Account, currency: Currency) {
    val first = friend.name.substringBefore(' ')
    val (text, container, content) = if (item.friendOwesMe) {
        Triple("$first owes you ${Money.format(item.shareAmount, currency)}", KhaataColors.PositiveContainer, KhaataColors.Positive)
    } else {
        Triple("You owe $first ${Money.format(item.shareAmount, currency)}", KhaataColors.NegativeContainer, KhaataColors.Negative)
    }
    Chip(text, container = container, content = content, icon = if (item.friendOwesMe) AppIcons.Up else AppIcons.Down, modifier = Modifier.padding(start = 48.dp))
}

@Composable
private fun SettleSheet(
    friend: Account,
    balance: Double,
    currency: Currency,
    loading: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val color = balanceColor(balance)
    KhaataSheet(title = "Settle up", onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (balance >= 0) KhaataColors.PositiveContainer else KhaataColors.NegativeContainer)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (balance >= 0) "${friend.name.substringBefore(' ')} owes you" else "You owe ${friend.name.substringBefore(' ')}",
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
            Text(
                Money.format(abs(balance), currency),
                style = MaterialTheme.typography.headlineLarge,
                color = color,
                textAlign = TextAlign.Center,
            )
        }
        PrimaryButton("Confirm", onConfirm, loading = loading)
        TextAction("Cancel", onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally), enabled = !loading)
    }
}
