package com.example.khaata.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.ConfirmSheet
import com.example.khaata.ui.components.KhaataSheet
import com.example.khaata.ui.components.KhaataTextField
import com.example.khaata.ui.components.PrimaryButton
import com.example.khaata.ui.components.TextAction
import com.example.khaata.ui.theme.KhaataColors

@Composable
fun EditProfileSheet(
    initialName: String,
    initialEmail: String,
    photo: String?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    busy: Boolean,
    onSubmit: (name: String, email: String, onResult: (FormErrors?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var errors by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.listSaver(
        save = { listOf(it.first, it.second, it.third) },
        restore = { FormErrors(it[0], it[1], it[2]) },
    )) { mutableStateOf(FormErrors()) }
    val submit = { onSubmit(name, email) { result -> if (result == null) onDismiss() else errors = result } }

    KhaataSheet("Edit profile", onDismiss) {
        com.example.khaata.ui.components.Avatar(
            name.ifBlank { initialName }, size = 80.dp,
            tone = com.example.khaata.ui.theme.AvatarTone(KhaataColors.Primary, KhaataColors.OnPrimary),
            photo = photo,
            modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onPickPhoto),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextAction(if (photo == null) "Add photo" else "Change photo", onPickPhoto, enabled = !busy)
            if (photo != null) TextAction("Remove", onRemovePhoto, enabled = !busy)
        }
        KhaataTextField(name, { name = it; errors = errors.copy(first = null) }, "Your name", leadingIcon = AppIcons.Person, error = errors.first, enabled = !busy)
        KhaataTextField(
            email, { email = it; errors = errors.copy(second = null) }, "Email",
            leadingIcon = AppIcons.Mail, keyboardType = KeyboardType.Email, imeAction = ImeAction.Done,
            error = errors.second, enabled = !busy, onImeAction = { submit() },
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextAction("Cancel", onDismiss, Modifier.weight(1f), enabled = !busy)
            PrimaryButton("Save changes", { submit() }, loading = busy, modifier = Modifier.weight(2f))
        }
    }
}

@Composable
fun ChangePasswordSheet(
    busy: Boolean,
    onSubmit: (current: String, new: String, confirm: String, onResult: (FormErrors?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.listSaver(
        save = { listOf(it.first, it.second, it.third) },
        restore = { FormErrors(it[0], it[1], it[2]) },
    )) { mutableStateOf(FormErrors()) }
    val submit = { onSubmit(current, new, confirm) { result -> if (result == null) onDismiss() else errors = result } }

    KhaataSheet("Change password", onDismiss) {
        KhaataTextField(
            current, { current = it; errors = errors.copy(first = null) }, "Current password",
            placeholder = "Enter current password", leadingIcon = AppIcons.Lock, isPassword = true, error = errors.first, enabled = !busy,
        )
        KhaataTextField(
            new, { new = it; errors = errors.copy(second = null) }, "New password",
            placeholder = "Enter new password", leadingIcon = AppIcons.Lock, isPassword = true,
            error = errors.second, helper = "Use 8+ chars with letters and numbers", enabled = !busy,
        )
        KhaataTextField(
            confirm, { confirm = it; errors = errors.copy(third = null) }, "Confirm new password",
            placeholder = "Confirm new password", leadingIcon = AppIcons.Lock, isPassword = true, imeAction = ImeAction.Done,
            error = errors.third, enabled = !busy, onImeAction = { submit() },
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextAction("Cancel", onDismiss, Modifier.weight(1f), enabled = !busy)
            PrimaryButton("Update password", { submit() }, loading = busy, modifier = Modifier.weight(2f))
        }
    }
}

@Composable
fun DeleteAccountSheet(
    busy: Boolean,
    onConfirm: (password: String, onResult: (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val confirmed = typed == "DELETE"
    KhaataSheet("Delete account", onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(KhaataColors.NegativeContainer).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("No undo button", style = MaterialTheme.typography.titleMedium, color = KhaataColors.Negative)
            Text(
                "Deleting your account wipes your data, including expenses and friend connections. This is permanent.",
                style = MaterialTheme.typography.bodyLarge, color = KhaataColors.Negative,
            )
        }
        KhaataTextField(
            typed, { typed = it }, "Type DELETE to confirm",
            placeholder = "DELETE", leadingIcon = AppIcons.Delete, enabled = !busy,
        )
        KhaataTextField(
            password, { password = it; error = null }, "Your password",
            placeholder = "Enter your password", leadingIcon = AppIcons.Lock, isPassword = true,
            error = error, enabled = !busy,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextAction("Cancel", onDismiss, Modifier.weight(1f), enabled = !busy)
            PrimaryButton(
                "Delete account", { onConfirm(password) { result -> error = result } }, enabled = confirmed, loading = busy, loadingText = "Deleting...",
                containerColor = KhaataColors.NegativeContainer, contentColor = KhaataColors.Negative,
                modifier = Modifier.weight(1.5f),
            )
        }
    }
}
