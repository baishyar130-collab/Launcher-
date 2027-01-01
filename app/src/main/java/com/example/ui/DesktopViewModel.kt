package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.AccentTheme
import com.example.model.AppCategory
import com.example.model.AppId
import com.example.model.ContextMenuState
import com.example.model.CreateItemKind
import com.example.model.DesktopShortcut
import com.example.model.DesktopWallpaper
import com.example.model.DesktopWindow
import com.example.model.InstalledAppInfo
import com.example.model.LaunchOrientationMode
import com.example.model.ShortcutType
import com.example.model.SystemStatus
import com.example.model.TerminalEntry
import com.example.model.WindowSnapMode
import com.example.model.WorkspaceFileEntry
import com.example.model.WorkspaceInfo
import com.example.system.AppLaunchMode
import com.example.system.DesktopAccessibilityService
import com.example.system.DesktopWebAppCatalog
import com.example.system.DesktopWebAppSpec
import com.example.system.LandscapeLockOverlayService
import com.example.system.SystemMonitorRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

data class DesktopUiState(
    val workspaces: List<WorkspaceInfo> = defaultWorkspaces(),
    val activeWorkspaceId: Int = 1,
    val windows: List<DesktopWindow> = initialWindows(),
    val shortcuts: List<DesktopShortcut> = defaultShortcuts(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val systemStatus: SystemStatus = SystemStatus(),
    val wallpaper: DesktopWallpaper = DesktopWallpaper.CYBER_GRID,
    val accentTheme: AccentTheme = AccentTheme.ARCH_BLUE,
    val uiScalePercent: Int = 100,
    val launchOrientation: LaunchOrientationMode = LaunchOrientationMode.AUTO_LANDSCAPE,
    val appLaunchMode: AppLaunchMode = AppLaunchMode.SMART_HYBRID,
    val landscapeLockOnLaunch: Boolean = true,
    val isImmersiveMode: Boolean = true,
    val isDefaultHome: Boolean = false,
    val defaultHomePackage: String = "System Launcher",
    val pinnedTaskbarPackages: Set<String> = emptySet(),
    val desktopModePackages: Set<String> = emptySet(),
    val recentExternalPackages: List<String> = emptyList(),
    val isStartMenuOpen: Boolean = false,
    val isSystemTrayOpen: Boolean = false,
    val startMenuSearch: String = "",
    val startMenuCategory: AppCategory = AppCategory.ALL,
    val contextMenu: ContextMenuState = ContextMenuState(),
    val createItemKind: CreateItemKind? = null,
    val statusToast: String? = null,
    val desktopWidthDp: Float = 840f,
    val desktopHeightDp: Float = 380f,
    val terminalEntries: List<TerminalEntry> = initialTerminalEntries(),
    val currentFileDirPath: String = "",
    val fileEntries: List<WorkspaceFileEntry> = emptyList(),
    val selectedEditorFile: String = "Main.kt",
    val pendingWebAppLaunch: PendingWebAppLaunch? = null,
)

data class PendingWebAppLaunch(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val url: String,
)

private fun defaultWorkspaces(): List<WorkspaceInfo> = listOf(
    WorkspaceInfo(id = 1, name = "Code", shortHint = "Editor & Files"),
    WorkspaceInfo(id = 2, name = "Browser", shortHint = "Web & Docs"),
    WorkspaceInfo(id = 3, name = "Terminal", shortHint = "Shell & Logs"),
)

private fun defaultShortcuts(): List<DesktopShortcut> = listOf(
    DesktopShortcut(
        id = "sc_browser",
        label = "Multi-Tab Browser",
        type = ShortcutType.BUILT_IN_APP,
        appId = AppId.BROWSER,
        xDp = 18f,
        yDp = 18f,
    ),
    DesktopShortcut(
        id = "sc_editor",
        label = "Code Editor",
        type = ShortcutType.BUILT_IN_APP,
        appId = AppId.CODE_EDITOR,
        xDp = 18f,
        yDp = 114f,
    ),
    DesktopShortcut(
        id = "sc_terminal",
        label = "Linux Terminal",
        type = ShortcutType.BUILT_IN_APP,
        appId = AppId.TERMINAL,
        xDp = 18f,
        yDp = 210f,
    ),
    DesktopShortcut(
        id = "sc_files",
        label = "File Manager",
        type = ShortcutType.BUILT_IN_APP,
        appId = AppId.FILE_MANAGER,
        xDp = 116f,
        yDp = 18f,
    ),
    DesktopShortcut(
        id = "sc_apps",
        label = "Installed Apps",
        type = ShortcutType.BUILT_IN_APP,
        appId = AppId.INSTALLED_APPS,
        xDp = 116f,
        yDp = 114f,
    ),
    DesktopShortcut(
        id = "sc_settings",
        label = "Settings",
        type = ShortcutType.BUILT_IN_APP,
        appId = AppId.SETTINGS,
        xDp = 116f,
        yDp = 210f,
    ),
)

private fun initialWindows(): List<DesktopWindow> = listOf(
    DesktopWindow(
        id = "win_terminal_boot",
        appId = AppId.TERMINAL,
        title = "dev@android-linux: ~",
        workspaceId = 1,
        xDp = 248f,
        yDp = 22f,
        widthDp = 470f,
        heightDp = 278f,
        isMinimized = false,
        snapMode = WindowSnapMode.FLOATING,
        zIndex = 2,
    ),
)

private fun initialTerminalEntries(): List<TerminalEntry> = listOf(
    TerminalEntry(
        command = "uname -a",
        output = listOf(
            "Linux android-devdesk ${Build.VERSION.RELEASE} ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"} GNU/Linux",
            "Host: ${Build.MANUFACTURER} ${Build.MODEL} · SDK ${Build.VERSION.SDK_INT}",
        ),
    ),
    TerminalEntry(
        command = "help",
        output = listOf(
            "Phase 1 shell preview. Try: neofetch, free -m, ls, date, whoami, uname -a, clear",
            "Shortcuts: Alt+Space (Apps) · Alt+1/2/3 (Workspaces) · Alt+T (Terminal) · Alt+W (Close)",
        ),
    ),
)

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SystemMonitorRepository(application.applicationContext)
    private val prefs = application.getSharedPreferences("devdesk_prefs", Context.MODE_PRIVATE)
    private val _uiState = MutableStateFlow(
        DesktopUiState(
            systemStatus = repository.readSystemStatus(),
            wallpaper = loadEnum(prefs.getString("wallpaper", null), DesktopWallpaper.CYBER_GRID),
            accentTheme = loadEnum(prefs.getString("accent_theme", null), AccentTheme.ARCH_BLUE),
            uiScalePercent = prefs.getInt("ui_scale_percent", 100).coerceIn(85, 125),
            launchOrientation = loadEnum(
                prefs.getString("launch_orientation", null),
                LaunchOrientationMode.AUTO_LANDSCAPE,
            ),
            appLaunchMode = loadEnum(
                prefs.getString("app_launch_mode", null),
                AppLaunchMode.SMART_HYBRID,
            ),
            landscapeLockOnLaunch = prefs.getBoolean("landscape_lock_on_launch", true),
            isImmersiveMode = prefs.getBoolean("immersive_mode", true),
            isDefaultHome = repository.isDefaultHomeLauncher(),
            defaultHomePackage = repository.getDefaultHomePackageName(),
            pinnedTaskbarPackages = prefs.getStringSet("pinned_taskbar_apps", emptySet())?.toSet() ?: emptySet(),
            desktopModePackages = prefs.getStringSet("desktop_mode_allowed_apps", emptySet())?.toSet() ?: emptySet(),
            currentFileDirPath = repository.workspaceRootDir.absolutePath,
            fileEntries = repository.listDirectory(repository.workspaceRootDir),
        ),
    )
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

    private var nextZIndex = 10

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val pkg = intent.data?.schemeSpecificPart
            val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            if (action == Intent.ACTION_PACKAGE_REMOVED && !isReplacing && pkg != null) {
                _uiState.update { state ->
                    state.copy(
                        recentExternalPackages = state.recentExternalPackages.filterNot { it == pkg },
                    )
                }
            }
            refreshInstalledApps()
        }
    }

    init {
        DesktopAccessibilityService.setDesktopModePackages(_uiState.value.desktopModePackages)
        startTelemetryPolling()
        registerPackageChangeReceiver()
        refreshInstalledApps()
        refreshLauncherStatus()
    }

    private fun registerPackageChangeReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            ContextCompat.registerReceiver(
                getApplication<Application>(),
                packageChangeReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching {
            getApplication<Application>().unregisterReceiver(packageChangeReceiver)
        }
    }

    private inline fun <reified T : Enum<T>> loadEnum(raw: String?, fallback: T): T =
        raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: fallback

    fun refreshLauncherStatus() {
        val isHome = repository.isDefaultHomeLauncher()
        val homePkg = repository.getDefaultHomePackageName()
        val status = repository.readSystemStatus()
        _uiState.update {
            it.copy(
                isDefaultHome = isHome,
                defaultHomePackage = homePkg,
                systemStatus = status,
            )
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                _uiState.update { state ->
                    state.copy(systemStatus = repository.readSystemStatus())
                }
                delay(2_000L)
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = repository.loadInstalledApps()
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun updateDesktopBounds(widthDp: Float, heightDp: Float) {
        if (widthDp <= 0f || heightDp <= 0f) return
        val current = _uiState.value
        if (kotlin.math.abs(current.desktopWidthDp - widthDp) < 1f &&
            kotlin.math.abs(current.desktopHeightDp - heightDp) < 1f
        ) {
            return
        }
        _uiState.update { state ->
            val minWinW = minOf(300f, (widthDp - 12f).coerceAtLeast(220f))
            val minWinH = minOf(200f, (heightDp - 12f).coerceAtLeast(180f))
            val isPortrait = widthDp < heightDp
            val adjustedWindows = state.windows.map { win ->
                when (win.snapMode) {
                    WindowSnapMode.MAXIMIZED -> win.copy(
                        xDp = 0f,
                        yDp = 0f,
                        widthDp = widthDp,
                        heightDp = heightDp,
                    )
                    WindowSnapMode.SPLIT_LEFT -> if (isPortrait) {
                        win.copy(xDp = 0f, yDp = 0f, widthDp = widthDp, heightDp = heightDp / 2f)
                    } else {
                        win.copy(xDp = 0f, yDp = 0f, widthDp = widthDp / 2f, heightDp = heightDp)
                    }
                    WindowSnapMode.SPLIT_RIGHT -> if (isPortrait) {
                        win.copy(xDp = 0f, yDp = heightDp / 2f, widthDp = widthDp, heightDp = heightDp / 2f)
                    } else {
                        win.copy(xDp = widthDp / 2f, yDp = 0f, widthDp = widthDp / 2f, heightDp = heightDp)
                    }
                    WindowSnapMode.FLOATING -> {
                        val clampedW = if (isPortrait) {
                            win.widthDp.coerceIn(minWinW, (widthDp - 16f).coerceAtLeast(minWinW))
                        } else {
                            win.widthDp.coerceIn(minWinW, widthDp.coerceAtLeast(minWinW))
                        }
                        val clampedH = win.heightDp.coerceIn(minWinH, heightDp.coerceAtLeast(minWinH))
                        val maxX = (widthDp - clampedW).coerceAtLeast(0f)
                        val maxY = (heightDp - clampedH).coerceAtLeast(0f)
                        win.copy(
                            xDp = win.xDp.coerceIn(0f, maxX),
                            yDp = win.yDp.coerceIn(0f, maxY),
                            widthDp = clampedW,
                            heightDp = clampedH,
                        )
                    }
                }
            }
            val maxShortcutX = (widthDp - 90f).coerceAtLeast(8f)
            val maxShortcutY = (heightDp - 96f).coerceAtLeast(8f)
            val adjustedShortcuts = state.shortcuts.map { sc ->
                sc.copy(
                    xDp = sc.xDp.coerceIn(8f, maxShortcutX),
                    yDp = sc.yDp.coerceIn(8f, maxShortcutY),
                )
            }
            state.copy(
                desktopWidthDp = widthDp,
                desktopHeightDp = heightDp,
                windows = adjustedWindows,
                shortcuts = adjustedShortcuts,
            )
        }
    }

    fun selectWorkspace(workspaceId: Int) {
        _uiState.update {
            it.copy(
                activeWorkspaceId = workspaceId,
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
            )
        }
    }

    fun toggleStartMenu() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = !it.isStartMenuOpen,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
                startMenuSearch = if (!it.isStartMenuOpen) "" else it.startMenuSearch,
            )
        }
    }

    fun closeOverlays() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
            )
        }
    }

    fun toggleSystemTray() {
        _uiState.update {
            it.copy(
                isSystemTrayOpen = !it.isSystemTrayOpen,
                isStartMenuOpen = false,
                contextMenu = ContextMenuState(),
                systemStatus = repository.readSystemStatus(),
            )
        }
    }

    fun updateStartMenuSearch(query: String) {
        _uiState.update { it.copy(startMenuSearch = query) }
    }

    fun selectStartMenuCategory(category: AppCategory) {
        _uiState.update { it.copy(startMenuCategory = category) }
    }

    fun openAppWindow(appId: AppId, switchToActiveWorkspace: Boolean = true) {
        val state = _uiState.value
        // For main Browser window, skip dedicated borderless web-app windows
        val existing = state.windows.firstOrNull { it.appId == appId && it.webAppTabId == null }
        if (existing != null) {
            val z = ++nextZIndex
            _uiState.update { s ->
                s.copy(
                    activeWorkspaceId = if (switchToActiveWorkspace) existing.workspaceId else s.activeWorkspaceId,
                    isStartMenuOpen = false,
                    isSystemTrayOpen = false,
                    contextMenu = ContextMenuState(),
                    windows = s.windows.map { win ->
                        if (win.id == existing.id) {
                            win.copy(isMinimized = false, zIndex = z)
                        } else {
                            win
                        }
                    },
                )
            }
            return
        }

        val deskW = state.desktopWidthDp.coerceAtLeast(600f)
        val deskH = state.desktopHeightDp.coerceAtLeast(300f)
        val targetW = appId.defaultWidthDp.coerceAtMost((deskW - 24f).coerceAtLeast(300f))
        val targetH = appId.defaultHeightDp.coerceAtMost((deskH - 20f).coerceAtLeast(210f))
        val cascade = (state.windows.size % 5) * 24f
        val startX = (deskW * 0.28f + cascade).coerceIn(16f, (deskW - targetW - 8f).coerceAtLeast(16f))
        val startY = (18f + cascade).coerceIn(8f, (deskH - targetH - 8f).coerceAtLeast(8f))

        val title = when (appId) {
            AppId.TERMINAL -> "dev@android-linux: ~"
            AppId.CODE_EDITOR -> "Main.kt — DevDesk Editor"
            AppId.BROWSER -> "Multi-Tab Browser"
            AppId.FILE_MANAGER -> "~/workspace"
            AppId.INSTALLED_APPS -> "Installed Android Apps"
            AppId.SETTINGS -> "Desktop & Launcher Settings"
        }

        val newWindow = DesktopWindow(
            id = "win_${appId.name.lowercase(Locale.ROOT)}_${UUID.randomUUID().toString().take(6)}",
            appId = appId,
            title = title,
            workspaceId = state.activeWorkspaceId,
            xDp = startX,
            yDp = startY,
            widthDp = targetW,
            heightDp = targetH,
            isMinimized = false,
            snapMode = WindowSnapMode.FLOATING,
            zIndex = ++nextZIndex,
        )

        _uiState.update {
            it.copy(
                windows = it.windows + newWindow,
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
            )
        }
    }

    fun toggleAppDesktopMode(packageName: String) {
        _uiState.update { state ->
            val current = state.desktopModePackages
            val turningOn = !current.contains(packageName)
            val updated = if (turningOn) current + packageName else current - packageName
            prefs.edit().putStringSet("desktop_mode_allowed_apps", HashSet(updated)).apply()
            DesktopAccessibilityService.setDesktopModePackages(updated)
            val label = state.installedApps.firstOrNull { it.packageName == packageName }?.label ?: packageName
            state.copy(
                desktopModePackages = updated,
                statusToast = if (turningOn) {
                    "$label: Desktop Mode ON (Split-Screen + Landscape Lock)"
                } else {
                    "$label: Desktop Mode OFF (Standard Full-Screen)"
                },
            )
        }
    }

    fun launchAndroidApp(
        packageName: String,
        modeOverride: AppLaunchMode? = null,
        labelHint: String? = null,
        reorderToFront: Boolean = false,
    ) {
        val state = _uiState.value
        val appInfo = state.installedApps.firstOrNull { it.packageName == packageName }
        val resolvedLabel = labelHint ?: appInfo?.label ?: packageName
        val isDesktopModeAllowed = state.desktopModePackages.contains(packageName)

        // Explicit long-press menu override (e.g. Web-App / Freeform / Landscape Lock)
        if (modeOverride == AppLaunchMode.WEB_APP) {
            val webAppMatch = DesktopWebAppCatalog.match(packageName, resolvedLabel)
            if (webAppMatch != null) {
                openDesktopWebApp(webAppMatch)
                return
            }
        }

        // Per-App Desktop Mode Toggle:
        // - ON (Allowed): Landscape Freeform Window + Landscape Lock Overlay + Return pill
        // - OFF (Default): Normal full-screen Android launch (unless overridden via long-press menu)
        val useFreeform = when (modeOverride) {
            AppLaunchMode.FREEFORM -> true
            AppLaunchMode.LANDSCAPE_LOCK -> false
            AppLaunchMode.SMART_HYBRID -> true
            AppLaunchMode.WEB_APP -> true
            null -> isDesktopModeAllowed
        }
        val useLandscapeLock = when (modeOverride) {
            AppLaunchMode.LANDSCAPE_LOCK -> true
            AppLaunchMode.FREEFORM -> state.landscapeLockOnLaunch
            AppLaunchMode.SMART_HYBRID -> state.landscapeLockOnLaunch
            AppLaunchMode.WEB_APP -> true
            null -> isDesktopModeAllowed
        }
        val shouldReorder = reorderToFront || state.recentExternalPackages.contains(packageName)

        val outcome = repository.launchAndroidApp(
            packageName = packageName,
            appLabel = resolvedLabel,
            useFreeform = useFreeform,
            useLandscapeLock = useLandscapeLock,
            reorderToFront = shouldReorder,
        )
        val toast = when (outcome) {
            SystemMonitorRepository.ExternalLaunchOutcome.FAILED ->
                "Unable to launch package: $packageName"
            SystemMonitorRepository.ExternalLaunchOutcome.SPLIT_SCREEN_AND_LOCK ->
                if (shouldReorder) "Resumed $resolvedLabel in Split-Screen + Landscape Lock"
                else "Launched $resolvedLabel in Split-Screen + Landscape Lock"
            SystemMonitorRepository.ExternalLaunchOutcome.SPLIT_SCREEN_ONLY ->
                if (shouldReorder) "Resumed $resolvedLabel side-by-side (enable Desktop Rotation Service for landscape lock)"
                else "Launched $resolvedLabel side-by-side (enable Desktop Rotation Service for landscape lock)"
            SystemMonitorRepository.ExternalLaunchOutcome.LANDSCAPE_LOCK_ONLY ->
                if (shouldReorder) "Resumed $resolvedLabel with Landscape Lock"
                else "Launched $resolvedLabel with Landscape Lock"
            SystemMonitorRepository.ExternalLaunchOutcome.STANDARD ->
                if (useLandscapeLock && !state.systemStatus.hasAccessibilityRotationService) {
                    "Enable Desktop Rotation Service in Settings → Display for Vivo landscape lock"
                } else null
        }
        _uiState.update { current ->
            val updatedRecents = if (outcome != SystemMonitorRepository.ExternalLaunchOutcome.FAILED) {
                if (current.recentExternalPackages.contains(packageName)) {
                    current.recentExternalPackages
                } else {
                    (current.recentExternalPackages + packageName).takeLast(8)
                }
            } else {
                current.recentExternalPackages
            }
            current.copy(
                isStartMenuOpen = false,
                recentExternalPackages = updatedRecents,
                systemStatus = repository.readSystemStatus(),
                statusToast = toast,
            )
        }
    }

    fun switchToExternalApp(packageName: String) {
        val state = _uiState.value
        val appInfo = state.installedApps.firstOrNull { it.packageName == packageName }
        val resolvedLabel = appInfo?.label ?: packageName
        val isDesktopAllowed = state.desktopModePackages.contains(packageName)

        val outcome = repository.launchAndroidApp(
            packageName = packageName,
            appLabel = resolvedLabel,
            useFreeform = isDesktopAllowed,
            useLandscapeLock = isDesktopAllowed,
            reorderToFront = true,
        )
        _uiState.update { current ->
            current.copy(
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
                systemStatus = repository.readSystemStatus(),
                statusToast = if (outcome == SystemMonitorRepository.ExternalLaunchOutcome.FAILED) {
                    "Unable to resume $resolvedLabel"
                } else {
                    "Switched to $resolvedLabel"
                },
            )
        }
    }

    fun removeRecentExternalApp(packageName: String) {
        _uiState.update { state ->
            val label = state.installedApps.firstOrNull { it.packageName == packageName }?.label ?: packageName
            state.copy(
                recentExternalPackages = state.recentExternalPackages.filterNot { it == packageName },
                statusToast = "Removed $label from taskbar",
            )
        }
    }

    fun openDesktopWebApp(spec: DesktopWebAppSpec) {
        openDesktopWebApp(label = spec.label, url = spec.url)
    }

    fun openDesktopWebApp(label: String, url: String) {
        val state = _uiState.value
        val existing = state.windows.firstOrNull {
            it.appId == AppId.BROWSER && it.webAppUrl.equals(url, ignoreCase = true) && it.webAppTabId != null
        }
        if (existing != null) {
            focusWindow(existing.id)
            _uiState.update { it.copy(statusToast = "Focused $label Desktop Web-App") }
            return
        }
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
                pendingWebAppLaunch = PendingWebAppLaunch(label = label, url = url),
            )
        }
    }

    fun consumePendingWebAppLaunch(launchId: String, label: String, url: String, tabId: String) {
        val state = _uiState.value
        if (state.pendingWebAppLaunch?.id != launchId) return
        val deskW = state.desktopWidthDp.coerceAtLeast(600f)
        val deskH = state.desktopHeightDp.coerceAtLeast(300f)
        val targetW = (deskW * 0.88f).coerceIn(360f, deskW)
        val targetH = (deskH * 0.92f).coerceIn(240f, deskH)
        val cascade = (state.windows.count { it.webAppTabId != null } % 4) * 18f
        val startX = ((deskW - targetW) / 2f + cascade).coerceIn(0f, (deskW - targetW).coerceAtLeast(0f))
        val startY = ((deskH - targetH) / 2f + cascade).coerceIn(0f, (deskH - targetH).coerceAtLeast(0f))

        val newWindow = DesktopWindow(
            id = "win_webapp_${UUID.randomUUID().toString().take(6)}",
            appId = AppId.BROWSER,
            title = "$label · Desktop Web",
            workspaceId = state.activeWorkspaceId,
            xDp = startX,
            yDp = startY,
            widthDp = targetW,
            heightDp = targetH,
            isMinimized = false,
            snapMode = WindowSnapMode.FLOATING,
            zIndex = ++nextZIndex,
            webAppTabId = tabId,
            webAppUrl = url,
            isBorderless = true,
        )
        _uiState.update {
            it.copy(
                windows = it.windows + newWindow,
                pendingWebAppLaunch = null,
                statusToast = "$label opened in Desktop Web-App Mode",
            )
        }
    }

    fun popOutWebAppToFullBrowser(windowId: String) {
        val z = ++nextZIndex
        _uiState.update { state ->
            val target = state.windows.firstOrNull { it.id == windowId } ?: return@update state
            val mainBrowser = state.windows.firstOrNull { it.appId == AppId.BROWSER && it.webAppTabId == null }
            if (mainBrowser != null) {
                state.copy(
                    windows = state.windows
                        .filterNot { it.id == windowId }
                        .map { if (it.id == mainBrowser.id) it.copy(isMinimized = false, zIndex = z) else it },
                )
            } else {
                state.copy(
                    windows = state.windows.map {
                        if (it.id == windowId) {
                            it.copy(
                                title = "Multi-Tab Browser",
                                webAppTabId = null,
                                webAppUrl = null,
                                isBorderless = false,
                                zIndex = z,
                            )
                        } else it
                    },
                )
            }
        }
    }

    fun focusWindow(windowId: String) {
        val z = ++nextZIndex
        _uiState.update { state ->
            val target = state.windows.firstOrNull { it.id == windowId } ?: return@update state
            state.copy(
                activeWorkspaceId = target.workspaceId,
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(),
                windows = state.windows.map { win ->
                    if (win.id == windowId) win.copy(isMinimized = false, zIndex = z) else win
                },
            )
        }
    }

    fun closeWindow(windowId: String) {
        _uiState.update { state ->
            state.copy(windows = state.windows.filterNot { it.id == windowId })
        }
    }

    fun closeActiveWindow() {
        val state = _uiState.value
        val active = state.windows
            .filter { it.workspaceId == state.activeWorkspaceId && !it.isMinimized }
            .maxByOrNull { it.zIndex }
        if (active != null) {
            closeWindow(active.id)
        }
    }

    fun minimizeWindow(windowId: String) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id == windowId) win.copy(isMinimized = true) else win
                },
            )
        }
    }

    fun minimizeActiveWindow(): Boolean {
        val state = _uiState.value
        val active = state.windows
            .filter { it.workspaceId == state.activeWorkspaceId && !it.isMinimized }
            .maxByOrNull { it.zIndex } ?: return false
        minimizeWindow(active.id)
        return true
    }

    fun cycleOpenWindows() {
        val state = _uiState.value
        if (state.windows.isEmpty()) return
        val active = state.windows
            .filter { it.workspaceId == state.activeWorkspaceId && !it.isMinimized }
            .maxByOrNull { it.zIndex }
        val ordered = state.windows.sortedWith(compareBy<DesktopWindow> { it.workspaceId }.thenBy { it.title })
        val next = if (active == null) {
            ordered.first()
        } else {
            val idx = ordered.indexOfFirst { it.id == active.id }
            ordered[(idx + 1) % ordered.size]
        }
        focusWindow(next.id)
    }

    fun minimizeAllOnCurrentWorkspace() {
        _uiState.update { state ->
            state.copy(
                isSystemTrayOpen = false,
                isStartMenuOpen = false,
                windows = state.windows.map { win ->
                    if (win.workspaceId == state.activeWorkspaceId) win.copy(isMinimized = true) else win
                },
            )
        }
    }

    fun toggleTaskbarWindow(windowId: String) {
        val state = _uiState.value
        val target = state.windows.firstOrNull { it.id == windowId } ?: return
        val topVisible = state.windows
            .filter { it.workspaceId == target.workspaceId && !it.isMinimized }
            .maxByOrNull { it.zIndex }

        if (state.activeWorkspaceId == target.workspaceId && !target.isMinimized && topVisible?.id == windowId) {
            minimizeWindow(windowId)
        } else {
            focusWindow(windowId)
        }
    }

    fun toggleMaximizeWindow(windowId: String) {
        val z = ++nextZIndex
        _uiState.update { state ->
            val deskW = state.desktopWidthDp
            val deskH = state.desktopHeightDp
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id != windowId) {
                        win
                    } else if (win.snapMode == WindowSnapMode.MAXIMIZED) {
                        win.copy(
                            snapMode = WindowSnapMode.FLOATING,
                            xDp = win.savedFloatingX,
                            yDp = win.savedFloatingY,
                            widthDp = win.savedFloatingW,
                            heightDp = win.savedFloatingH,
                            zIndex = z,
                        )
                    } else {
                        val saveFloating = win.snapMode == WindowSnapMode.FLOATING
                        win.copy(
                            snapMode = WindowSnapMode.MAXIMIZED,
                            savedFloatingX = if (saveFloating) win.xDp else win.savedFloatingX,
                            savedFloatingY = if (saveFloating) win.yDp else win.savedFloatingY,
                            savedFloatingW = if (saveFloating) win.widthDp else win.savedFloatingW,
                            savedFloatingH = if (saveFloating) win.heightDp else win.savedFloatingH,
                            xDp = 0f,
                            yDp = 0f,
                            widthDp = deskW,
                            heightDp = deskH,
                            zIndex = z,
                        )
                    }
                },
            )
        }
    }

    fun snapWindow(windowId: String, mode: WindowSnapMode) {
        val z = ++nextZIndex
        _uiState.update { state ->
            val deskW = state.desktopWidthDp
            val deskH = state.desktopHeightDp
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id != windowId) {
                        win
                    } else if (win.snapMode == mode) {
                        win.copy(
                            snapMode = WindowSnapMode.FLOATING,
                            xDp = win.savedFloatingX,
                            yDp = win.savedFloatingY,
                            widthDp = win.savedFloatingW,
                            heightDp = win.savedFloatingH,
                            zIndex = z,
                        )
                    } else {
                        val saveFloating = win.snapMode == WindowSnapMode.FLOATING
                        val targetX = when (mode) {
                            WindowSnapMode.SPLIT_RIGHT -> deskW / 2f
                            else -> 0f
                        }
                        val targetW = when (mode) {
                            WindowSnapMode.SPLIT_LEFT, WindowSnapMode.SPLIT_RIGHT -> deskW / 2f
                            else -> deskW
                        }
                        win.copy(
                            snapMode = mode,
                            savedFloatingX = if (saveFloating) win.xDp else win.savedFloatingX,
                            savedFloatingY = if (saveFloating) win.yDp else win.savedFloatingY,
                            savedFloatingW = if (saveFloating) win.widthDp else win.savedFloatingW,
                            savedFloatingH = if (saveFloating) win.heightDp else win.savedFloatingH,
                            xDp = targetX,
                            yDp = 0f,
                            widthDp = targetW,
                            heightDp = deskH,
                            isMinimized = false,
                            zIndex = z,
                        )
                    }
                },
            )
        }
    }

    fun moveWindowBy(windowId: String, deltaXDp: Float, deltaYDp: Float) {
        _uiState.update { state ->
            val deskW = state.desktopWidthDp
            val deskH = state.desktopHeightDp
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id != windowId) {
                        win
                    } else {
                        val restoredW = if (win.snapMode != WindowSnapMode.FLOATING) win.savedFloatingW else win.widthDp
                        val restoredH = if (win.snapMode != WindowSnapMode.FLOATING) win.savedFloatingH else win.heightDp
                        val maxX = (deskW - 100f).coerceAtLeast(0f)
                        val maxY = (deskH - 44f).coerceAtLeast(0f)
                        val newX = (win.xDp + deltaXDp).coerceIn(-restoredW + 120f, maxX)
                        val newY = (win.yDp + deltaYDp).coerceIn(0f, maxY)
                        win.copy(
                            snapMode = WindowSnapMode.FLOATING,
                            xDp = newX,
                            yDp = newY,
                            widthDp = restoredW,
                            heightDp = restoredH,
                            savedFloatingX = newX,
                            savedFloatingY = newY,
                        )
                    }
                },
            )
        }
    }

    fun resizeWindowBy(windowId: String, deltaWDp: Float, deltaHDp: Float) {
        _uiState.update { state ->
            val deskW = state.desktopWidthDp.coerceAtLeast(360f)
            val deskH = state.desktopHeightDp.coerceAtLeast(240f)
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id != windowId) {
                        win
                    } else {
                        val newW = (win.widthDp + deltaWDp).coerceIn(300f, deskW)
                        val newH = (win.heightDp + deltaHDp).coerceIn(195f, deskH)
                        win.copy(
                            snapMode = WindowSnapMode.FLOATING,
                            widthDp = newW,
                            heightDp = newH,
                            savedFloatingW = newW,
                            savedFloatingH = newH,
                        )
                    }
                },
            )
        }
    }

    fun moveShortcutBy(shortcutId: String, deltaXDp: Float, deltaYDp: Float) {
        _uiState.update { state ->
            val maxX = (state.desktopWidthDp - 90f).coerceAtLeast(12f)
            val maxY = (state.desktopHeightDp - 96f).coerceAtLeast(12f)
            state.copy(
                shortcuts = state.shortcuts.map { sc ->
                    if (sc.id == shortcutId) {
                        sc.copy(
                            xDp = (sc.xDp + deltaXDp).coerceIn(8f, maxX),
                            yDp = (sc.yDp + deltaYDp).coerceIn(8f, maxY),
                        )
                    } else {
                        sc
                    }
                },
            )
        }
    }

    fun openShortcut(shortcut: DesktopShortcut) {
        closeOverlays()
        when (shortcut.type) {
            ShortcutType.BUILT_IN_APP -> shortcut.appId?.let { openAppWindow(it) }
            ShortcutType.ANDROID_APP -> shortcut.packageName?.let {
                launchAndroidApp(packageName = it, labelHint = shortcut.label)
            }
            ShortcutType.FOLDER -> {
                shortcut.filePath?.let { path ->
                    navigateFilesTo(File(path))
                }
                openAppWindow(AppId.FILE_MANAGER)
            }
            ShortcutType.FILE -> {
                _uiState.update { it.copy(selectedEditorFile = shortcut.label) }
                openAppWindow(AppId.CODE_EDITOR)
            }
        }
    }

    fun togglePinAndroidApp(app: InstalledAppInfo) {
        _uiState.update { state ->
            val existing = state.shortcuts.firstOrNull {
                it.type == ShortcutType.ANDROID_APP && it.packageName == app.packageName
            }
            if (existing != null) {
                state.copy(
                    shortcuts = state.shortcuts.filterNot { it.id == existing.id },
                    statusToast = "Unpinned ${app.label}",
                )
            } else {
                val slotIndex = state.shortcuts.size
                val col = slotIndex / 3
                val row = slotIndex % 3
                val x = (18f + col * 98f).coerceAtMost((state.desktopWidthDp - 98f).coerceAtLeast(18f))
                val y = (18f + row * 96f).coerceAtMost((state.desktopHeightDp - 96f).coerceAtLeast(18f))
                val pinned = DesktopShortcut(
                    id = "sc_pkg_${app.packageName}",
                    label = app.label,
                    type = ShortcutType.ANDROID_APP,
                    packageName = app.packageName,
                    xDp = x,
                    yDp = y,
                )
                state.copy(
                    shortcuts = state.shortcuts + pinned,
                    statusToast = "Pinned ${app.label} to desktop",
                )
            }
        }
    }

    fun removeShortcut(shortcutId: String) {
        _uiState.update { state ->
            state.copy(
                shortcuts = state.shortcuts.filterNot { it.id == shortcutId },
                contextMenu = ContextMenuState(),
            )
        }
    }

    fun showContextMenu(xDp: Float, yDp: Float, targetShortcutId: String? = null) {
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isSystemTrayOpen = false,
                contextMenu = ContextMenuState(
                    isVisible = true,
                    xDp = xDp,
                    yDp = yDp,
                    targetShortcutId = targetShortcutId,
                ),
            )
        }
    }

    fun dismissContextMenu() {
        _uiState.update { it.copy(contextMenu = ContextMenuState()) }
    }

    fun togglePinTaskbarApp(app: InstalledAppInfo) {
        _uiState.update { state ->
            val current = state.pinnedTaskbarPackages
            val removing = current.contains(app.packageName)
            val updated = if (removing) current - app.packageName else current + app.packageName
            prefs.edit().putStringSet("pinned_taskbar_apps", updated).apply()
            state.copy(
                pinnedTaskbarPackages = updated,
                statusToast = if (removing) "Unpinned ${app.label} from taskbar" else "Pinned ${app.label} to taskbar",
            )
        }
    }

    fun cycleWallpaper() {
        _uiState.update { state ->
            val values = DesktopWallpaper.entries
            val next = values[(values.indexOf(state.wallpaper) + 1) % values.size]
            prefs.edit().putString("wallpaper", next.name).apply()
            state.copy(
                wallpaper = next,
                contextMenu = ContextMenuState(),
                statusToast = "Wallpaper: ${next.label}",
            )
        }
    }

    fun setWallpaper(wallpaper: DesktopWallpaper) {
        prefs.edit().putString("wallpaper", wallpaper.name).apply()
        _uiState.update {
            it.copy(wallpaper = wallpaper, statusToast = "Wallpaper: ${wallpaper.label}")
        }
    }

    fun setAccentTheme(accent: AccentTheme) {
        prefs.edit().putString("accent_theme", accent.name).apply()
        _uiState.update {
            it.copy(accentTheme = accent, statusToast = "Accent: ${accent.label}")
        }
    }

    fun setUiScalePercent(percent: Int) {
        val clamped = percent.coerceIn(85, 125)
        prefs.edit().putInt("ui_scale_percent", clamped).apply()
        _uiState.update { it.copy(uiScalePercent = clamped) }
    }

    fun setLaunchOrientation(mode: LaunchOrientationMode) {
        prefs.edit().putString("launch_orientation", mode.name).apply()
        _uiState.update {
            it.copy(launchOrientation = mode, statusToast = "Orientation: ${mode.label}")
        }
    }

    fun setAppLaunchMode(mode: AppLaunchMode) {
        prefs.edit().putString("app_launch_mode", mode.name).apply()
        _uiState.update {
            it.copy(appLaunchMode = mode, statusToast = "App Launch Mode: ${mode.label}")
        }
    }

    fun setLandscapeLockOnLaunch(enabled: Boolean) {
        prefs.edit().putBoolean("landscape_lock_on_launch", enabled).apply()
        _uiState.update {
            it.copy(
                landscapeLockOnLaunch = enabled,
                statusToast = if (enabled) "Auto Landscape Lock enabled" else "Auto Landscape Lock disabled",
            )
        }
    }

    fun toggleLandscapeLockOverlay(enable: Boolean) {
        val ok = repository.toggleLandscapeLockOverlay(enable)
        _uiState.update {
            it.copy(
                systemStatus = repository.readSystemStatus(),
                statusToast = when {
                    !ok -> "Grant 'Display over other apps' permission first"
                    enable -> "Landscape Lock active — Return pill visible"
                    else -> "Landscape Lock stopped"
                },
            )
        }
    }

    fun openDeveloperSettings() {
        repository.openDeveloperSettings()
    }

    fun openOverlayPermissionSettings() {
        repository.openOverlayPermissionSettings()
    }

    fun openAccessibilitySettings() {
        repository.openAccessibilitySettings()
    }

    fun setImmersiveMode(enabled: Boolean) {
        prefs.edit().putBoolean("immersive_mode", enabled).apply()
        _uiState.update {
            it.copy(
                isImmersiveMode = enabled,
                statusToast = if (enabled) "Immersive fullscreen enabled" else "System bars visible",
            )
        }
    }

    fun requestCreateItem(kind: CreateItemKind) {
        _uiState.update {
            it.copy(
                createItemKind = kind,
                contextMenu = ContextMenuState(),
            )
        }
    }

    fun dismissCreateItemDialog() {
        _uiState.update { it.copy(createItemKind = null) }
    }

    fun confirmCreateItem(rawName: String) {
        val kind = _uiState.value.createItemKind ?: return
        val name = rawName.trim()
        if (name.isEmpty()) return

        val parent = File(_uiState.value.currentFileDirPath)
        val created = when (kind) {
            CreateItemKind.FOLDER -> repository.createFolder(parent, name)
            CreateItemKind.FILE -> repository.createFile(parent, name)
        }

        _uiState.update { state ->
            if (created == null) {
                state.copy(createItemKind = null, statusToast = "Could not create $name")
            } else {
                val slotIndex = state.shortcuts.size
                val col = slotIndex / 3
                val row = slotIndex % 3
                val newShortcut = DesktopShortcut(
                    id = "sc_fs_${UUID.randomUUID().toString().take(6)}",
                    label = created.name,
                    type = if (kind == CreateItemKind.FOLDER) ShortcutType.FOLDER else ShortcutType.FILE,
                    xDp = (18f + col * 98f).coerceAtMost((state.desktopWidthDp - 98f).coerceAtLeast(18f)),
                    yDp = (18f + row * 96f).coerceAtMost((state.desktopHeightDp - 96f).coerceAtLeast(18f)),
                    filePath = created.absolutePath,
                )
                state.copy(
                    createItemKind = null,
                    shortcuts = state.shortcuts + newShortcut,
                    fileEntries = repository.listDirectory(parent),
                    statusToast = "Created ${created.name}",
                )
            }
        }
    }

    fun navigateFilesTo(dir: File) {
        _uiState.update {
            it.copy(
                currentFileDirPath = dir.absolutePath,
                fileEntries = repository.listDirectory(dir),
            )
        }
    }

    fun navigateFilesToRootSubdir(sub: String?) {
        val target = if (sub == null) {
            repository.workspaceRootDir
        } else {
            File(repository.workspaceRootDir, sub).apply { mkdirs() }
        }
        navigateFilesTo(target)
    }

    fun navigateFilesUp() {
        val current = File(_uiState.value.currentFileDirPath)
        val root = repository.workspaceRootDir
        if (current.absolutePath != root.absolutePath && current.parentFile != null) {
            navigateFilesTo(current.parentFile ?: root)
        }
    }

    fun selectEditorFile(fileName: String) {
        _uiState.update { it.copy(selectedEditorFile = fileName) }
    }

    fun openTerminalWithFile(filePath: String, fileName: String) {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val cmd = when (ext) {
            "py" -> "python3 $filePath"
            "kt", "kts" -> "kotlinc $filePath"
            "js", "mjs" -> "node $filePath"
            else -> "cat $filePath"
        }
        openAppWindow(AppId.TERMINAL)
        runTerminalCommand(cmd)
    }

    fun runTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return

        if (cmd.equals("clear", ignoreCase = true)) {
            _uiState.update { it.copy(terminalEntries = emptyList()) }
            return
        }

        val status = repository.readSystemStatus()
        val lower = cmd.lowercase(Locale.ROOT)
        val entries = when {
            lower == "help" -> listOf(
                "Built-in DevDesk commands:",
                "  help           Show available commands",
                "  neofetch       Display Android/Linux host summary",
                "  uname -a       Print kernel & ABI details",
                "  free -m        Show live RAM usage",
                "  ls             List ~/devdesk_home workspace",
                "  cat <path>     Read a file from the coding workspace",
                "  whoami         Print active desktop user",
                "  date           Print current system clock",
                "  clear          Clear terminal buffer",
            )
            lower == "whoami" -> listOf("dev (android-uid)")
            lower == "date" -> listOf("${status.dateText} ${status.timeWithSeconds}")
            lower == "uname -a" || lower == "uname" -> listOf(
                "Linux android-devdesk ${Build.VERSION.RELEASE} ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"} GNU/Linux",
            )
            lower == "free -m" || lower == "free" -> listOf(
                "              total        used        free",
                String.format(
                    Locale.US,
                    "Mem:       %6dMB    %6dMB    %6dMB  (%d%%)",
                    status.totalRamMb,
                    status.usedRamMb,
                    (status.totalRamMb - status.usedRamMb).coerceAtLeast(0L),
                    status.ramUsagePercent,
                ),
            )
            lower == "ls" || lower == "ls -la" -> {
                val files = repository.listDirectory(repository.workspaceRootDir)
                if (files.isEmpty()) listOf("(empty workspace)")
                else files.map { f -> if (f.isDirectory) "${f.name}/" else f.name }
            }
            lower == "neofetch" -> listOf(
                "dev@android-linux",
                "-----------------",
                "OS: DevDesk Linux Shell (Android ${Build.VERSION.RELEASE})",
                "Host: ${Build.MANUFACTURER} ${Build.MODEL}",
                "CPU: ${status.cpuCores} cores (${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"})",
                "Memory: ${status.usedRamMb}MiB / ${status.totalRamMb}MiB (${status.ramUsagePercent}%)",
                "Battery: ${status.batteryPercent}%${if (status.isCharging) " (Charging)" else ""}",
                "Network: ${status.networkLabel}",
            )
            lower.startsWith("cat ") -> {
                val pathArg = cmd.substringAfter("cat ").trim()
                val f = File(pathArg)
                if (f.exists() && f.isFile) {
                    f.readLines().take(24)
                } else {
                    listOf("cat: $pathArg: No such file")
                }
            }
            lower.startsWith("python3 ") || lower.startsWith("kotlinc ") || lower.startsWith("node ") -> {
                val runtime = cmd.substringBefore(" ")
                val pathArg = cmd.substringAfter(" ").trim()
                val f = File(pathArg)
                if (f.exists() && f.isFile) {
                    val lineCount = f.readLines().size
                    listOf(
                        "[$runtime] Target received: $pathArg ($lineCount lines, ${f.length()} bytes)",
                        "[$runtime] Ready to execute in native PTY runtime (coming next prompt).",
                    )
                } else {
                    listOf("$runtime: $pathArg: File not found")
                }
            }
            else -> listOf("bash: $cmd: command queued for native PTY shell (type 'help')")
        }

        val isError = entries.firstOrNull()?.let {
            it.startsWith("bash:") || it.contains("No such file") || it.contains("File not found")
        } == true
        _uiState.update { state ->
            state.copy(
                terminalEntries = (state.terminalEntries + TerminalEntry(cmd, entries, isError)).takeLast(40),
                systemStatus = status,
            )
        }
    }

    fun openDefaultHomeSettings() {
        closeOverlays()
        repository.openDefaultHomeSettings()
    }

    fun openManageAllFilesSettings() {
        repository.openManageAllFilesSettings()
    }

    fun clearStatusToast() {
        _uiState.update { it.copy(statusToast = null) }
    }
}
