package com.example.khaata.ui.screens.squad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.khaata.data.Account
import com.example.khaata.data.FriendLookup
import com.example.khaata.data.Relation
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.Avatar
import com.example.khaata.ui.components.KhaataSheet
import com.example.khaata.ui.components.KhaataTextField
import com.example.khaata.ui.components.PrimaryButton
import com.example.khaata.ui.components.TextAction
import com.example.khaata.ui.theme.KhaataColors

@Composable
fun AddFriendSheet(
    state: AddFriendUiState,
    onEmailChange: (String) -> Unit,
    onFind: () -> Unit,
    onSendRequest: () -> Unit,
    onAccept: () -> Unit,
    onDismiss: () -> Unit,
) {
    KhaataSheet(title = "Add a friend", onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            KhaataTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = "Friend email",
                placeholder = "name@example.com",
                leadingIcon = AppIcons.Mail,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Search,
                onImeAction = onFind,
                error = state.error,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton("Find", onFind, modifier = Modifier.width(96.dp).padding(top = 8.dp), loading = state.loading && state.lookup == null)
        }

        val found = state.lookup as? FriendLookup.Found
        if (found != null) PersonCard(found.account)
        val (label, enabled, action) = when {
            state.requestSent -> Triple("Sent", false, {})
            found?.relation == Relation.NONE -> Triple("Send request", true, onSendRequest)
            found?.relation == Relation.REQUEST_RECEIVED -> Triple("Accept request", true, onAccept)
            else -> Triple("Send request", false, {})
        }
        PrimaryButton(label, action, enabled = enabled, loading = state.loading && found != null)
        TextAction("Close", onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun EmptyTile(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(24.dp)).background(KhaataColors.SurfaceHigh),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = KhaataColors.Primary, modifier = Modifier.size(26.dp)) }
        Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = KhaataColors.Muted)
    }
}

@Composable
private fun PersonCard(account: Account) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KhaataColors.SurfaceHigh).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(account.name, size = 48.dp, photo = account.photo)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(account.name, style = MaterialTheme.typography.titleSmall, color = KhaataColors.OnBackground)
            Text(account.email, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
        }
    }
}

@Composable
fun FriendRequestsSheet(
    requests: List<Account>,
    busyIds: Set<String>,
    onRespond: (accountId: String, accept: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    KhaataSheet(title = "Friend requests", onDismiss = onDismiss) {
        if (requests.isEmpty()) {
            EmptyTile(AppIcons.Notifications, "No pending requests")
        }
        requests.forEach { account ->
            val busy = account.id in busyIds
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(KhaataColors.Surface).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(account.name, size = 44.dp, photo = account.photo)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(account.name, style = MaterialTheme.typography.titleSmall, color = KhaataColors.OnBackground)
                    Text(account.email, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
                }
                RoundAction(AppIcons.Close, "Decline", KhaataColors.NegativeContainer, KhaataColors.Negative, !busy) { onRespond(account.id, false) }
                Spacer(Modifier.width(8.dp))
                RoundAction(AppIcons.Check, "Accept", KhaataColors.PrimaryContainer, KhaataColors.OnPrimaryContainer, !busy) { onRespond(account.id, true) }
            }
        }
        PrimaryButton("Close", onDismiss)
    }
}

@Composable
private fun RoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    container: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(40.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = container, contentColor = tint,
            disabledContainerColor = container.copy(alpha = 0.5f), disabledContentColor = tint.copy(alpha = 0.5f),
        ),
    ) { Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp)) }
}
