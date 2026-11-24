package com.example.khaata.ui.screens.squad

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.khaata.data.Money
import com.example.khaata.data.balanceWith
import com.example.khaata.data.friends
import com.example.khaata.data.incomingRequests
import com.example.khaata.data.AppRepository
import com.example.khaata.data.iOwe
import com.example.khaata.data.friendBalances
import com.example.khaata.data.owedToMe
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.FriendBalanceRow
import com.example.khaata.ui.components.KhaataCard
import com.example.khaata.ui.components.ScreenHeader
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.components.SearchField
import com.example.khaata.ui.components.StatTile
import com.example.khaata.ui.theme.KhaataColors

@Composable
fun SquadScreen(
    onOpenFriend: (String) -> Unit,
    viewModel: SquadViewModel = viewModel(),
) {
    val state by AppRepository.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val addFriend by viewModel.addFriend.collectAsStateWithLifecycle()
    val busyRequests by viewModel.busyRequests.collectAsStateWithLifecycle()
    var showAddFriend by rememberSaveable { mutableStateOf(false) }
    var showRequests by rememberSaveable { mutableStateOf(false) }

    val balances = state.friendBalances()
    val requests = state.incomingRequests
    val visible = balances.filter { it.friend.name.contains(query, true) || it.friend.email.contains(query, true) }
    val currency = state.currency

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Squad", "Manage your people") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionPill(
                    label = "Requests", icon = AppIcons.Notifications, badge = requests.size,
                    container = KhaataColors.Surface, content = KhaataColors.Primary,
                    modifier = Modifier.weight(1f),
                ) { showRequests = true }
                ActionPill(
                    label = "Add a friend", icon = AppIcons.PersonAdd, badge = 0,
                    container = KhaataColors.Primary, content = KhaataColors.OnPrimary,
                    modifier = Modifier.weight(1.2f),
                ) { showAddFriend = true }
            }
        }
        item { SearchField(query, viewModel::onQuery, "Search the squad...") }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Total squad", balances.size.toString(), Modifier.weight(1f).fillMaxHeight())
                StatTile(
                    "Owe you", balances.count { it.balance > 0 }.toString(), Modifier.weight(1f).fillMaxHeight(),
                    container = KhaataColors.PositiveContainer, labelColor = KhaataColors.Positive, valueColor = KhaataColors.Positive,
                )
                StatTile(
                    "You owe", balances.count { it.balance < 0 }.toString(), Modifier.weight(1f).fillMaxHeight(),
                    container = KhaataColors.NegativeContainer, labelColor = KhaataColors.Negative, valueColor = KhaataColors.Negative,
                )
            }
        }
        item {
            KhaataCard {
                if (visible.isEmpty()) {
                    EmptyTile(AppIcons.Squad, "No matches in your squad", Modifier.padding(vertical = 24.dp))
                }
                visible.forEach {
                    FriendBalanceRow(
                        friend = it.friend, balance = it.balance, currency = currency,
                        onClick = { onOpenFriend(it.friend.id) }, showEmail = true, showChevron = true,
                    )
                }
            }
        }
    }

    if (showRequests) {
        FriendRequestsSheet(
            requests = requests,
            busyIds = busyRequests,
            onRespond = viewModel::respond,
            onDismiss = { showRequests = false },
        )
    }
    if (showAddFriend) {
        val close = { showAddFriend = false; viewModel.resetAddFriend() }
        AddFriendSheet(
            state = addFriend,
            onEmailChange = viewModel::onEmail,
            onFind = viewModel::find,
            onSendRequest = viewModel::sendRequest,
            onAccept = { viewModel.acceptFound(onDone = close) },
            onDismiss = close,
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badge: Int,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(container)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 1)
        }
        if (badge > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 2.dp).size(20.dp).clip(CircleShape).background(KhaataColors.Negative),
                contentAlignment = Alignment.Center,
            ) { Text(badge.toString(), style = MaterialTheme.typography.labelSmall, color = KhaataColors.NegativeContainer) }
        }
    }
}
