package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppId
import com.example.model.DesktopWindow
import com.example.model.InstalledAppInfo
import com.example.model.SystemStatus
import com.example.model.WorkspaceInfo
import com.example.ui.theme.DangerRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlatePanelTranslucent
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber

@Composable
fun TaskbarPanel(
    workspaces: List<WorkspaceInfo>,
    activeWorkspaceId: Int,
    windows: List<DesktopWindow>,
    activeWindowId: String?,
    pinnedTaskbarApps: List<InstalledAppInfo> = emptyList(),
    recentExternalApps: List<InstalledAppInfo> = emptyList(),
    systemStatus: SystemStatus,
    isStartMenuOpen: Boolean,
    isSystemTrayOpen: Boolean,
    isPortraitMode: Boolean,
    isKeyboardOpen: Boolean = false,
    isCompactWidth: Boolean,
    onToggleStartMenu: () -> Unit,
    onSelectWorkspace: (Int) -> Unit,
    onWindowTabClick: (String) -> Unit,
    onExternalAppClick: (String) -> Unit = {},
    onDismissExternalApp: (String) -> Unit = {},
    onLaunchPinnedApp: (String) -> Unit = {},
    onUnpinTaskbarApp: (InstalledAppInfo) -> Unit = {},
    onToggleSystemTray: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleKeyboard: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val taskScrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(SlatePanelTranslucent)
            .border(width = 0.75.dp, color = SlateBorder.copy(alpha = 0.65f))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Apps
        SlimStartButton(
            isOpen = isStartMenuOpen,
            compact = isCompactWidth,
            accent = accent,
            onClick = onToggleStartMenu,
        )

        VerticalDivider(
            modifier = Modifier
                .height(16.dp)
                .padding(horizontal = 4.dp),
            color = SlateBorder.copy(alpha = 0.55f),
        )

        // Workspaces: compact pills so center task strip stays spacious
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            workspaces.forEach { ws ->
                val isCurrent = ws.id == activeWorkspaceId
                SlimWorkspacePill(
                    workspace = ws,
                    isActive = isCurrent,
                    compact = true,
                    accent = accent,
                    onClick = { onSelectWorkspace(ws.id) },
                )
            }
        }

        VerticalDivider(
            modifier = Modifier
                .height(16.dp)
                .padding(horizontal = 5.dp),
            color = SlateBorder.copy(alpha = 0.55f),
        )

        // Center: Windows-style Running Apps Taskbar Strip (active, minimized, & external Android apps)
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(taskScrollState)
                .testTag("taskbar_running_strip"),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            windows.forEach { window ->
                val isActive = window.id == activeWindowId &&
                    !window.isMinimized &&
                    window.workspaceId == activeWorkspaceId
                val isBackground = window.isMinimized || window.workspaceId != activeWorkspaceId
                RunningWindowTaskPill(
                    window = window,
                    isActive = isActive,
                    isBackground = isBackground,
                    compact = isCompactWidth,
                    accent = accent,
                    onClick = { onWindowTabClick(window.id) },
                )
            }

            if (windows.isNotEmpty() && recentExternalApps.isNotEmpty()) {
                VerticalDivider(
                    modifier = Modifier
                        .height(14.dp)
                        .padding(horizontal = 2.dp),
                    color = SlateBorder.copy(alpha = 0.45f),
                )
            }

            recentExternalApps.forEach { app ->
                RunningExternalAppTaskPill(
                    app = app,
                    compact = isCompactWidth,
                    onClick = { onExternalAppClick(app.packageName) },
                    onLongClick = { onDismissExternalApp(app.packageName) },
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Right: Clear Keyboard Toggle ("Keyboard" on wide, icon on compact)
        SlimKeyboardButton(
            isOpen = isKeyboardOpen,
            compact = isCompactWidth,
            onClick = onToggleKeyboard,
        )

        Spacer(modifier = Modifier.width(3.dp))

        // Right: Orientation Toggle
        val rotateCd = stringResource(
            if (isPortraitMode) R.string.cd_toggle_orientation_landscape
            else R.string.cd_toggle_orientation_portrait,
        )
        Box(
            modifier = Modifier
                .height(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isPortraitMode) UbuntuAmber.copy(alpha = 0.18f) else SlateSurface.copy(alpha = 0.65f))
                .clickable(onClick = onToggleOrientation)
                .semantics { contentDescription = rotateCd }
                .testTag("taskbar_rotate_button")
                .padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPortraitMode) Icons.Rounded.StayCurrentLandscape else Icons.Rounded.StayCurrentPortrait,
                contentDescription = null,
                tint = if (isPortraitMode) UbuntuAmber else accent,
                modifier = Modifier.size(15.dp),
            )
        }

        VerticalDivider(
            modifier = Modifier
                .height(16.dp)
                .padding(horizontal = 4.dp),
            color = SlateBorder.copy(alpha = 0.55f),
        )

        // Right: Minimal Battery + Clock
        SlimSystemTray(
            status = systemStatus,
            isOpen = isSystemTrayOpen,
            accent = accent,
            onClick = onToggleSystemTray,
        )
    }
}

private fun shortWindowTaskLabel(window: DesktopWindow): String {
    if (window.webAppTabId != null) {
        return window.title
            .substringBefore(" ·")
            .substringBefore(" —")
            .trim()
            .ifEmpty { "Web" }
    }
    return when (window.appId) {
        AppId.CODE_EDITOR -> "Code"
        AppId.BROWSER -> "Browser"
        AppId.TERMINAL -> "Terminal"
        AppId.FILE_MANAGER -> "Files"
        AppId.INSTALLED_APPS -> "Apps"
        AppId.SETTINGS -> "Settings"
    }
}

@Composable
private fun RunningWindowTaskPill(
    window: DesktopWindow,
    isActive: Boolean,
    isBackground: Boolean,
    compact: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val label = remember(window.appId, window.title, window.webAppTabId) {
        shortWindowTaskLabel(window)
    }
    val statusText = when {
        isActive -> "active"
        window.isMinimized -> "minimized"
        else -> "running in background"
    }
    val bgColor = when {
        isActive -> accent.copy(alpha = 0.24f)
        isBackground -> SlateSurface.copy(alpha = 0.34f)
        else -> SlateSurface.copy(alpha = 0.58f)
    }
    val borderColor = when {
        isActive -> accent.copy(alpha = 0.72f)
        isBackground -> SlateBorder.copy(alpha = 0.26f)
        else -> SlateBorder.copy(alpha = 0.48f)
    }

    Box(
        modifier = Modifier
            .height(25.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(width = 0.75.dp, color = borderColor, shape = RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$label window, $statusText" }
            .testTag("taskbar_window_${window.appId.name.lowercase()}_${window.id.takeLast(6)}"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            BuiltInAppIconBadge(
                appId = window.appId,
                size = 14.dp,
            )
            if (!compact) {
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isActive -> TextPrimary
                        isBackground -> TextMuted
                        else -> TextSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Bottom indicator: glowing accent bar when active, subtle active dot when running in background
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.5.dp)
                    .size(width = if (isBackground) 4.dp else 8.dp, height = 2.5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isBackground) TerminalEmerald.copy(alpha = 0.75f)
                        else accent.copy(alpha = 0.55f),
                    ),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RunningExternalAppTaskPill(
    app: InstalledAppInfo,
    compact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(25.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(SlateSurface.copy(alpha = 0.36f))
            .border(
                width = 0.75.dp,
                color = SlateBorder.copy(alpha = 0.30f),
                shape = RoundedCornerShape(6.dp),
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics { contentDescription = "Switch to ${app.label} running in background" }
            .testTag("taskbar_ext_${app.packageName}"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            AndroidAppIconView(
                drawable = app.icon,
                contentDescription = null,
                size = 14.dp,
            )
            if (!compact) {
                Text(
                    text = app.label.take(12),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Subtle active dot showing this external Android app is running in the background
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 1.5.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(UbuntuAmber.copy(alpha = 0.85f)),
        )
    }
}

@Composable
private fun SlimStartButton(
    isOpen: Boolean,
    compact: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val cd = stringResource(R.string.cd_applications_menu)

    Row(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    isOpen -> accent.copy(alpha = 0.24f)
                    hovered -> SlateSurfaceElevated
                    else -> Color.Transparent
                },
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd }
            .testTag("taskbar_start_button")
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = null,
            tint = if (isOpen) accent else TextPrimary,
            modifier = Modifier.size(15.dp),
        )
        if (!compact) {
            Text(
                text = "Apps",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isOpen) accent else TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SlimWorkspacePill(
    workspace: WorkspaceInfo,
    isActive: Boolean,
    compact: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) accent.copy(alpha = 0.22f) else SlateSurface.copy(alpha = 0.5f))
            .border(
                width = 0.75.dp,
                color = if (isActive) accent.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.35f),
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .testTag("workspace_pill_${workspace.id}")
            .padding(horizontal = if (compact) 7.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = workspace.id.toString(),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (isActive) accent else TextSecondary,
        )
        if (!compact) {
            Text(
                text = workspace.name,
                fontSize = 10.5.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isActive) TextPrimary else TextMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SlimKeyboardButton(
    isOpen: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isOpen) TerminalEmerald.copy(alpha = 0.24f)
                else SlateSurface.copy(alpha = 0.65f),
            )
            .border(
                width = 0.75.dp,
                color = if (isOpen) TerminalEmerald.copy(alpha = 0.75f)
                else SlateBorder.copy(alpha = 0.45f),
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = if (isOpen) "Hide custom keyboard" else "Show custom keyboard"
            }
            .testTag("taskbar_keyboard_button")
            .padding(horizontal = if (compact) 7.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Keyboard,
            contentDescription = null,
            tint = if (isOpen) TerminalEmerald else TextPrimary,
            modifier = Modifier.size(15.dp),
        )
        if (!compact) {
            Text(
                text = "Keyboard",
                fontSize = 10.5.sp,
                fontWeight = if (isOpen) FontWeight.Bold else FontWeight.Medium,
                color = if (isOpen) TerminalEmerald else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SlimSystemTray(
    status: SystemStatus,
    isOpen: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val batteryIcon = when {
        status.isCharging -> Icons.Rounded.BatteryChargingFull
        status.batteryPercent >= 90 -> Icons.Rounded.BatteryFull
        else -> Icons.Rounded.BatteryStd
    }
    val batteryTint = when {
        status.isCharging -> TerminalEmerald
        status.batteryPercent <= 20 -> DangerRose
        else -> TextSecondary
    }
    val cd = stringResource(R.string.cd_system_tray)

    Row(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isOpen) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd }
            .testTag("taskbar_system_tray")
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = batteryIcon,
            contentDescription = "Battery ${status.batteryPercent}%",
            tint = batteryTint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "${status.batteryPercent}%",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Text(
            text = status.timeText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
    }
}
