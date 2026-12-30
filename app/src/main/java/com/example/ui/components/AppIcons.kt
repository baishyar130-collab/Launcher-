package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppId
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.UbuntuAmber

@Composable
fun BuiltInAppIconBadge(
    appId: AppId,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val (icon, topColor, bottomColor, tintColor) = remember(appId) {
        appIconVisualSpec(appId)
    }
    val corner = (size.value * 0.28f).dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(topColor, bottomColor)))
            .border(1.dp, tintColor.copy(alpha = 0.45f), RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

@Composable
fun FileOrFolderBadge(
    isFolder: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val corner = (size.value * 0.28f).dp
    val accent = if (isFolder) UbuntuAmber else ElectricSky
    val bgTop = if (isFolder) Color(0xFF3E2414) else Color(0xFF142A3E)
    val bgBottom = Color(0xFF111827)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(bgTop, bgBottom)))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isFolder) Icons.Rounded.Folder else Icons.Rounded.Description,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

@Composable
fun AndroidAppIconView(
    drawable: Drawable?,
    contentDescription: String?,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(drawable) { drawable?.toSafeBitmap(128) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape((size.value * 0.24f).dp)),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape((size.value * 0.24f).dp))
                .background(SlateSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape((size.value * 0.24f).dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = ElectricSky,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

private data class AppIconSpec(
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color,
    val tintColor: Color,
)

private fun appIconVisualSpec(appId: AppId): AppIconSpec = when (appId) {
    AppId.BROWSER -> AppIconSpec(
        icon = Icons.Rounded.Public,
        topColor = Color(0xFF0C3A5E),
        bottomColor = Color(0xFF10203A),
        tintColor = ElectricSky,
    )
    AppId.CODE_EDITOR -> AppIconSpec(
        icon = Icons.Rounded.Code,
        topColor = Color(0xFF28205A),
        bottomColor = Color(0xFF141834),
        tintColor = IndigoAccent,
    )
    AppId.TERMINAL -> AppIconSpec(
        icon = Icons.Rounded.Terminal,
        topColor = Color(0xFF093A30),
        bottomColor = Color(0xFF0E1D24),
        tintColor = TerminalEmerald,
    )
    AppId.FILE_MANAGER -> AppIconSpec(
        icon = Icons.Rounded.Folder,
        topColor = Color(0xFF4A2512),
        bottomColor = Color(0xFF1E1B24),
        tintColor = UbuntuAmber,
    )
    AppId.INSTALLED_APPS -> AppIconSpec(
        icon = Icons.Rounded.Apps,
        topColor = Color(0xFF1E3252),
        bottomColor = Color(0xFF111C2F),
        tintColor = Color(0xFF60A5FA),
    )
    AppId.SETTINGS -> AppIconSpec(
        icon = Icons.Rounded.Settings,
        topColor = Color(0xFF283447),
        bottomColor = Color(0xFF141C2B),
        tintColor = Color(0xFFCBD5E1),
    )
}

private fun Drawable.toSafeBitmap(targetPx: Int): Bitmap? {
    return runCatching {
        if (this is BitmapDrawable && this.bitmap != null && !this.bitmap.isRecycled) {
            return this.bitmap
        }
        val width = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(targetPx) else targetPx
        val height = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(targetPx) else targetPx
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp
    }.getOrNull()
}
