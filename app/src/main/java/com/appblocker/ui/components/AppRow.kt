package com.appblocker.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appblocker.model.AppEntry
import com.appblocker.ui.theme.SurfaceBorder
import com.appblocker.ui.theme.SurfaceCard
import com.appblocker.ui.theme.SurfaceElevated
import com.appblocker.ui.theme.TealAccent
import com.appblocker.ui.theme.TealBorder
import com.appblocker.ui.theme.TealContainer
import com.appblocker.ui.theme.TextPrimary
import com.appblocker.ui.theme.TextSecondary
import com.appblocker.util.TimeFormatter

@Composable
fun AppIconImage(
    icon: Drawable?,
    contentDescription: String,
    sizeDp: Int = 44
) {
    val bitmap: ImageBitmap? = remember(icon) {
        icon?.let { drawableToBitmap(it, sizePx = 128).asImageBitmap() }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = contentDescription,
                tint = TextSecondary,
                modifier = Modifier.size((sizeDp * 0.6).dp)
            )
        }
    }
}

@Composable
fun AppRow(
    app: AppEntry,
    isBlocked: Boolean,
    blockedSinceMillis: Long?,
    nowMillis: Long,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isBlocked) TealBorder else SurfaceBorder
    val containerColor = if (isBlocked) TealContainer.copy(alpha = 0.55f) else SurfaceCard

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(icon = app.icon, contentDescription = app.label, sizeDp = 44)

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = app.label,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isBlocked && blockedSinceMillis != null) {
                val elapsed = (nowMillis - blockedSinceMillis).coerceAtLeast(0L)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Blocked ${TimeFormatter.formatDuration(elapsed)}",
                        color = TealAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                Text(
                    text = app.packageName,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = isBlocked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF06201D),
                checkedTrackColor = TealAccent,
                checkedBorderColor = TealAccent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = SurfaceBorder
            )
        )
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: sizePx
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: sizePx
    val bitmap = Bitmap.createBitmap(
        width.coerceAtMost(sizePx),
        height.coerceAtMost(sizePx),
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
