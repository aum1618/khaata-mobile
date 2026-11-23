package com.example.khaata.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.khaata.ui.theme.AvatarTone
import com.example.khaata.ui.theme.KhaataColors

/** Rounded container used for every grouped block of content. */
@Composable
fun KhaataCard(
    modifier: Modifier = Modifier,
    color: Color = KhaataColors.Surface,
    cornerRadius: Dp = 28.dp,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Circle with the person's initials. */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tone: AvatarTone = AvatarTone.forName(name),
    /** Base64 JPEG profile picture; falls back to initials when null or undecodable. */
    photo: String? = null,
) {
    val bitmap = remember(photo) { photo?.let(::decodePhoto) }
    Box(
        modifier.size(size).clip(CircleShape).background(tone.container),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                initials(name),
                color = tone.content,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private fun decodePhoto(base64: String): ImageBitmap? = runCatching {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

fun initials(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

/** Small stat block: label on top, big value below (Squad / Hub tiles). */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = KhaataColors.Surface,
    labelColor: Color = KhaataColors.Muted,
    valueColor: Color = KhaataColors.OnBackground,
    valueStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleLarge,
) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(container).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = labelColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(value, style = valueStyle, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Rounded status pill ("Settled", "Active", "3 bills", ...). */
@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = KhaataColors.SurfaceHigh,
    content: Color = KhaataColors.Muted,
    icon: ImageVector? = null,
) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(container).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

/** Red banner for form-level errors ("Incorrect email or password"). */
@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(KhaataColors.NegativeContainer).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Warning, contentDescription = null, tint = KhaataColors.Negative, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Negative)
    }
}

/** App logo tile shown on splash and auth screens. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size / 3)).background(KhaataColors.PrimaryContainer),
        contentAlignment = Alignment.Center,
    ) { Icon(AppIcons.Wallet, contentDescription = null, tint = KhaataColors.OnPrimaryContainer, modifier = Modifier.size(size / 3)) }
}

@Composable
fun BrandHeader(subtitle: String, modifier: Modifier = Modifier, compact: Boolean = false, large: Boolean = false) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BrandMark(size = when { compact -> 56.dp; large -> 96.dp; else -> 72.dp })
        Text(
            "Khaata",
            style = if (large) MaterialTheme.typography.displaySmall.copy(fontSize = 42.sp) else MaterialTheme.typography.displaySmall,
            color = KhaataColors.OnBackground, modifier = Modifier.padding(top = 6.dp),
        )
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KhaataColors.Muted)
    }
}
