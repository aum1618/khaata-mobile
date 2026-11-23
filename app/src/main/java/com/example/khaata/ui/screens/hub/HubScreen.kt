package com.example.khaata.ui.screens.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Box
import com.example.khaata.data.AppRepository
import com.example.khaata.data.me
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.khaata.data.Currency
import com.example.khaata.data.Money
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.Avatar
import com.example.khaata.ui.components.BillRow
import com.example.khaata.ui.components.ErrorState
import com.example.khaata.ui.components.FriendBalanceRow
import com.example.khaata.ui.components.KhaataCard
import com.example.khaata.ui.components.MessageState
import com.example.khaata.ui.components.ScreenHeader
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.components.ShapesLoader
import com.example.khaata.ui.components.StatTile
import com.example.khaata.ui.theme.AvatarTone
import com.example.khaata.ui.theme.KhaataColors
import kotlin.math.abs

@Composable
fun HubScreen(
    onOpenFriend: (String) -> Unit,
    onOpenBill: (String) -> Unit,
    onOpenSquad: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HubViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val state = uiState) {
        HubUiState.Loading -> HubLoading(onOpenProfile)
        HubUiState.Error -> HubError(onRetry = viewModel::refresh, onOpenProfile = onOpenProfile)
        is HubUiState.Content -> HubContent(state.summary, onOpenFriend, onOpenBill, onOpenSquad, onOpenProfile)
    }
}

/** Header stays visible; the failure is shown in place of the dashboard, with a tappable banner to retry. */
@Composable
private fun HubError(onRetry: () -> Unit, onOpenProfile: () -> Unit) {
    val app by AppRepository.state.collectAsStateWithLifecycle()
    val me = app.me
    val message = "Could not load dashboard. Try again."
    Column(Modifier.fillMaxSize().padding(horizontal = ScreenPadding).padding(top = 12.dp)) {
        HubHeader(me?.name.orEmpty().substringBefore(' '), me?.name.orEmpty(), me?.photo, onOpenProfile)
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(28.dp)).background(KhaataColors.NegativeContainer),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.Warning, null, tint = KhaataColors.Negative, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.height(24.dp))
            Text(message, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal), color = KhaataColors.Negative, textAlign = TextAlign.Center)
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KhaataColors.NegativeContainer)
                .clickable(onClick = onRetry).padding(horizontal = 20.dp, vertical = 22.dp).padding(bottom = 0.dp),
        ) { Text(message, style = MaterialTheme.typography.bodyLarge, color = KhaataColors.Negative) }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HubHeader(firstName: String, fullName: String, photo: String?, onOpenProfile: () -> Unit) {
    ScreenHeader(
        title = "Yo, $firstName",
        subtitle = "Here is the money vibe",
        trailing = {
            Avatar(
                fullName,
                size = 48.dp,
                tone = AvatarTone.Indigo,
                photo = photo,
                modifier = Modifier.clip(RoundedCornerShape(24.dp)).clickable(onClick = onOpenProfile),
            )
        },
    )
}

@Composable
private fun HubLoading(onOpenProfile: () -> Unit) {
    val app by AppRepository.state.collectAsStateWithLifecycle()
    val me = app.me
    Column(Modifier.fillMaxSize().padding(horizontal = ScreenPadding).padding(top = 12.dp)) {
        HubHeader(me?.name.orEmpty().substringBefore(' '), me?.name.orEmpty(), me?.photo, onOpenProfile)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { ShapesLoader("Loading the tea...") }
    }
}

@Composable
private fun HubContent(
    summary: HubSummary,
    onOpenFriend: (String) -> Unit,
    onOpenBill: (String) -> Unit,
    onSeeAll: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val currency = summary.currency
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HubHeader(summary.firstName, summary.fullName, summary.photo, onOpenProfile); Spacer(Modifier.height(4.dp)) }
        item { NetCard(summary.net, currency) }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DirectionCard(
                    "You are owed", Money.format(summary.owed, currency), "From ${summary.owedCount} friends",
                    AppIcons.TrendingUp, AppIcons.Up, KhaataColors.PositiveContainer, KhaataColors.Positive, Modifier.weight(1f),
                )
                DirectionCard(
                    "You owe", Money.format(summary.owe, currency), "To ${summary.oweCount} friends",
                    AppIcons.TrendingDown, AppIcons.Down, KhaataColors.NegativeContainer, KhaataColors.Negative, Modifier.weight(1f),
                )
            }
        }
        item {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Squad", summary.squadCount.toString(), Modifier.weight(1f).fillMaxHeight(), AppIcons.Squad)
                StatTile("Splits", summary.splitCount.toString(), Modifier.weight(1f).fillMaxHeight(), AppIcons.Receipt)
                StatTile(
                    "Total split", Money.format(summary.totalSplit, currency), Modifier.weight(1.3f).fillMaxHeight(), AppIcons.Wallet,
                    valueStyle = MaterialTheme.typography.titleMedium,
                )
            }
        }
        item {
            KhaataCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent bills", style = MaterialTheme.typography.titleMedium, color = KhaataColors.OnBackground, modifier = Modifier.weight(1f))
                    Text(
                        "See all", style = MaterialTheme.typography.labelLarge, color = KhaataColors.Primary,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onSeeAll).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (summary.recent.isEmpty()) {
                    Text(
                        "No bills yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal), color = KhaataColors.Muted,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp),
                    )
                }
                summary.recent.forEach { recent ->
                    BillRow(recent.bill, recent.paidLabel, currency, onClick = { onOpenBill(recent.bill.id) })
                }
            }
        }
        item {
            BalanceListCard("Friends who owe you", KhaataColors.Positive, "Nobody owes you right now", summary.owingMe.isEmpty()) {
                summary.owingMe.forEach { FriendBalanceRow(it.friend, it.balance, currency, onClick = { onOpenFriend(it.friend.id) }) }
            }
        }
        item {
            BalanceListCard("Friends you owe", KhaataColors.Negative, "You do not owe anyone right now", summary.iOwe.isEmpty()) {
                summary.iOwe.forEach { FriendBalanceRow(it.friend, it.balance, currency, onClick = { onOpenFriend(it.friend.id) }) }
            }
        }
    }
}

@Composable
private fun NetCard(net: Double, currency: Currency) {
    val container = when { net > 0 -> KhaataColors.PositiveContainer; net < 0 -> KhaataColors.NegativeContainer; else -> KhaataColors.SurfaceHigh }
    val content = when { net > 0 -> KhaataColors.Positive; net < 0 -> KhaataColors.Negative; else -> KhaataColors.Muted }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(container).padding(20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Net vibe", style = MaterialTheme.typography.titleSmall, color = content)
            Text(
                (if (net < 0) "-" else "") + Money.format(abs(net), currency),
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp),
                color = content,
            )
            Text(
                if (net < 0) "Overall, you owe" else "Overall, they owe you",
                style = MaterialTheme.typography.bodyMedium,
                color = content,
            )
        }
        Box(
            Modifier.size(50.dp).clip(RoundedCornerShape(17.dp)).background(content.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Icon(AppIcons.Wallet, null, tint = content, modifier = Modifier.size(24.dp)) }
    }
}

@Composable
private fun DirectionCard(
    title: String,
    amount: String,
    caption: String,
    titleIcon: ImageVector,
    captionIcon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(container).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(titleIcon, null, tint = content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = content)
        }
        Text(amount, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = content, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(captionIcon, null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(caption, style = MaterialTheme.typography.labelMedium, color = content)
        }
    }
}

@Composable
private fun BalanceListCard(title: String, titleColor: Color, emptyText: String, isEmpty: Boolean, content: @Composable () -> Unit) {
    KhaataCard {
        Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor, modifier = Modifier.padding(bottom = 4.dp))
        if (isEmpty) Text(emptyText, style = MaterialTheme.typography.bodyLarge, color = KhaataColors.Muted) else content()
    }
}
