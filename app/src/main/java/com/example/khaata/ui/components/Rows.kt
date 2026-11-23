package com.example.khaata.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.khaata.data.Account
import com.example.khaata.data.Bill
import com.example.khaata.data.Currency
import com.example.khaata.data.Money
import com.example.khaata.ui.theme.KhaataColors

/** Colour for a signed balance: green when owed to me, red when I owe, muted when settled. */
@Composable
@ReadOnlyComposable
fun balanceColor(balance: Double): Color = when {
    balance > 0 -> KhaataColors.Positive
    balance < 0 -> KhaataColors.Negative
    else -> KhaataColors.Muted
}

/** One bill in a list: receipt tile, title/date, amount and who paid, with an optional footer slot. */
@Composable
fun BillRow(
    bill: Bill,
    paidLabel: String,
    currency: Currency,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(KhaataColors.SurfaceHigh),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.Receipt, contentDescription = null, tint = KhaataColors.Primary, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(bill.title, style = MaterialTheme.typography.titleSmall, color = KhaataColors.OnBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(bill.date, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Money.format(bill.amount, currency),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = KhaataColors.OnBackground, maxLines = 1,
                )
                Text(paidLabel, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
            }
        }
        footer?.invoke(this)
    }
}

/** A friend with their net balance. [showEmail] switches to the roomier Squad-list layout. */
@Composable
fun FriendBalanceRow(
    friend: Account,
    balance: Double,
    currency: Currency,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showEmail: Boolean = false,
    showChevron: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(friend.name, size = if (showEmail) 44.dp else 36.dp, photo = friend.photo)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(friend.name, style = MaterialTheme.typography.titleSmall, color = KhaataColors.OnBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showEmail) {
                Text(friend.email, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (balance == 0.0) {
            Chip("Settled")
        } else {
            if (showEmail) {
                Icon(
                    if (balance > 0) AppIcons.Up else AppIcons.Down,
                    contentDescription = null,
                    tint = balanceColor(balance),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                Money.signed(balance, currency),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = balanceColor(balance),
                maxLines = 1,
            )
        }
        if (showChevron) {
            Icon(AppIcons.Chevron, contentDescription = null, tint = KhaataColors.Muted, modifier = Modifier.size(20.dp))
        }
    }
}

/** Settings list entry: icon tile, title, optional subtitle and a trailing slot (chevron by default). */
@Composable
fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tint: Color = KhaataColors.Muted,
    tileColor: Color = Color.Transparent,
    titleColor: Color = KhaataColors.OnBackground,
    trailing: @Composable () -> Unit = {
        Icon(AppIcons.Chevron, contentDescription = null, tint = KhaataColors.Muted, modifier = Modifier.size(22.dp))
    },
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(tileColor), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = titleColor)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
        }
        trailing()
    }
}

/** Thin 3-segment progress bar for the bill wizard. */
@Composable
fun StepIndicator(step: Int, total: Int = 3, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(total) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (index < step) KhaataColors.Primary else KhaataColors.SurfaceHigh),
            )
        }
    }
}
