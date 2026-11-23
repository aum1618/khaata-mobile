package com.example.khaata.ui.screens.denied

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.khaata.ui.components.AppIcons
import com.example.khaata.ui.components.MessageState
import com.example.khaata.ui.theme.KhaataColors

@Composable
fun AccessDeniedScreen(onBackToHub: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        MessageState(
            icon = AppIcons.Shield,
            title = "Access denied",
            message = "You do not have access to this page.",
            actionLabel = "Back to hub",
            onAction = onBackToHub,
            tileColor = KhaataColors.NegativeContainer,
            iconTint = KhaataColors.Negative,
        )
    }
}
