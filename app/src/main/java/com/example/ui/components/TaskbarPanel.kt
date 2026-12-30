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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.R
import com.example.model.DesktopWindow
import com.example.model.InstalledAppInfo
import com.example.model.SystemStatus
import com.example.model.WorkspaceInfo
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlatePanel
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
    systemStatus: SystemStatus,
    isStartMenuOpen: Boolean,
    isSystemTrayOpen: Boolean,
    isPortraitMode: Boolean,
    isKeyboardOpen: Boolean = false,
    isCompactWidth: Boolean,
    onToggleStartMenu: () -> Unit,
    onSelectWorkspace: (Int) -> Unit,
    onWindowTabClick: (String) -> Unit,
    onLaunchPinnedApp: (String) -> Unit = {},
    onUnpinTaskbarApp: (InstalledAppInfo) -> Unit = {},
    onToggleSystemTray: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleKeyboard: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(SlatePanelTranslucent)
            .border(
                width = 1.dp,
                color = SlateBorder.copy(alpha = 0.65f),
            )
            .padding(horizontal = if (isCompactWidth) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Applications / Start Menu button
        StartMenuButton(
            isOpen = isStartMenuOpen,
            compact = isCompactWidth,
            onClick = onToggleStartMenu,
        )

        VerticalDivider(
            modifier = Modifier.padding(
                horizontal = if (isCompactWidth) 3.dp else 6.dp,
                vertical = 10.dp,
            ),
            color = SlateBorder.copy(alpha = 0.6f),
        )

        // Center: Workspace Switcher + Open Window Tabs
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                workspaces.forEach { ws ->
                    val isCurrent = ws.id == activeWorkspaceId
                    val hasWindows = windows.any { it.workspaceId == ws.id }
                    WorkspacePill(
                        workspace = ws,
                        isActive = isCurrent,
                        hasOpenWindows = hasWindows,
                        compact = isCompactWidth,
                        onClick = { onSelectWorkspace(ws.id) },
                    )
                }
            }

            if (pinnedTaskbarApps.isNotEmpty() || !isCompactWidth || windows.isNotEmpty()) {
                VerticalDivider(
                    modifier = Modifier.padding(
                        horizontal = if (isCompactWidth) 3.dp else 6.dp,
                        vertical = 10.dp,
                    ),
                    color = SlateBorder.copy(alpha = 0.6f),
                )
            }

            // Pinned Android Apps + Active / Minimized Window Tabs
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pinnedTaskbarApps.forEach { app ->
                    TaskbarPinnedAndroidApp(
                        app = app,
                        onLaunch = { onLaunchPinnedApp(app.packageName) },
                        onUnpin = { onUnpinTaskbarApp(app) },
                    )
                }
                if (pinnedTaskbarApps.isNotEmpty() && windows.isNotEmpty()) {
                    VerticalDivider(
                        modifier = Modifier
                            .height(22.dp)
                            .padding(horizontal = 2.dp),
                        color = SlateBorder.copy(alpha = 0.55f),
                    )
                }
                windows.forEach { win ->
                    val isFocused = win.id == activeWindowId && !win.isMinimized && win.workspaceId == activeWorkspaceId
                    TaskbarWindowTab(
                        window = win,
                        isFocused = isFocused,
                        compact = isCompactWidth,
                        onClick = { onWindowTabClick(win.id) },
                    )
                }
            }
        }

        VerticalDivider(
            modifier = Modifier.padding(
                horizontal = if (isCompactWidth) 2.dp else 6.dp,
                vertical = 10.dp,
            ),
            color = SlateBorder.copy(alpha = 0.6f),
        )

        // Right: Floating Developer Keyboard Toggle Button
        IconButton(
            onClick = onToggleKeyboard,
            modifier = Modifier.testTag("taskbar_keyboard_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isKeyboardOpen) TerminalEmerald.copy(alpha = 0.22f)
                        else SlateSurface.copy(alpha = 0.72f),
                    )
                    .border(
                        width = 1.dp,
                        color = if (isKeyboardOpen) TerminalEmerald.copy(alpha = 0.7f)
                        else SlateBorder.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = if (isKeyboardOpen) "Hide floating developer keyboard" else "Show floating developer keyboard",
                    tint = if (isKeyboardOpen) TerminalEmerald else TextSecondary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        // Right: Dedicated One-Tap Screen Orientation Toggle (Landscape <-> Portrait)
        val rotateCd = stringResource(
            if (isPortraitMode) R.string.cd_toggle_orientation_landscape
            else R.string.cd_toggle_orientation_portrait,
        )
        IconButton(
            onClick = onToggleOrientation,
            modifier = Modifier.testTag("taskbar_rotate_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isPortraitMode) UbuntuAmber.copy(alpha = 0.18f)
                        else ElectricSky.copy(alpha = 0.15f),
                    )
                    .border(
                        width = 1.dp,
                        color = if (isPortraitMode) UbuntuAmber.copy(alpha = 0.6f)
                        else ElectricSky.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPortraitMode) Icons.Rounded.StayCurrentLandscape else Icons.Rounded.StayCurrentPortrait,
                    contentDescription = rotateCd,
                    tint = if (isPortraitMode) UbuntuAmber else ElectricSky,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        // Right: Real-time System Tray (RAM, Network, Battery, Clock)
        SystemTrayButton(
            status = systemStatus,
            isOpen = isSystemTrayOpen,
            compact = isCompactWidth,
            onClick = onToggleSystemTray,
        )
    }
}

@Composable
private fun StartMenuButton(
    isOpen: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val cd = stringResource(R.string.cd_applications_menu)

    Row(
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isOpen -> ElectricSky.copy(alpha = 0.22f)
                    hovered -> SlateSurfaceElevated
                    else -> Color.Transparent
                },
            )
            .border(
                width = 1.dp,
                color = if (isOpen) ElectricSky.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd }
            .testTag("taskbar_start_button")
            .padding(horizontal = if (compact) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = null,
            tint = if (isOpen) ElectricSky else TextPrimary,
            modifier = Modifier.size(20.dp),
        )
        if (!compact) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.taskbar_applications),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isOpen) ElectricSky else TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WorkspacePill(
    workspace: WorkspaceInfo,
    isActive: Boolean,
    hasOpenWindows: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = if (compact) 36.dp else 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .testTag("workspace_pill_${workspace.id}"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(
                    when {
                        isActive -> ElectricSky.copy(alpha = 0.20f)
                        hovered -> SlateSurfaceElevated
                        else -> SlateSurface.copy(alpha = 0.65f)
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) ElectricSky.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(7.dp),
                )
                .padding(horizontal = if (compact) 7.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = workspace.id.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (isActive) ElectricSky else TextSecondary,
            )
            if (!compact) {
                Text(
                    text = workspace.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) TextPrimary else TextMuted,
                    maxLines = 1,
                )
            }
            if (hasOpenWindows) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isActive) TerminalEmerald else TextMuted),
                )
            }
        }
    }
}

@Composable
private fun TaskbarWindowTab(
    window: DesktopWindow,
    isFocused: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .hoverable(interaction)
            .testTag("taskbar_tab_${window.appId.name.lowercase()}"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .height(34.dp)
                .then(
                    if (compact) Modifier.width(38.dp)
                    else Modifier.widthIn(min = 90.dp, max = 142.dp),
                )
                .clip(RoundedCornerShape(8.dp))
                .background(
                    when {
                        isFocused -> SlateSurfaceElevated
                        hovered -> SlateSurface.copy(alpha = 0.9f)
                        else -> SlateSurface.copy(alpha = 0.48f)
                    },
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isFocused -> ElectricSky.copy(alpha = 0.6f)
                        window.isMinimized -> Color.Transparent
                        else -> SlateBorder.copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = if (compact) 4.dp else 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                BuiltInAppIconBadge(appId = window.appId, size = 18.dp)
                if (!compact) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = window.appId.shortTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            isFocused -> TextPrimary
                            window.isMinimized -> TextMuted
                            else -> TextSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .height(2.dp)
                    .width(if (isFocused) 18.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isFocused -> ElectricSky
                            window.isMinimized -> TextMuted.copy(alpha = 0.5f)
                            else -> TerminalEmerald.copy(alpha = 0.7f)
                        },
                    ),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarPinnedAndroidApp(
    app: InstalledAppInfo,
    onLaunch: () -> Unit,
    onUnpin: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menuOpen by remember(app.packageName) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .hoverable(interaction)
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = { menuOpen = true },
            )
            .semantics { contentDescription = "Launch pinned app ${app.label}" }
            .testTag("taskbar_pinned_${app.packageName}"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (hovered) SlateSurfaceElevated else SlateSurface.copy(alpha = 0.55f))
                .border(1.dp, SlateBorder.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AndroidAppIconView(
                drawable = app.icon,
                contentDescription = app.label,
                size = 24.dp,
            )
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = SlatePanel,
        ) {
            DropdownMenuItem(
                text = { Text("Launch ${app.label}", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.Launch, contentDescription = null, tint = TerminalEmerald) },
                onClick = {
                    menuOpen = false
                    onLaunch()
                },
            )
            DropdownMenuItem(
                text = { Text("Unpin from Taskbar", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = UbuntuAmber) },
                onClick = {
                    menuOpen = false
                    onUnpin()
                },
            )
        }
    }
}

@Composable
private fun SystemTrayButton(
    status: SystemStatus,
    isOpen: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val cd = stringResource(R.string.cd_system_tray)

    val batteryIcon = when {
        status.isCharging -> Icons.Rounded.BatteryChargingFull
        status.batteryPercent >= 90 -> Icons.Rounded.BatteryFull
        else -> Icons.Rounded.BatteryStd
    }
    val batteryTint = when {
        status.isCharging -> TerminalEmerald
        status.batteryPercent <= 20 -> DangerRose
        else -> TextPrimary
    }
    val ramTint = when {
        status.ramUsagePercent >= 85 -> DangerRose
        status.ramUsagePercent >= 65 -> UbuntuAmber
        else -> TerminalEmerald
    }
    val netIcon = when {
        status.isWifiConnected -> Icons.Rounded.Wifi
        status.isNetworkConnected -> Icons.Rounded.SignalCellularAlt
        else -> Icons.Rounded.WifiOff
    }

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isOpen -> SlateSurfaceElevated
                    hovered -> SlateSurface
                    else -> Color.Transparent
                },
            )
            .border(
                width = 1.dp,
                color = if (isOpen) ElectricSky.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd }
            .testTag("taskbar_system_tray")
            .padding(horizontal = if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
    ) {
        if (!compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = ramTint,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "${status.ramUsagePercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextSecondary,
                )
            }

            Icon(
                imageVector = netIcon,
                contentDescription = status.networkLabel,
                tint = if (status.isNetworkConnected) ElectricSky else TextMuted,
                modifier = Modifier.size(16.dp),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = batteryIcon,
                contentDescription = "Battery ${status.batteryPercent}%",
                tint = batteryTint,
                modifier = Modifier.size(16.dp),
            )
            if (!compact) {
                Text(
                    text = "${status.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextPrimary,
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = status.timeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = TextPrimary,
            )
            if (!compact) {
                Text(
                    text = status.dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}
