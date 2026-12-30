package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
    val accent = MaterialTheme.colorScheme.primary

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

        // Workspaces: 1 Code, 2 Browser, 3 Terminal
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            workspaces.forEach { ws ->
                val isCurrent = ws.id == activeWorkspaceId
                SlimWorkspacePill(
                    workspace = ws,
                    isActive = isCurrent,
                    compact = isCompactWidth,
                    accent = accent,
                    onClick = { onSelectWorkspace(ws.id) },
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Right: Clear Keyboard Toggle ("Custom Keyboard" on wide, icon on compact)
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
