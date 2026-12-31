package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppId
import com.example.model.ContextMenuState
import com.example.model.CreateItemKind
import com.example.model.DesktopShortcut
import com.example.model.DesktopWallpaper
import com.example.model.InstalledAppInfo
import com.example.model.ShortcutType
import com.example.system.AppLaunchMode
import com.example.system.DesktopWebAppCatalog
import com.example.system.DesktopWebAppSpec
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber
import kotlin.math.roundToInt

@Composable
fun DesktopWallpaperLayer(
    wallpaper: DesktopWallpaper,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(SlateObsidian)) {
        when (wallpaper) {
            DesktopWallpaper.CYBER_GRID -> {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_wallpaper_slate)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_wallpaper_slate,
                    contentDescription = stringResource(R.string.cd_wallpaper),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            DesktopWallpaper.UBUNTU_DARK -> {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_wallpaper_ubuntu_night)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_wallpaper_ubuntu_night,
                    contentDescription = stringResource(R.string.cd_wallpaper),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            DesktopWallpaper.KALI_MATRIX -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF06211A), Color(0xFF050E10), Color(0xFF020608)),
                            ),
                        ),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val colStep = 28.dp.toPx()
                    val rowStep = 18.dp.toPx()
                    var col = 0
                    var x = colStep * 0.5f
                    while (x < size.width) {
                        var row = 0
                        var y = rowStep
                        while (y < size.height) {
                            val hash = ((col * 37 + row * 17) % 13)
                            if (hash < 4) {
                                val alpha = when (hash) {
                                    0 -> 0.30f
                                    1 -> 0.16f
                                    else -> 0.08f
                                }
                                drawLine(
                                    color = Color(0xFF34D399).copy(alpha = alpha),
                                    start = Offset(x, y),
                                    end = Offset(x, y + rowStep * 0.55f),
                                    strokeWidth = 2.4f,
                                )
                            }
                            row++
                            y += rowStep
                        }
                        col++
                        x += colStep
                    }
                }
            }

            DesktopWallpaper.ARCH_MINIMAL -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0C1424), SlateCanvas, SlateObsidian),
                            ),
                        ),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.62f
                    val cy = size.height * 0.48f
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = 0.07f),
                        radius = size.minDimension * 0.55f,
                        center = Offset(cx, cy),
                    )
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx, size.height * 0.14f)
                        lineTo(cx + size.minDimension * 0.32f, size.height * 0.82f)
                        lineTo(cx, size.height * 0.66f)
                        lineTo(cx - size.minDimension * 0.32f, size.height * 0.82f)
                        close()
                    }
                    drawPath(path = path, color = Color(0xFF38BDF8).copy(alpha = 0.11f))
                }
            }
        }
        // Subtle vignette to maximize icon & window contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.34f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun DesktopShortcutCanvas(
    shortcuts: List<DesktopShortcut>,
    installedAppsByPackage: Map<String, InstalledAppInfo>,
    onDesktopTap: () -> Unit,
    onDesktopContextMenu: (Float, Float) -> Unit,
    onShortcutTap: (DesktopShortcut) -> Unit,
    onShortcutContextMenu: (DesktopShortcut, Float, Float) -> Unit,
    onShortcutMove: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onDesktopTap() },
                    onLongPress = { offset ->
                        onDesktopContextMenu(
                            with(density) { offset.x.toDp().value },
                            with(density) { offset.y.toDp().value },
                        )
                    },
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            val pos = event.changes.firstOrNull()?.position ?: continue
                            onDesktopContextMenu(
                                with(density) { pos.x.toDp().value },
                                with(density) { pos.y.toDp().value },
                            )
                        }
                    }
                }
            },
    ) {
        shortcuts.forEach { shortcut ->
            DesktopShortcutTile(
                shortcut = shortcut,
                installedApp = shortcut.packageName?.let { installedAppsByPackage[it] },
                onTap = { onShortcutTap(shortcut) },
                onLongPress = { xDp, yDp -> onShortcutContextMenu(shortcut, xDp, yDp) },
                onDragBy = { dxDp, dyDp -> onShortcutMove(shortcut.id, dxDp, dyDp) },
            )
        }
    }
}

@Composable
private fun DesktopShortcutTile(
    shortcut: DesktopShortcut,
    installedApp: InstalledAppInfo?,
    onTap: () -> Unit,
    onLongPress: (Float, Float) -> Unit,
    onDragBy: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val offsetXPx = with(density) { shortcut.xDp.dp.roundToPx() }
    val offsetYPx = with(density) { shortcut.yDp.dp.roundToPx() }

    Column(
        modifier = Modifier
            .offset { IntOffset(offsetXPx, offsetYPx) }
            .width(88.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isHovered) Color.White.copy(alpha = 0.14f) else Color.Transparent,
            )
            .border(
                width = 1.dp,
                color = if (isHovered) ElectricSky.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
            )
            .hoverable(interactionSource)
            .testTag("shortcut_${shortcut.id}")
            .pointerInput(shortcut.id) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { localOffset ->
                        val gx = shortcut.xDp + with(density) { localOffset.x.toDp().value }
                        val gy = shortcut.yDp + with(density) { localOffset.y.toDp().value }
                        onLongPress(gx, gy)
                    },
                )
            }
            .pointerInput(shortcut.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragBy(
                        with(density) { dragAmount.x.toDp().value },
                        with(density) { dragAmount.y.toDp().value },
                    )
                }
            }
            .pointerInput(shortcut.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            val local = event.changes.firstOrNull()?.position ?: continue
                            val gx = shortcut.xDp + with(density) { local.x.toDp().value }
                            val gy = shortcut.yDp + with(density) { local.y.toDp().value }
                            onLongPress(gx, gy)
                        }
                    }
                }
            }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (shortcut.type) {
            ShortcutType.BUILT_IN_APP -> BuiltInAppIconBadge(
                appId = shortcut.appId ?: AppId.TERMINAL,
                size = 46.dp,
            )
            ShortcutType.ANDROID_APP -> AndroidAppIconView(
                drawable = installedApp?.icon,
                contentDescription = shortcut.label,
                size = 46.dp,
            )
            ShortcutType.FOLDER -> FileOrFolderBadge(isFolder = true, size = 46.dp)
            ShortcutType.FILE -> FileOrFolderBadge(isFolder = false, size = 46.dp)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = shortcut.label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DesktopContextMenuOverlay(
    menuState: ContextMenuState,
    desktopWidthDp: Float,
    desktopHeightDp: Float,
    targetShortcut: DesktopShortcut?,
    onDismiss: () -> Unit,
    onOpenShortcut: (DesktopShortcut) -> Unit,
    onLaunchShortcutWithMode: (DesktopShortcut, AppLaunchMode) -> Unit = { sc, _ -> onOpenShortcut(sc) },
    onOpenDesktopWebApp: (DesktopWebAppSpec) -> Unit = {},
    onRemoveShortcut: (String) -> Unit,
    onNewFolder: () -> Unit,
    onNewFile: () -> Unit,
    onOpenTerminal: () -> Unit,
    onChangeWallpaper: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    onDefaultLauncher: () -> Unit,
    onRefreshApps: () -> Unit,
) {
    if (!menuState.isVisible) return

    val webAppMatch = if (targetShortcut?.type == ShortcutType.ANDROID_APP) {
        DesktopWebAppCatalog.match(targetShortcut.packageName, targetShortcut.label)
    } else {
        null
    }

    val menuWidthDp = 232f
    val menuHeightDp = when {
        targetShortcut == null -> 284f
        targetShortcut.type == ShortcutType.ANDROID_APP && webAppMatch != null -> 228f
        targetShortcut.type == ShortcutType.ANDROID_APP -> 180f
        else -> 124f
    }
    val clampedX = menuState.xDp.coerceIn(8f, (desktopWidthDp - menuWidthDp - 8f).coerceAtLeast(8f))
    val clampedY = menuState.yDp.coerceIn(8f, (desktopHeightDp - menuHeightDp - 8f).coerceAtLeast(8f))

    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Surface(
            modifier = Modifier
                .offset {
                    IntOffset(
                        with(density) { clampedX.dp.roundToPx() },
                        with(density) { clampedY.dp.roundToPx() },
                    )
                }
                .width(menuWidthDp.dp)
                .testTag("desktop_context_menu"),
            shape = RoundedCornerShape(12.dp),
            color = SlatePanel.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                if (targetShortcut != null) {
                    if (targetShortcut.type == ShortcutType.ANDROID_APP) {
                        if (webAppMatch != null) {
                            ContextMenuItemRow(
                                icon = Icons.Rounded.OpenInBrowser,
                                label = "Desktop Web-App (${webAppMatch.label})",
                                tint = TerminalEmerald,
                                onClick = {
                                    onDismiss()
                                    onOpenDesktopWebApp(webAppMatch)
                                },
                            )
                        }
                        ContextMenuItemRow(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            label = "Open in Freeform Window",
                            tint = ElectricSky,
                            onClick = { onLaunchShortcutWithMode(targetShortcut, AppLaunchMode.FREEFORM) },
                        )
                        ContextMenuItemRow(
                            icon = Icons.Rounded.ScreenLockLandscape,
                            label = "Open with Landscape Lock",
                            tint = UbuntuAmber,
                            onClick = { onLaunchShortcutWithMode(targetShortcut, AppLaunchMode.LANDSCAPE_LOCK) },
                        )
                    } else {
                        ContextMenuItemRow(
                            icon = Icons.Rounded.OpenInNew,
                            label = stringResource(R.string.menu_open),
                            onClick = { onOpenShortcut(targetShortcut) },
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 10.dp),
                        color = SlateBorder.copy(alpha = 0.6f),
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.menu_unpin),
                        tint = DangerRose,
                        onClick = { onRemoveShortcut(targetShortcut.id) },
                    )
                } else {
                    ContextMenuItemRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = stringResource(R.string.menu_new_folder),
                        onClick = onNewFolder,
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.NoteAdd,
                        label = stringResource(R.string.menu_new_file),
                        onClick = onNewFile,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 10.dp),
                        color = SlateBorder.copy(alpha = 0.6f),
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.Terminal,
                        label = stringResource(R.string.menu_open_terminal),
                        onClick = onOpenTerminal,
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.Wallpaper,
                        label = stringResource(R.string.menu_wallpaper),
                        onClick = onChangeWallpaper,
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.Apps,
                        label = stringResource(R.string.menu_app_drawer),
                        onClick = onOpenAppDrawer,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 10.dp),
                        color = SlateBorder.copy(alpha = 0.6f),
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.Home,
                        label = stringResource(R.string.menu_default_launcher),
                        onClick = onDefaultLauncher,
                    )
                    ContextMenuItemRow(
                        icon = Icons.Rounded.Refresh,
                        label = "Refresh Apps",
                        onClick = onRefreshApps,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMenuItemRow(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (hovered) SlateSurface else Color.Transparent)
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tint == TextPrimary) TextSecondary else tint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CreateDesktopItemDialog(
    kind: CreateItemKind?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    if (kind == null) return
    var name by remember(kind) {
        mutableStateOf(if (kind == CreateItemKind.FOLDER) "new-project" else "script.kt")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SlatePanel,
            border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.widthIn(min = 320.dp, max = 420.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (kind == CreateItemKind.FOLDER) "Create New Folder" else "Create New File",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Saved inside ~/devdesk_home and pinned to your desktop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(if (kind == CreateItemKind.FOLDER) "Folder name" else "File name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricSky,
                        unfocusedBorderColor = SlateBorder,
                        focusedLabelColor = ElectricSky,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ElectricSky,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_item_input"),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(name) },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricSky,
                            contentColor = SlateObsidian,
                        ),
                        modifier = Modifier.testTag("create_item_confirm"),
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }
}
