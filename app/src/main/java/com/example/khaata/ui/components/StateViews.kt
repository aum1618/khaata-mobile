package com.example.khaata.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.khaata.ui.theme.KhaataColors

/** Centred message with an icon tile, optional action. Used for empty, error and denied states. */
@Composable
fun MessageState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    tileColor: Color = KhaataColors.PrimaryContainer,
    iconTint: Color = KhaataColors.OnPrimaryContainer,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)).background(tileColor),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(36.dp)) }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = KhaataColors.OnBackground, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Muted, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            PrimaryButton(actionLabel, onAction, modifier = Modifier.widthIn(max = 280.dp).padding(top = 8.dp))
        }
    }
}

@Composable
fun ErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier, message: String = "We couldn't load this right now. Check your connection and try again.") {
    MessageState(
        icon = AppIcons.CloudOff,
        title = "Something went wrong",
        message = message,
        actionLabel = "Try again",
        onAction = onRetry,
        tileColor = KhaataColors.NegativeContainer,
        iconTint = KhaataColors.Negative,
        modifier = modifier,
    )
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KhaataColors.Primary)
    }
}

/** Pulsing placeholder block for loading skeletons. */
@Composable
fun SkeletonBlock(height: Dp, modifier: Modifier = Modifier, cornerRadius: Dp = 28.dp) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .alpha(alpha)
            .clip(RoundedCornerShape(cornerRadius))
            .background(KhaataColors.Surface),
    )
}

/** The playful four-shape loader used on full-screen loading states. */
@Composable
fun ShapesLoader(text: String, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "loader")
    val pulse by transition.animateFloat(
        initialValue = 0.85f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse",
    )
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.clip(RoundedCornerShape(12.dp)).background(KhaataColors.Primary))
                Box(Modifier.size(36.dp).graphicsLayer { scaleX = 2f - pulse; scaleY = 2f - pulse }.clip(CircleShape).background(Color(0xFF8FD8E8)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).graphicsLayer { scaleX = 2f - pulse; scaleY = 2f - pulse }.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFC38A)))
                Box(Modifier.size(36.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.clip(CircleShape).background(KhaataColors.PrimaryContainer))
            }
        }
        Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal), color = KhaataColors.Muted)
    }
}
