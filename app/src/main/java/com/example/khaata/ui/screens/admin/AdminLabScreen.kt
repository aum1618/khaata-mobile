package com.example.khaata.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khaata.data.Account
import com.example.khaata.data.AppRepository
import com.example.khaata.data.Role
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.Avatar
import com.example.khaata.ui.components.Chip
import com.example.khaata.ui.components.KhaataCard
import com.example.khaata.ui.components.PrimaryButton
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.theme.KhaataColors

@Composable
fun AdminLabScreen() {
    val state by AppRepository.state.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Roles and account access, simplified.", style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Muted) }
        items(state.accounts, key = { it.id }) { account ->
            AccountCard(
                account = account,
                isSelf = account.id == state.currentUserId,
                onRole = { AppRepository.setRole(account.id, it) },
                onActive = { AppRepository.setActive(account.id, it) },
            )
        }
    }
}

@Composable
private fun AccountCard(
    account: Account,
    isSelf: Boolean,
    onRole: (Role) -> Unit,
    onActive: (Boolean) -> Unit,
) {
    KhaataCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(account.name, size = 44.dp, photo = account.photo)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(account.name, style = MaterialTheme.typography.titleSmall, color = KhaataColors.OnBackground)
                Text(account.email, style = MaterialTheme.typography.bodySmall, color = KhaataColors.Muted)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            RoleDropdown(account.role, enabled = !isSelf, onSelect = onRole)
            Spacer(Modifier.weight(1f))
            if (account.active) Chip("Active", container = KhaataColors.PositiveContainer, content = KhaataColors.Positive)
            else Chip("Inactive")
        }
        PrimaryButton(
            text = if (account.active) "Deactivate" else "Activate",
            onClick = { onActive(!account.active) },
            enabled = !isSelf,
            containerColor = if (account.active) KhaataColors.SurfaceHigh else KhaataColors.PrimaryContainer,
            contentColor = if (account.active) KhaataColors.Muted else KhaataColors.OnPrimaryContainer,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun RoleDropdown(role: Role, enabled: Boolean, onSelect: (Role) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(KhaataColors.SurfaceHigh)
                .clickable(enabled = enabled) { open = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(role.label, style = MaterialTheme.typography.bodyMedium, color = if (enabled) KhaataColors.OnBackground else KhaataColors.Muted)
            Spacer(Modifier.width(24.dp))
            Icon(AppIcons.Expand, null, tint = KhaataColors.Primary, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(open, { open = false }, containerColor = KhaataColors.SurfaceHigh) {
            Role.entries.forEach {
                DropdownMenuItem(text = { Text(it.label, color = KhaataColors.OnBackground) }, onClick = { onSelect(it); open = false })
            }
        }
    }
}
