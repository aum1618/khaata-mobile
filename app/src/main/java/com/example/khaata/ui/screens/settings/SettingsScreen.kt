package com.example.khaata.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.khaata.data.AppRepository
import com.example.khaata.data.Currency
import com.example.khaata.data.Money
import com.example.khaata.data.Role
import com.example.khaata.data.friends
import com.example.khaata.data.me
import com.example.khaata.data.myBills
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.Avatar
import com.example.khaata.ui.components.KhaataCard
import com.example.khaata.ui.components.ScreenHeader
import com.example.khaata.ui.components.ScreenPadding
import com.example.khaata.ui.components.SectionLabel
import com.example.khaata.ui.components.SettingsRow
import com.example.khaata.ui.theme.AvatarTone
import com.example.khaata.ui.theme.KhaataColors

private enum class SettingsSheet { EditProfile, ChangePassword, DeleteAccount }

@Composable
fun SettingsScreen(
    onSignedOut: () -> Unit,
    onOpenAdmin: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by AppRepository.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    var currencyOpen by rememberSaveable { mutableStateOf(false) }
    val me = state.me ?: return
    val currency = state.currency
    val context = LocalContext.current
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(context, uri)
    }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportTo(context.contentResolver, uri)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Settings", "Tweak your account and vibes") }
        item {
            ProfileCard(
                name = me.name, email = me.email, photo = me.photo,
                squad = state.friends.size, splits = state.myBills.size,
                total = Money.format(state.myBills.sumOf { it.amount }, currency),
            )
        }
        item { SectionLabel("Account") }
        item {
            KhaataCard(padding = 8.dp) {
                SettingsRow(AppIcons.Person, "Edit profile", { sheet = SettingsSheet.EditProfile }, subtitle = "Update your name and pic")
                SettingsRow(AppIcons.Lock, "Change password", { sheet = SettingsSheet.ChangePassword }, subtitle = "Update your password")
            }
        }
        if (me.role == Role.ADMIN) {
            item { SectionLabel("Administration") }
            item {
                KhaataCard(padding = 8.dp) {
                    SettingsRow(AppIcons.Shield, "Admin lab", onOpenAdmin, subtitle = "Manage roles and account access")
                }
            }
        }
        item { SectionLabel("Preferences") }
        item {
            KhaataCard(padding = 8.dp) {
                SettingsRow(
                    AppIcons.Currency, "Currency", { currencyOpen = true },
                    trailing = {
                        Text(currency.label, style = MaterialTheme.typography.labelLarge, color = KhaataColors.Primary)
                        Spacer(Modifier.width(6.dp))
                        Icon(AppIcons.Expand, null, tint = KhaataColors.Muted, modifier = Modifier.size(22.dp))
                    },
                )
            }
        }
        item { SectionLabel("Data and privacy") }
        item {
            KhaataCard(padding = 8.dp) {
                SettingsRow(AppIcons.Download, "Export data", { exportFile.launch("khaata-export.json") }, subtitle = "Download your data")
            }
        }
        item { SectionLabel("Danger zone") }
        item {
            KhaataCard(padding = 8.dp) {
                SettingsRow(
                    AppIcons.Logout, "Log out", { viewModel.logout(onSignedOut) },
                    tint = KhaataColors.Negative, tileColor = KhaataColors.NegativeContainer, titleColor = KhaataColors.Negative,
                    trailing = { Icon(AppIcons.Chevron, null, tint = KhaataColors.Negative, modifier = Modifier.size(22.dp)) },
                )
                SettingsRow(
                    AppIcons.Delete, "Delete account", { sheet = SettingsSheet.DeleteAccount },
                    subtitle = "Permanently delete your account and data",
                    tint = KhaataColors.Negative, tileColor = KhaataColors.NegativeContainer, titleColor = KhaataColors.Negative,
                    trailing = { Icon(AppIcons.Chevron, null, tint = KhaataColors.Negative, modifier = Modifier.size(22.dp)) },
                )
            }
        }
    }

    if (currencyOpen) {
        CurrencySheet(currency, onSelect = { viewModel.setCurrency(it); currencyOpen = false }, onDismiss = { currencyOpen = false })
    }
    when (sheet) {
        SettingsSheet.EditProfile -> EditProfileSheet(
            me.name, me.email, me.photo,
            onPickPhoto = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemovePhoto = viewModel::removePhoto,
            busy = busy, onSubmit = viewModel::updateProfile,
        ) { sheet = null }
        SettingsSheet.ChangePassword -> ChangePasswordSheet(busy, viewModel::changePassword) { sheet = null }
        SettingsSheet.DeleteAccount -> DeleteAccountSheet(
            busy = busy,
            onConfirm = { password, onResult ->
                viewModel.deleteAccount(password) { error -> if (error == null) onSignedOut() else onResult(error) }
            },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun ProfileCard(name: String, email: String, photo: String?, squad: Int, splits: Int, total: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(KhaataColors.Surface)) {
        Row(
            Modifier.fillMaxWidth().background(KhaataColors.PrimaryContainer).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name, size = 56.dp, tone = AvatarTone(KhaataColors.OnPrimaryContainer, KhaataColors.PrimaryContainer), photo = photo)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(name, style = MaterialTheme.typography.titleLarge, color = KhaataColors.OnPrimaryContainer)
                Text(email, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.OnPrimaryContainer.copy(alpha = 0.85f))
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ProfileStat("Squad", squad.toString(), Modifier.weight(1f))
            ProfileStat("Splits", splits.toString(), Modifier.weight(1f))
            ProfileStat("Total Split", total, Modifier.weight(1.5f), small = true)
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier, small: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = KhaataColors.Muted)
        Text(
            value,
            style = (if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall).copy(fontWeight = FontWeight.Bold),
            color = KhaataColors.OnBackground, maxLines = 1,
        )
    }
}

@Composable
private fun CurrencySheet(selected: Currency, onSelect: (Currency) -> Unit, onDismiss: () -> Unit) {
    com.example.khaata.ui.components.KhaataSheet("Currency", onDismiss) {
        Currency.entries.forEach { option ->
            val isSelected = option == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) KhaataColors.PrimaryContainer else KhaataColors.SurfaceHigh)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(option.label, style = MaterialTheme.typography.bodyLarge, color = KhaataColors.OnBackground, modifier = Modifier.weight(1f))
                if (isSelected) Icon(AppIcons.Check, null, tint = KhaataColors.OnBackground, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
