package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppCategory
import com.example.model.AppId
import com.example.model.InstalledAppInfo
import com.example.system.AppLaunchMode
import com.example.system.DesktopWebAppCatalog
import com.example.system.DesktopWebAppSpec
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber

@Composable
fun StartMenuOverlay(
    searchQuery: String,
    selectedCategory: AppCategory,
    installedApps: List<InstalledAppInfo>,
    pinnedPackages: Set<String>,
    pinnedTaskbarPackages: Set<String> = emptySet(),
    desktopModePackages: Set<String> = emptySet(),
    isLoadingApps: Boolean,
    maxHeightDp: Float,
    isCompactWidth: Boolean = false,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (AppCategory) -> Unit,
    onOpenBuiltInApp: (AppId) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onLaunchAndroidAppWithMode: (String, AppLaunchMode, String?) -> Unit = { pkg, _, _ -> onLaunchAndroidApp(pkg) },
    onOpenDesktopWebApp: (DesktopWebAppSpec) -> Unit = {},
    onToggleDesktopMode: (String) -> Unit = {},
    onTogglePinApp: (InstalledAppInfo) -> Unit,
    onTogglePinTaskbar: (InstalledAppInfo) -> Unit = {},
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = searchQuery.trim().lowercase()
    val filteredBuiltIn = remember(q, selectedCategory) {
        if (selectedCategory == AppCategory.ANDROID_APPS || selectedCategory == AppCategory.DESKTOP_ALLOWED) {
            emptyList()
        } else {
            AppId.entries.filter { app ->
                val catMatch = selectedCategory == AppCategory.ALL || app.category == selectedCategory
                val queryMatch = q.isEmpty() ||
                    app.displayTitle.lowercase().contains(q) ||
                    app.description.lowercase().contains(q)
                catMatch && queryMatch
            }
        }
    }

    val filteredAndroid = remember(q, selectedCategory, installedApps, desktopModePackages) {
        if (selectedCategory == AppCategory.DEV_TOOLS || selectedCategory == AppCategory.SYSTEM) {
            emptyList()
        } else {
            installedApps.filter { app ->
                val allowedMatch = selectedCategory != AppCategory.DESKTOP_ALLOWED ||
                    desktopModePackages.contains(app.packageName)
                val queryMatch = q.isEmpty() ||
                    app.label.lowercase().contains(q) ||
                    app.packageName.lowercase().contains(q)
                allowedMatch && queryMatch
            }
        }
    }

    Surface(
        modifier = modifier
            .widthIn(min = 280.dp, max = if (isCompactWidth) 460.dp else 520.dp)
            .fillMaxWidth(if (isCompactWidth) 0.96f else 0.62f)
            .heightIn(max = (maxHeightDp - 12f).coerceAtLeast(220f).dp)
            .testTag("start_menu_overlay"),
        shape = RoundedCornerShape(16.dp),
        color = SlatePanel.copy(alpha = 0.97f),
        tonalElevation = 12.dp,
        shadowElevation = 20.dp,
        border = BorderStroke(1.dp, SlateBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Search Bar Header
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_apps_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ElectricSky,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricSky,
                        unfocusedBorderColor = SlateBorder,
                        focusedContainerColor = SlateCanvas,
                        unfocusedContainerColor = SlateCanvas,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ElectricSky,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_menu_search"),
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Category filter chips (48dp touch target)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppCategory.entries.forEach { cat ->
                        val selected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { onCategorySelect(cat) }
                                .testTag("start_cat_${cat.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) ElectricSky.copy(alpha = 0.2f) else SlateSurface)
                                    .border(
                                        1.dp,
                                        if (selected) ElectricSky.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.6f),
                                        RoundedCornerShape(8.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ElectricSky else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Quick Desktop Web-App shortcuts (borderless Desktop-UA windows inside browser)
                if (q.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "WEB APPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                        DesktopWebAppCatalog.featuredApps.forEach { spec ->
                            Row(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(TerminalEmerald.copy(alpha = 0.14f))
                                    .border(
                                        0.75.dp,
                                        TerminalEmerald.copy(alpha = 0.45f),
                                        RoundedCornerShape(7.dp),
                                    )
                                    .clickable { onOpenDesktopWebApp(spec) }
                                    .testTag("start_webapp_${spec.id}")
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    tint = TerminalEmerald,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

            // Scrollable Results List
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (filteredBuiltIn.isNotEmpty()) {
                    item(key = "header_builtin") {
                        Text(
                            text = "DEV ENVIRONMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                    items(filteredBuiltIn, key = { "builtin_${it.name}" }) { app ->
                        BuiltInAppRow(
                            appId = app,
                            onClick = { onOpenBuiltInApp(app) },
                        )
                    }
                }

                if (selectedCategory == AppCategory.ALL ||
                    selectedCategory == AppCategory.ANDROID_APPS ||
                    selectedCategory == AppCategory.DESKTOP_ALLOWED
                ) {
                    item(key = "header_android") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (selectedCategory == AppCategory.DESKTOP_ALLOWED) {
                                    "DESKTOP ALLOWED APPS (${filteredAndroid.size})"
                                } else {
                                    "INSTALLED ANDROID APPS (${filteredAndroid.size})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                            if (isLoadingApps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = ElectricSky,
                                )
                            } else {
                                Text(
                                    text = "DESKTOP MODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TerminalEmerald.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    if (!isLoadingApps && filteredAndroid.isEmpty()) {
                        item(key = "empty_android") {
                            Text(
                                text = when {
                                    q.isNotEmpty() -> "No matching Android apps found."
                                    selectedCategory == AppCategory.DESKTOP_ALLOWED ->
                                        "No apps enabled yet. Toggle Desktop Mode ON for any app to open it in a landscape freeform window."
                                    else -> "No external launchable apps reported by PackageManager."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            )
                        }
                    } else {
                        items(filteredAndroid, key = { "pkg_${it.packageName}" }) { app ->
                            val webMatch = remember(app.packageName, app.label) {
                                DesktopWebAppCatalog.match(app.packageName, app.label)
                            }
                            val isDesktopAllowed = desktopModePackages.contains(app.packageName)
                            AndroidAppRow(
                                app = app,
                                webAppMatch = webMatch,
                                isDesktopModeAllowed = isDesktopAllowed,
                                isPinnedDesktop = pinnedPackages.contains(app.packageName),
                                isPinnedTaskbar = pinnedTaskbarPackages.contains(app.packageName),
                                onLaunch = { onLaunchAndroidApp(app.packageName) },
                                onLaunchWithMode = { mode ->
                                    onLaunchAndroidAppWithMode(app.packageName, mode, app.label)
                                },
                                onOpenWebApp = { spec -> onOpenDesktopWebApp(spec) },
                                onToggleDesktopMode = { onToggleDesktopMode(app.packageName) },
                                onTogglePinDesktop = { onTogglePinApp(app) },
                                onTogglePinTaskbar = { onTogglePinTaskbar(app) },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SlateBorder.copy(alpha = 0.65f))

            // Footer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateCanvas.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(TerminalEmerald.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = TerminalEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "dev@android-linux",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefreshApps) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh installed apps",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onOpenDefaultLauncher) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.menu_default_launcher),
                        tint = ElectricSky,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BuiltInAppRow(
    appId: AppId,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (hovered) SlateSurfaceElevated else Color.Transparent)
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .testTag("start_item_${appId.name.lowercase()}")
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BuiltInAppIconBadge(appId = appId, size = 34.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appId.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = appId.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AndroidAppRow(
    app: InstalledAppInfo,
    webAppMatch: DesktopWebAppSpec?,
    isDesktopModeAllowed: Boolean,
    isPinnedDesktop: Boolean,
    isPinnedTaskbar: Boolean,
    onLaunch: () -> Unit,
    onLaunchWithMode: (AppLaunchMode) -> Unit,
    onOpenWebApp: (DesktopWebAppSpec) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onTogglePinDesktop: () -> Unit,
    onTogglePinTaskbar: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menuOpen by remember(app.packageName) { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (hovered) SlateSurfaceElevated else Color.Transparent)
                .hoverable(interaction)
                .combinedClickable(
                    onClick = onLaunch,
                    onLongClick = { menuOpen = true },
                )
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AndroidAppIconView(
                drawable = app.icon,
                contentDescription = app.label,
                size = 34.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (webAppMatch != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(TerminalEmerald.copy(alpha = 0.2f))
                                .border(0.75.dp, TerminalEmerald.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                .clickable { onOpenWebApp(webAppMatch) }
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "WEB",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = TerminalEmerald,
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(if (isDesktopModeAllowed) "Desktop Mode ON" else "Standard Full-Screen")
                        if (isPinnedTaskbar) append(" · Taskbar")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDesktopModeAllowed) TerminalEmerald else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = isDesktopModeAllowed,
                onCheckedChange = { onToggleDesktopMode() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SlateCanvas,
                    checkedTrackColor = TerminalEmerald,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SlateSurface,
                    uncheckedBorderColor = SlateBorder,
                ),
                modifier = Modifier
                    .scale(0.76f)
                    .testTag("desktop_mode_switch_${app.packageName}"),
            )
            IconButton(
                onClick = onTogglePinDesktop,
                modifier = Modifier.testTag("pin_${app.packageName}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.cd_pin_to_desktop),
                    tint = if (isPinnedDesktop) ElectricSky else TextMuted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = SlatePanel,
        ) {
            if (webAppMatch != null) {
                DropdownMenuItem(
                    text = { Text("Desktop Web-App (${webAppMatch.label})", color = TerminalEmerald) },
                    leadingIcon = { Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = TerminalEmerald) },
                    onClick = {
                        menuOpen = false
                        onOpenWebApp(webAppMatch)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("Open in Freeform Window", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null, tint = ElectricSky) },
                onClick = {
                    menuOpen = false
                    onLaunchWithMode(AppLaunchMode.FREEFORM)
                },
            )
            DropdownMenuItem(
                text = { Text("Open with Landscape Lock", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.ScreenLockLandscape, contentDescription = null, tint = UbuntuAmber) },
                onClick = {
                    menuOpen = false
                    onLaunchWithMode(AppLaunchMode.LANDSCAPE_LOCK)
                },
            )
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
            DropdownMenuItem(
                text = { Text(if (isPinnedDesktop) "Unpin from Desktop" else "Pin to Desktop", color = TextPrimary) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = if (isPinnedDesktop) UbuntuAmber else ElectricSky,
                    )
                },
                onClick = {
                    menuOpen = false
                    onTogglePinDesktop()
                },
            )
            DropdownMenuItem(
                text = { Text(if (isPinnedTaskbar) "Unpin from Taskbar" else "Pin to Taskbar", color = TextPrimary) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Dock,
                        contentDescription = null,
                        tint = if (isPinnedTaskbar) UbuntuAmber else ElectricSky,
                    )
                },
                onClick = {
                    menuOpen = false
                    onTogglePinTaskbar()
                },
            )
        }
    }
}
