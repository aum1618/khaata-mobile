package com.example.khaata.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.khaata.ui.theme.KhaataColors

/** Standard bottom sheet: drag handle, title, scrollable body that lifts above the keyboard. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhaataSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KhaataColors.Sheet,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = KhaataColors.Muted) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = KhaataColors.OnBackground)
            content()
        }
    }
}

/** Confirmation sheet for destructive or irreversible actions. */
@Composable
fun ConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
    loading: Boolean = false,
    confirmEnabled: Boolean = true,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    KhaataSheet(title = title, onDismiss = onDismiss) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Muted)
        extra()
        if (destructive) {
            DestructiveButton(confirmLabel, onConfirm, enabled = confirmEnabled, loading = loading)
        } else {
            PrimaryButton(confirmLabel, onConfirm, enabled = confirmEnabled, loading = loading)
        }
        TextAction("Cancel", onDismiss, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
    }
}

/** Centered confirmation dialog with a trash badge, used for deleting a bill. */
@Composable
fun ConfirmDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    loading: Boolean = false,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.foundation.layout.Column(
            Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(32.dp))
                .background(KhaataColors.Sheet)
                .padding(24.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp),
        ) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(56.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(KhaataColors.NegativeContainer),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                androidx.compose.material3.Icon(AppIcons.Delete, null, tint = KhaataColors.Negative)
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = KhaataColors.OnBackground)
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                TextAction("Cancel", onDismiss, modifier = Modifier.weight(1f))
                PrimaryButton(
                    confirmLabel, onConfirm, loading = loading, loadingText = "Deleting...",
                    containerColor = KhaataColors.NegativeContainer, contentColor = KhaataColors.Negative,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
