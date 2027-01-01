package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AccentTheme
import com.example.model.DesktopWallpaper
import com.example.model.LaunchOrientationMode
import com.example.model.SystemStatus
import com.example.system.AppLaunchMode
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber

private enum class SettingsSection(val label: String, val icon: ImageVector) {
    LAUNCHER("Default Home", Icons.Rounded.Home),
    APPEARANCE("Appearance", Icons.Rounded.Palette),
    DISPLAY("Display", Icons.Rounded.DisplaySettings),
    STORAGE("Storage", Icons.Rounded.Storage),
    ABOUT("About System", Icons.Rounded.Info),
}

@Composable
fun SystemSettingsWindow(
    currentWallpaper: DesktopWallpaper,
    accentTheme: AccentTheme,
    uiScalePercent: Int,
    launchOrientation: LaunchOrientationMode,
    appLaunchMode: AppLaunchMode = AppLaunchMode.SMART_HYBRID,
    landscapeLockOnLaunch: Boolean = true,
    isImmersiveMode: Boolean,
    isDefaultHome: Boolean,
    defaultHomePackage: String,
    workspacePath: String,
    systemStatus: SystemStatus,
    onSelectWallpaper: (DesktopWallpaper) -> Unit,
    onSelectAccent: (AccentTheme) -> Unit,
    onChangeUiScale: (Int) -> Unit,
    onSelectLaunchOrientation: (LaunchOrientationMode) -> Unit,
    onSelectAppLaunchMode: (AppLaunchMode) -> Unit = {},
    onToggleLandscapeLockOnLaunch: (Boolean) -> Unit = {},
    onToggleLandscapeLockOverlay: (Boolean) -> Unit = {},
    onOpenDeveloperSettings: () -> Unit = {},
    onOpenOverlaySettings: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onToggleImmersiveMode: (Boolean) -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSection by remember { mutableStateOf(SettingsSection.LAUNCHER) }
    val primary = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SlateCanvas),
    ) {
        val isCompact = maxWidth < 460.dp

        if (isCompact) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateObsidian)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SettingsSection.entries.forEach { sec ->
                        val selected = sec == activeSection
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) primary.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { activeSection = sec }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(sec.icon, contentDescription = null, tint = if (selected) primary else TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(sec.label, style = MaterialTheme.typography.labelMedium, color = if (selected) TextPrimary else TextSecondary)
                        }
                    }
                }
                HorizontalDivider(color = SlateBorder)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SettingsContentPane(
                        section = activeSection,
                        currentWallpaper = currentWallpaper,
                        accentTheme = accentTheme,
                        uiScalePercent = uiScalePercent,
                        launchOrientation = launchOrientation,
                        appLaunchMode = appLaunchMode,
                        landscapeLockOnLaunch = landscapeLockOnLaunch,
                        isImmersiveMode = isImmersiveMode,
                        isDefaultHome = isDefaultHome,
                        defaultHomePackage = defaultHomePackage,
                        workspacePath = workspacePath,
                        systemStatus = systemStatus,
                        onSelectWallpaper = onSelectWallpaper,
                        onSelectAccent = onSelectAccent,
                        onChangeUiScale = onChangeUiScale,
                        onSelectLaunchOrientation = onSelectLaunchOrientation,
                        onSelectAppLaunchMode = onSelectAppLaunchMode,
                        onToggleLandscapeLockOnLaunch = onToggleLandscapeLockOnLaunch,
                        onToggleLandscapeLockOverlay = onToggleLandscapeLockOverlay,
                        onOpenDeveloperSettings = onOpenDeveloperSettings,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onToggleImmersiveMode = onToggleImmersiveMode,
                        onOpenDefaultLauncher = onOpenDefaultLauncher,
                        onOpenStorageSettings = onOpenStorageSettings,
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                // Linux Control Center Left Sidebar
                Column(
                    modifier = Modifier
                        .width(164.dp)
                        .fillMaxHeight()
                        .background(SlateObsidian)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "CONTROL CENTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    SettingsSection.entries.forEach { sec ->
                        val selected = sec == activeSection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) primary.copy(alpha = 0.18f) else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) primary.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp),
                                )
                                .clickable { activeSection = sec }
                                .testTag("settings_nav_${sec.name.lowercase()}")
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = sec.icon,
                                contentDescription = null,
                                tint = if (selected) primary else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = sec.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (selected) TextPrimary else TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                VerticalDivider(color = SlateBorder.copy(alpha = 0.6f))
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    SettingsContentPane(
                        section = activeSection,
                        currentWallpaper = currentWallpaper,
                        accentTheme = accentTheme,
                        uiScalePercent = uiScalePercent,
                        launchOrientation = launchOrientation,
                        appLaunchMode = appLaunchMode,
                        landscapeLockOnLaunch = landscapeLockOnLaunch,
                        isImmersiveMode = isImmersiveMode,
                        isDefaultHome = isDefaultHome,
                        defaultHomePackage = defaultHomePackage,
                        workspacePath = workspacePath,
                        systemStatus = systemStatus,
                        onSelectWallpaper = onSelectWallpaper,
                        onSelectAccent = onSelectAccent,
                        onChangeUiScale = onChangeUiScale,
                        onSelectLaunchOrientation = onSelectLaunchOrientation,
                        onSelectAppLaunchMode = onSelectAppLaunchMode,
                        onToggleLandscapeLockOnLaunch = onToggleLandscapeLockOnLaunch,
                        onToggleLandscapeLockOverlay = onToggleLandscapeLockOverlay,
                        onOpenDeveloperSettings = onOpenDeveloperSettings,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onToggleImmersiveMode = onToggleImmersiveMode,
                        onOpenDefaultLauncher = onOpenDefaultLauncher,
                        onOpenStorageSettings = onOpenStorageSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsContentPane(
    section: SettingsSection,
    currentWallpaper: DesktopWallpaper,
    accentTheme: AccentTheme,
    uiScalePercent: Int,
    launchOrientation: LaunchOrientationMode,
    appLaunchMode: AppLaunchMode,
    landscapeLockOnLaunch: Boolean,
    isImmersiveMode: Boolean,
    isDefaultHome: Boolean,
    defaultHomePackage: String,
    workspacePath: String,
    systemStatus: SystemStatus,
    onSelectWallpaper: (DesktopWallpaper) -> Unit,
    onSelectAccent: (AccentTheme) -> Unit,
    onChangeUiScale: (Int) -> Unit,
    onSelectLaunchOrientation: (LaunchOrientationMode) -> Unit,
    onSelectAppLaunchMode: (AppLaunchMode) -> Unit,
    onToggleLandscapeLockOnLaunch: (Boolean) -> Unit,
    onToggleLandscapeLockOverlay: (Boolean) -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleImmersiveMode: (Boolean) -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenStorageSettings: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (section) {
            SettingsSection.LAUNCHER -> {
                Text("Launcher & Default Home", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlatePanel,
                    border = BorderStroke(1.dp, if (isDefaultHome) TerminalEmerald.copy(alpha = 0.55f) else UbuntuAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isDefaultHome) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (isDefaultHome) TerminalEmerald else UbuntuAmber,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDefaultHome) "DevDesk is your Default Launcher" else "DevDesk is not set as Default Home",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Current Home: $defaultHomePackage",
                                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextSecondary),
                            )
                        }
                    }
                }
                Button(
                    onClick = onOpenDefaultLauncher,
                    colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = SlateObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_set_default_launcher"),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set as Default Desktop Launcher")
                }
            }

            SettingsSection.APPEARANCE -> {
                Text("Appearance & Wallpaper", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Wallpaper", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DesktopWallpaper.entries.forEach { wp ->
                        val selected = wp == currentWallpaper
                        Column(
                            modifier = Modifier
                                .width(124.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SlateSurface)
                                .border(if (selected) 2.dp else 1.dp, if (selected) primary else SlateBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectWallpaper(wp) }
                                .padding(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(SlateObsidian),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (wp) {
                                    DesktopWallpaper.CYBER_GRID -> {
                                        val prev = if (LocalInspectionMode.current) painterResource(R.drawable.img_wallpaper_slate) else null
                                        AsyncImage(R.drawable.img_wallpaper_slate, wp.label, placeholder = prev, error = prev, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    DesktopWallpaper.UBUNTU_DARK -> {
                                        val prev = if (LocalInspectionMode.current) painterResource(R.drawable.img_wallpaper_ubuntu_night) else null
                                        AsyncImage(R.drawable.img_wallpaper_ubuntu_night, wp.label, placeholder = prev, error = prev, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    DesktopWallpaper.KALI_MATRIX -> Text("0101", style = TextStyle(fontFamily = FontFamily.Monospace, color = TerminalEmerald, fontWeight = FontWeight.Bold))
                                    DesktopWallpaper.ARCH_MINIMAL -> Text("ARCH", style = TextStyle(fontFamily = FontFamily.Monospace, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(wp.label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                        }
                    }
                }

                Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccentTheme.entries.forEach { acc ->
                        val color = Color(acc.colorHex)
                        val selected = acc == accentTheme
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SlateSurface)
                                .border(if (selected) 2.dp else 1.dp, if (selected) color else SlateBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectAccent(acc) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(color))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(acc.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }

                Text("Desktop UI / Font Scale ($uiScalePercent%)", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Slider(
                    value = uiScalePercent.toFloat(),
                    onValueChange = { onChangeUiScale(it.toInt()) },
                    valueRange = 85f..125f,
                    steps = 7,
                    colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary),
                )
            }

            SettingsSection.DISPLAY -> {
                Text("Display & Orientation", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Default Launch Orientation", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LaunchOrientationMode.entries.forEach { mode ->
                        val selected = mode == launchOrientation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) primary.copy(alpha = 0.16f) else SlateSurface)
                                .border(1.dp, if (selected) primary else SlateBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectLaunchOrientation(mode) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Immersive Fullscreen", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Hide Android status and navigation bars", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = isImmersiveMode,
                            onCheckedChange = onToggleImmersiveMode,
                            colors = SwitchDefaults.colors(checkedThumbColor = SlateObsidian, checkedTrackColor = primary),
                        )
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                Text("Hybrid App Launch (3-Tier Desktop Mode)", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLaunchMode.entries.forEach { mode ->
                        val selected = mode == appLaunchMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) primary.copy(alpha = 0.16f) else SlateSurface)
                                .border(1.dp, if (selected) primary else SlateBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectAppLaunchMode(mode) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // 0. Desktop Rotation Accessibility Service (Vivo Funtouch OS / OEM Bypass)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlatePanel,
                    border = BorderStroke(
                        1.dp,
                        if (systemStatus.hasAccessibilityRotationService) TerminalEmerald.copy(alpha = 0.65f) else UbuntuAmber.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenLockLandscape,
                                contentDescription = null,
                                tint = if (systemStatus.hasAccessibilityRotationService) TerminalEmerald else UbuntuAmber,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (systemStatus.hasAccessibilityRotationService) {
                                    "Desktop Rotation Service Active"
                                } else {
                                    "Enable Desktop Rotation Service"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = if (systemStatus.hasAccessibilityRotationService) {
                                "Accessibility orientation lock is active. Apps with Desktop Mode ON launch side-by-side in Split-Screen and stay locked in Landscape on Vivo / OEM phones."
                            } else {
                                "Bypasses Vivo Funtouch OS overlay limits so external apps with Desktop Mode ON stay locked in Landscape with zero screen-content reading."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onOpenAccessibilitySettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (systemStatus.hasAccessibilityRotationService) TerminalEmerald else UbuntuAmber,
                                contentColor = SlateObsidian,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_enable_accessibility_rotation"),
                        ) {
                            Text(
                                if (systemStatus.hasAccessibilityRotationService) {
                                    "Manage Desktop Rotation Service"
                                } else {
                                    "Enable Desktop Rotation Service"
                                },
                            )
                        }
                    }
                }

                // 1. Freeform Desktop Windows Setup Card (Optional fallback for non-Vivo ROMs)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlatePanel,
                    border = BorderStroke(
                        1.dp,
                        if (systemStatus.isFreeformEnabled) TerminalEmerald.copy(alpha = 0.55f) else UbuntuAmber.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = null,
                                tint = if (systemStatus.isFreeformEnabled) TerminalEmerald else UbuntuAmber,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (systemStatus.isFreeformEnabled) "Freeform Desktop Windows Enabled" else "Enable Freeform Desktop Windows",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = if (systemStatus.isFreeformEnabled) {
                                "Android apps launch in floating resizable bounds over your workspace."
                            } else {
                                "In Developer Options, enable \"Enable freeform windows\" and \"Force activities to be resizable\", then restart your phone."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onOpenDeveloperSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (systemStatus.isFreeformEnabled) TerminalEmerald else UbuntuAmber,
                                contentColor = SlateObsidian,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("settings_open_dev_options"),
                        ) {
                            Text(if (systemStatus.isFreeformEnabled) "Open Developer Options" else "Enable Freeform in Developer Options")
                        }
                    }
                }

                // 2. Global Landscape Force-Lock (SYSTEM_ALERT_WINDOW) Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlatePanel,
                    border = BorderStroke(
                        1.dp,
                        if (systemStatus.hasOverlayPermission) TerminalEmerald.copy(alpha = 0.55f) else primary.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenLockLandscape,
                                contentDescription = null,
                                tint = if (systemStatus.hasOverlayPermission) TerminalEmerald else primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Global Landscape Force-Lock",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = if (systemStatus.hasOverlayPermission) {
                                "Overlay permission granted. External apps stay locked horizontal with a floating \"Return to Linux Desktop\" pill."
                            } else {
                                "Allow \"Display over other apps\" so external apps like YouTube stay locked in Landscape mode with a floating Return button."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Auto-lock when opening external apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = landscapeLockOnLaunch,
                                onCheckedChange = onToggleLandscapeLockOnLaunch,
                                colors = SwitchDefaults.colors(checkedThumbColor = SlateObsidian, checkedTrackColor = primary),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onOpenOverlaySettings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (systemStatus.hasOverlayPermission) SlateSurface else primary,
                                    contentColor = if (systemStatus.hasOverlayPermission) TextPrimary else SlateObsidian,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("settings_overlay_permission"),
                            ) {
                                Text(if (systemStatus.hasOverlayPermission) "Overlay Settings" else "Grant Overlay")
                            }
                            if (systemStatus.hasOverlayPermission) {
                                Button(
                                    onClick = { onToggleLandscapeLockOverlay(!systemStatus.isLandscapeLockActive) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (systemStatus.isLandscapeLockActive) UbuntuAmber else TerminalEmerald,
                                        contentColor = SlateObsidian,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("settings_toggle_landscape_lock"),
                                ) {
                                    Text(if (systemStatus.isLandscapeLockActive) "Stop Lock" else "Test Lock Pill")
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.STORAGE -> {
                Text("Storage & Permissions", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlatePanel,
                    border = BorderStroke(1.dp, if (systemStatus.hasAllFilesAccess) TerminalEmerald.copy(alpha = 0.55f) else UbuntuAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (systemStatus.hasAllFilesAccess) "All Files Access Granted" else "All Files Access Not Granted",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (systemStatus.hasAllFilesAccess) TerminalEmerald else UbuntuAmber,
                        )
                        Text(
                            text = "Granting All Files Access lets File Manager, Terminal, and Code Editor browse /sdcard/Download and external project folders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "Sandbox workspace: $workspacePath",
                            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, color = TextMuted),
                        )
                    }
                }
                Button(
                    onClick = onOpenStorageSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = if (systemStatus.hasAllFilesAccess) TerminalEmerald else UbuntuAmber, contentColor = SlateObsidian),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_storage_access"),
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (systemStatus.hasAllFilesAccess) "Manage All Files Access" else "Grant All Files Access")
                }
            }

            SettingsSection.ABOUT -> {
                Text("About System", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Surface(shape = RoundedCornerShape(12.dp), color = SlatePanel, border = BorderStroke(1.dp, SlateBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SpecRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
                        SpecRow("Android", "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                        SpecRow("ABI", Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown")
                        SpecRow("CPU Cores", "${systemStatus.cpuCores} cores")
                        SpecRow("Memory", "${systemStatus.usedRamMb} / ${systemStatus.totalRamMb} MB (${systemStatus.ramUsagePercent}%)")
                        SpecRow("Default Home", defaultHomePackage)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Keyboard Shortcuts", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Surface(shape = RoundedCornerShape(12.dp), color = SlatePanel, border = BorderStroke(1.dp, SlateBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        ShortcutRow("Win / Meta", "Toggle Applications Start Menu")
                        ShortcutRow("Alt + Tab", "Cycle open windows")
                        ShortcutRow("Ctrl + Alt + T", "Open Linux Terminal")
                        ShortcutRow("Ctrl + Alt + B", "Open Multi-Tab Browser")
                        ShortcutRow("Ctrl + Alt + E", "Open Code Editor")
                        ShortcutRow("Alt + 1 / 2 / 3", "Switch Workspaces")
                        ShortcutRow("Alt + R", "Toggle Landscape / Portrait")
                        ShortcutRow("Alt + W", "Close focused window")
                        ShortcutRow("Ctrl + S / N", "Save / New file in Code Editor")
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(104.dp))
        Text(value, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextPrimary))
    }
}

@Composable
private fun ShortcutRow(keys: String, desc: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(116.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(SlateSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            Text(keys, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
