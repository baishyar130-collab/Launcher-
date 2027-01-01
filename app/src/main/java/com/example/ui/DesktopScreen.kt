package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.browser.DesktopBrowserView
import com.example.browser.DesktopWebAppView
import com.example.browser.rememberBrowserStateHolder
import com.example.editor.NativeCodeEditorView
import com.example.editor.rememberEditorStateHolder
import com.example.files.NativeFileManagerView
import com.example.files.rememberFileManagerStateHolder
import com.example.keyboard.FloatingDeveloperKeyboard
import com.example.keyboard.KeyboardInputEvent
import com.example.keyboard.LocalFloatingKeyboard
import com.example.keyboard.applyKeyboardEventToTextField
import com.example.keyboard.rememberKeyboardStateHolder
import com.example.model.AppId
import com.example.model.CreateItemKind
import com.example.model.LaunchOrientationMode
import com.example.model.ShortcutType
import com.example.model.WindowSnapMode
import com.example.terminal.NativeTerminalView
import com.example.terminal.rememberTerminalStateHolder
import com.example.ui.components.CreateDesktopItemDialog
import com.example.ui.components.DesktopContextMenuOverlay
import com.example.ui.components.DesktopShortcutCanvas
import com.example.ui.components.DesktopWallpaperLayer
import com.example.ui.components.DesktopWindowFrame
import com.example.ui.components.InstalledAppsAppView
import com.example.ui.components.StartMenuOverlay
import com.example.ui.components.SystemSettingsWindow
import com.example.ui.components.SystemTrayPopover
import com.example.ui.components.TaskbarPanel
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesktopScreen(
    isPortraitMode: Boolean = false,
    onToggleOrientation: () -> Unit = {},
    onApplyOrientationMode: (LaunchOrientationMode) -> Unit = {},
    onApplyImmersiveMode: (Boolean) -> Unit = {},
    onSuppressSystemIme: (Boolean) -> Unit = {},
    viewModel: DesktopViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val softKeyboard = LocalSoftwareKeyboardController.current

    // Root-scoped persistent state holders so all tools stay alive across minimize/workspace/orientation changes
    val browserState = rememberBrowserStateHolder()
    val editorState = rememberEditorStateHolder()
    val fileManagerState = rememberFileManagerStateHolder(
        onFilesChanged = { editorState.refreshTree() },
    )
    val terminalState = rememberTerminalStateHolder(
        onWorkspaceChanged = {
            editorState.refreshTree()
            fileManagerState.refresh()
        },
    )
    val keyboardState = rememberKeyboardStateHolder()
    var isZenMode by remember { mutableStateOf(false) }

    // Keep system soft keyboard suppressed when floating developer keyboard suppression is enabled
    val shouldSuppressIme = keyboardState.config.suppressSystemIme
    val blockComposeImeSession = keyboardState.config.isVisible && keyboardState.config.suppressSystemIme
    LaunchedEffect(shouldSuppressIme, keyboardState.config.isVisible) {
        onSuppressSystemIme(shouldSuppressIme)
        if (shouldSuppressIme) {
            softKeyboard?.hide()
        }
    }

    // Back button closes Zen mode, dialogs, overlays, or floating keyboard first, then minimizes focused window
    BackHandler(enabled = true) {
        when {
            isZenMode -> isZenMode = false
            state.createItemKind != null -> viewModel.dismissCreateItemDialog()
            state.isStartMenuOpen || state.isSystemTrayOpen || state.contextMenu.isVisible -> viewModel.closeOverlays()
            keyboardState.config.isVisible -> keyboardState.setVisible(false)
            else -> viewModel.minimizeActiveWindow()
        }
    }

    // Auto-dismiss transient desktop status toast
    LaunchedEffect(state.statusToast) {
        if (state.statusToast != null) {
            delay(2_400L)
            viewModel.clearStatusToast()
        }
    }

    // Consume Smart Desktop Web-App launch requests using the persistent Desktop-UA WebView pool
    val pendingWebApp = state.pendingWebAppLaunch
    LaunchedEffect(pendingWebApp?.id) {
        if (pendingWebApp != null) {
            val tabId = browserState.createTab(
                initialUrl = pendingWebApp.url,
                select = false,
                desktopMode = true,
            )
            viewModel.consumePendingWebAppLaunch(
                launchId = pendingWebApp.id,
                label = pendingWebApp.label,
                url = pendingWebApp.url,
                tabId = tabId,
            )
        }
    }

    val installedByPkg = remember(state.installedApps) {
        state.installedApps.associateBy { it.packageName }
    }
    val webAppTabIds = remember(state.windows) {
        state.windows.mapNotNull { it.webAppTabId }.toSet()
    }
    val pinnedPackages = remember(state.shortcuts) {
        state.shortcuts
            .filter { it.type == ShortcutType.ANDROID_APP && it.packageName != null }
            .mapNotNull { it.packageName }
            .toSet()
    }
    val pinnedTaskbarApps = remember(state.pinnedTaskbarPackages, installedByPkg) {
        state.pinnedTaskbarPackages.mapNotNull { installedByPkg[it] }
    }
    val recentExternalApps = remember(state.recentExternalPackages, installedByPkg) {
        state.recentExternalPackages.mapNotNull { installedByPkg[it] }
    }

    val visibleWindows = remember(state.windows, state.activeWorkspaceId) {
        state.windows
            .filter { it.workspaceId == state.activeWorkspaceId && !it.isMinimized }
            .sortedBy { it.zIndex }
    }
    val activeWindow = visibleWindows.maxByOrNull { it.zIndex }
    val activeWindowId = activeWindow?.id

    // Automatically leave Zen Mode if no active window remains on screen
    LaunchedEffect(activeWindowId) {
        if (activeWindowId == null && isZenMode) {
            isZenMode = false
        }
    }

    // Fallback dispatch so tapping floating keyboard works even before clicking inside a text box
    LaunchedEffect(activeWindow?.appId) {
        keyboardState.fallbackHandler = { ev ->
            when (activeWindow?.appId) {
                AppId.CODE_EDITOR -> {
                    val tab = editorState.activeTab
                    if (tab != null) {
                        val cur = TextFieldValue(tab.content, tab.selection)
                        val next = applyKeyboardEventToTextField(
                            current = cur,
                            event = ev,
                            clipboardText = keyboardState.readClipboard(),
                            onCopy = { keyboardState.copyToClipboard(it) },
                            onSave = { editorState.saveActiveFile() },
                            onUndo = { editorState.undo() },
                            onRedo = { editorState.redo() },
                            multiline = true,
                        )
                        if (next != cur) {
                            editorState.onEditorValueChanged(next.text, next.selection)
                        }
                        true
                    } else false
                }
                AppId.TERMINAL -> {
                    if (ev is KeyboardInputEvent.CtrlShortcut && ev.key.lowercaseChar() == 'c') {
                        terminalState.cancelRunning()
                        true
                    } else if (ev is KeyboardInputEvent.CtrlShortcut && ev.key.lowercaseChar() == 'l') {
                        terminalState.clearSession()
                        true
                    } else false
                }
                else -> false
            }
        }
    }

    CompositionLocalProvider(LocalFloatingKeyboard provides keyboardState) {
    InterceptPlatformTextInput(
        interceptor = { request, nextHandler ->
            if (blockComposeImeSession) {
                awaitCancellation()
            } else {
                nextHandler.startInputMethod(request)
            }
        },
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    keyEvent.key == Key.MetaLeft || keyEvent.key == Key.MetaRight -> {
                        viewModel.toggleStartMenu(); true
                    }
                    keyEvent.isCtrlPressed && keyEvent.isAltPressed && keyEvent.key == Key.T -> {
                        viewModel.openAppWindow(AppId.TERMINAL); true
                    }
                    keyEvent.isCtrlPressed && keyEvent.isAltPressed && keyEvent.key == Key.B -> {
                        viewModel.openAppWindow(AppId.BROWSER); true
                    }
                    keyEvent.isCtrlPressed && keyEvent.isAltPressed && keyEvent.key == Key.E -> {
                        viewModel.openAppWindow(AppId.CODE_EDITOR); true
                    }
                    keyEvent.isAltPressed -> when (keyEvent.key) {
                        Key.Tab -> {
                            viewModel.cycleOpenWindows(); true
                        }
                        Key.Spacebar -> {
                            viewModel.toggleStartMenu(); true
                        }
                        Key.One -> {
                            viewModel.selectWorkspace(1); true
                        }
                        Key.Two -> {
                            viewModel.selectWorkspace(2); true
                        }
                        Key.Three -> {
                            viewModel.selectWorkspace(3); true
                        }
                        Key.T -> {
                            viewModel.openAppWindow(AppId.TERMINAL); true
                        }
                        Key.E -> {
                            viewModel.openAppWindow(AppId.CODE_EDITOR); true
                        }
                        Key.B -> {
                            viewModel.openAppWindow(AppId.BROWSER); true
                        }
                        Key.F -> {
                            viewModel.openAppWindow(AppId.FILE_MANAGER); true
                        }
                        Key.R -> {
                            onToggleOrientation(); true
                        }
                        Key.K -> {
                            keyboardState.toggleVisible(); true
                        }
                        Key.W -> {
                            viewModel.closeActiveWindow(); true
                        }
                        else -> false
                    }
                    else -> false
                }
            },
    ) {
        val isCompactWidth = maxWidth.value < 600f

        // Full-bleed wallpaper behind cutouts and taskbar
        DesktopWallpaperLayer(wallpaper = state.wallpaper)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout),
        ) {
            // Desktop Workspace Area (Icons + Floating Windows + Overlays)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val desktopW = maxWidth.value
                val desktopH = maxHeight.value

                LaunchedEffect(desktopW, desktopH) {
                    viewModel.updateDesktopBounds(desktopW, desktopH)
                }

                // Desktop shortcut grid + long-press / right-click canvas (hidden in Zen Mode)
                if (!isZenMode) {
                    DesktopShortcutCanvas(
                        shortcuts = state.shortcuts,
                        installedAppsByPackage = installedByPkg,
                        onDesktopTap = { viewModel.closeOverlays() },
                        onDesktopContextMenu = { x, y -> viewModel.showContextMenu(x, y, null) },
                        onShortcutTap = { viewModel.openShortcut(it) },
                        onShortcutContextMenu = { sc, x, y -> viewModel.showContextMenu(x, y, sc.id) },
                        onShortcutMove = { id, dx, dy -> viewModel.moveShortcutBy(id, dx, dy) },
                    )
                }

                // Persistent Window Manager stack — ALL open windows remain mounted in memory
                state.windows.forEach { window ->
                    key(window.id) {
                        val isWindowVisible = !window.isMinimized &&
                            window.workspaceId == state.activeWorkspaceId &&
                            (!isZenMode || window.id == activeWindowId)
                        val isWindowZen = isZenMode && window.id == activeWindowId
                        DesktopWindowFrame(
                            window = window,
                            isFocused = window.id == activeWindowId && isWindowVisible,
                            isVisible = isWindowVisible,
                            isZenMode = isWindowZen,
                            isBorderless = window.isBorderless,
                            onFocus = { viewModel.focusWindow(window.id) },
                            onMinimize = { viewModel.minimizeWindow(window.id) },
                            onSnapLeft = { viewModel.snapWindow(window.id, WindowSnapMode.SPLIT_LEFT) },
                            onSnapRight = { viewModel.snapWindow(window.id, WindowSnapMode.SPLIT_RIGHT) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(window.id) },
                            onToggleZen = { isZenMode = !isZenMode },
                        onClose = {
                            if (isWindowZen) isZenMode = false
                            window.webAppTabId?.let { browserState.closeTab(it) }
                            viewModel.closeWindow(window.id)
                        },
                        onMoveBy = { dx, dy -> viewModel.moveWindowBy(window.id, dx, dy) },
                        onResizeBy = { dw, dh -> viewModel.resizeWindowBy(window.id, dw, dh) },
                    ) {
                        when (window.appId) {
                            AppId.TERMINAL -> NativeTerminalView(
                                terminalState = terminalState,
                            )
                            AppId.CODE_EDITOR -> NativeCodeEditorView(
                                editorState = editorState,
                                onOpenInBrowser = { fileName, html ->
                                    browserState.openHtmlPreviewTab(fileName, html)
                                    viewModel.openAppWindow(AppId.BROWSER)
                                },
                                onRunInTerminal = { filePath, fileName ->
                                    val parentDir = File(filePath).parent ?: editorState.workspaceRoot.absolutePath
                                    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                                    val cmd = when (ext) {
                                        "py" -> "python $fileName"
                                        "js", "mjs" -> "node $fileName"
                                        "sh" -> "run $fileName"
                                        else -> "cat $fileName"
                                    }
                                    terminalState.openInDirectoryAndRun(parentDir, cmd)
                                    viewModel.openAppWindow(AppId.TERMINAL)
                                },
                            )
                            AppId.BROWSER -> {
                                val webTabId = window.webAppTabId
                                if (webTabId != null) {
                                    DesktopWebAppView(
                                        browserState = browserState,
                                        tabId = webTabId,
                                        title = window.title,
                                        onPopOutToBrowser = {
                                            browserState.selectTab(webTabId)
                                            viewModel.popOutWebAppToFullBrowser(window.id)
                                        },
                                        onToggleZen = { isZenMode = !isZenMode },
                                        onClose = {
                                            if (isWindowZen) isZenMode = false
                                            browserState.closeTab(webTabId)
                                            viewModel.closeWindow(window.id)
                                        },
                                    )
                                } else {
                                    DesktopBrowserView(
                                        browserState = browserState,
                                        isFullscreenBarsHidden = isWindowZen,
                                        onToggleZenFullscreen = { isZenMode = !isZenMode },
                                        excludedTabIds = webAppTabIds,
                                    )
                                }
                            }
                            AppId.FILE_MANAGER -> NativeFileManagerView(
                                state = fileManagerState,
                                onOpenInEditor = { item ->
                                    editorState.openFile(item.path, focus = true)
                                    viewModel.openAppWindow(AppId.CODE_EDITOR)
                                },
                                onOpenInBrowser = { item ->
                                    val file = File(item.path)
                                    val content = runCatching { file.readText() }.getOrDefault("")
                                    val html = if (item.extension == "html" || item.extension == "htm") {
                                        content
                                    } else {
                                        val escaped = content.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                                        "<html><body style='background:#0f172a;color:#e2e8f0;font-family:monospace;padding:16px;'><pre>$escaped</pre></body></html>"
                                    }
                                    browserState.openHtmlPreviewTab(item.name, html)
                                    viewModel.openAppWindow(AppId.BROWSER)
                                },
                                onOpenTerminalHere = { dirPath ->
                                    terminalState.openInDirectoryAndRun(dirPath, null)
                                    viewModel.openAppWindow(AppId.TERMINAL)
                                },
                                onRequestStoragePermission = {
                                    viewModel.openManageAllFilesSettings()
                                },
                            )
                            AppId.INSTALLED_APPS -> InstalledAppsAppView(
                                apps = state.installedApps,
                                pinnedPackages = pinnedPackages,
                                pinnedTaskbarPackages = state.pinnedTaskbarPackages,
                                desktopModePackages = state.desktopModePackages,
                                onLaunchApp = { viewModel.launchAndroidApp(it) },
                                onLaunchAppWithMode = { pkg, mode, label ->
                                    viewModel.launchAndroidApp(pkg, modeOverride = mode, labelHint = label)
                                },
                                onOpenDesktopWebApp = { spec -> viewModel.openDesktopWebApp(spec) },
                                onToggleDesktopMode = { viewModel.toggleAppDesktopMode(it) },
                                onTogglePin = { viewModel.togglePinAndroidApp(it) },
                                onTogglePinTaskbar = { viewModel.togglePinTaskbarApp(it) },
                                onRefresh = { viewModel.refreshInstalledApps() },
                            )
                            AppId.SETTINGS -> {
                                LaunchedEffect(Unit) {
                                    viewModel.refreshLauncherStatus()
                                }
                                SystemSettingsWindow(
                                    currentWallpaper = state.wallpaper,
                                    accentTheme = state.accentTheme,
                                    uiScalePercent = state.uiScalePercent,
                                    launchOrientation = state.launchOrientation,
                                    appLaunchMode = state.appLaunchMode,
                                    landscapeLockOnLaunch = state.landscapeLockOnLaunch,
                                    isImmersiveMode = state.isImmersiveMode,
                                    isDefaultHome = state.isDefaultHome,
                                    defaultHomePackage = state.defaultHomePackage,
                                    workspacePath = editorState.workspaceRoot.absolutePath,
                                    systemStatus = state.systemStatus,
                                    onSelectWallpaper = { viewModel.setWallpaper(it) },
                                    onSelectAccent = { viewModel.setAccentTheme(it) },
                                    onChangeUiScale = { viewModel.setUiScalePercent(it) },
                                    onSelectLaunchOrientation = { mode ->
                                        viewModel.setLaunchOrientation(mode)
                                        onApplyOrientationMode(mode)
                                    },
                                    onSelectAppLaunchMode = { viewModel.setAppLaunchMode(it) },
                                    onToggleLandscapeLockOnLaunch = { viewModel.setLandscapeLockOnLaunch(it) },
                                    onToggleLandscapeLockOverlay = { viewModel.toggleLandscapeLockOverlay(it) },
                                    onOpenDeveloperSettings = { viewModel.openDeveloperSettings() },
                                    onOpenOverlaySettings = { viewModel.openOverlayPermissionSettings() },
                                    onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                                    onToggleImmersiveMode = { enabled ->
                                        viewModel.setImmersiveMode(enabled)
                                        onApplyImmersiveMode(enabled)
                                    },
                                    onOpenDefaultLauncher = { viewModel.openDefaultHomeSettings() },
                                    onOpenStorageSettings = { viewModel.openManageAllFilesSettings() },
                                )
                            }
                        }
                    }
                    }
                }

                // Scrim for dismissing Start Menu / System Tray
                if (state.isStartMenuOpen || state.isSystemTrayOpen) {
                    Box(
                        modifier = Modifier
                            .zIndex(900f)
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { viewModel.closeOverlays() },
                            ),
                    )
                }

                // Start Menu Overlay (bottom-left anchored)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isStartMenuOpen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 }),
                    modifier = Modifier
                        .zIndex(950f)
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 8.dp),
                ) {
                    StartMenuOverlay(
                        searchQuery = state.startMenuSearch,
                        selectedCategory = state.startMenuCategory,
                        installedApps = state.installedApps,
                        pinnedPackages = pinnedPackages,
                        pinnedTaskbarPackages = state.pinnedTaskbarPackages,
                        desktopModePackages = state.desktopModePackages,
                        isLoadingApps = state.isLoadingApps,
                        maxHeightDp = desktopH,
                        isCompactWidth = isCompactWidth,
                        onSearchChange = { viewModel.updateStartMenuSearch(it) },
                        onCategorySelect = { viewModel.selectStartMenuCategory(it) },
                        onOpenBuiltInApp = { viewModel.openAppWindow(it) },
                        onLaunchAndroidApp = { viewModel.launchAndroidApp(it) },
                        onLaunchAndroidAppWithMode = { pkg, mode, label ->
                            viewModel.launchAndroidApp(pkg, modeOverride = mode, labelHint = label)
                        },
                        onOpenDesktopWebApp = { spec -> viewModel.openDesktopWebApp(spec) },
                        onToggleDesktopMode = { viewModel.toggleAppDesktopMode(it) },
                        onTogglePinApp = { viewModel.togglePinAndroidApp(it) },
                        onTogglePinTaskbar = { viewModel.togglePinTaskbarApp(it) },
                        onRefreshApps = { viewModel.refreshInstalledApps() },
                        onOpenDefaultLauncher = { viewModel.openDefaultHomeSettings() },
                    )
                }

                // System Tray Popover (bottom-right anchored)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isSystemTrayOpen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 }),
                    modifier = Modifier
                        .zIndex(950f)
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 8.dp),
                ) {
                    SystemTrayPopover(
                        status = state.systemStatus,
                        currentWallpaper = state.wallpaper,
                        onSelectWallpaper = { viewModel.setWallpaper(it) },
                        onOpenSettings = { viewModel.openAppWindow(AppId.SETTINGS) },
                        onOpenDefaultLauncher = { viewModel.openDefaultHomeSettings() },
                        onShowDesktop = { viewModel.minimizeAllOnCurrentWorkspace() },
                    )
                }

                // Context Menu Overlay (long-press / right-click)
                val targetShortcut = state.contextMenu.targetShortcutId?.let { id ->
                    state.shortcuts.firstOrNull { it.id == id }
                }
                Box(modifier = Modifier.zIndex(980f)) {
                    DesktopContextMenuOverlay(
                        menuState = state.contextMenu,
                        desktopWidthDp = desktopW,
                        desktopHeightDp = desktopH,
                        targetShortcut = targetShortcut,
                        onDismiss = { viewModel.dismissContextMenu() },
                        onOpenShortcut = { viewModel.openShortcut(it) },
                        onLaunchShortcutWithMode = { sc, mode ->
                            viewModel.dismissContextMenu()
                            sc.packageName?.let { pkg ->
                                viewModel.launchAndroidApp(
                                    packageName = pkg,
                                    modeOverride = mode,
                                    labelHint = sc.label,
                                )
                            }
                        },
                        onOpenDesktopWebApp = { spec -> viewModel.openDesktopWebApp(spec) },
                        onRemoveShortcut = { viewModel.removeShortcut(it) },
                        onNewFolder = { viewModel.requestCreateItem(CreateItemKind.FOLDER) },
                        onNewFile = { viewModel.requestCreateItem(CreateItemKind.FILE) },
                        onOpenTerminal = { viewModel.openAppWindow(AppId.TERMINAL) },
                        onChangeWallpaper = { viewModel.cycleWallpaper() },
                        onOpenAppDrawer = { viewModel.toggleStartMenu() },
                        onDefaultLauncher = { viewModel.openDefaultHomeSettings() },
                        onRefreshApps = {
                            viewModel.dismissContextMenu()
                            viewModel.refreshInstalledApps()
                        },
                    )
                }

                // Transient subtle status toast
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.statusToast != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .zIndex(990f)
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlatePanel.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.45f)),
                        shadowElevation = 8.dp,
                    ) {
                        Text(
                            text = state.statusToast.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }

                // Small Floating Exit-Zen Pill (top-right) when in Zen / Fullscreen Mode
                androidx.compose.animation.AnimatedVisibility(
                    visible = isZenMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .zIndex(995f)
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SlatePanel.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ElectricSky.copy(alpha = 0.5f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .clickable { isZenMode = false }
                            .testTag("zen_exit_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = ElectricSky,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Exit",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Floating Keyboard Trigger Pill when a text field is focused and custom keyboard is closed
                androidx.compose.animation.AnimatedVisibility(
                    visible = !keyboardState.config.isVisible && keyboardState.activeTarget != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .zIndex(965f)
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SlatePanel.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, TerminalEmerald.copy(alpha = 0.65f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .clickable {
                                softKeyboard?.hide()
                                keyboardState.setVisible(true)
                            }
                            .testTag("floating_keyboard_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = "Open floating developer keyboard",
                                tint = TerminalEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Keyboard",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Floating Draggable & Resizable Developer Keyboard Overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = keyboardState.config.isVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .zIndex(970f)
                        .fillMaxSize(),
                ) {
                    FloatingDeveloperKeyboard(keyboardState = keyboardState)
                }
            }

            // Ultra-Slim Bottom Linux Taskbar Panel (32dp) — hidden in Zen Mode
            if (!isZenMode) {
                TaskbarPanel(
                    workspaces = state.workspaces,
                    activeWorkspaceId = state.activeWorkspaceId,
                    windows = state.windows,
                    activeWindowId = activeWindowId,
                    pinnedTaskbarApps = pinnedTaskbarApps,
                    recentExternalApps = recentExternalApps,
                    systemStatus = state.systemStatus,
                    isStartMenuOpen = state.isStartMenuOpen,
                    isSystemTrayOpen = state.isSystemTrayOpen,
                    isPortraitMode = isPortraitMode,
                    isKeyboardOpen = keyboardState.config.isVisible,
                    isCompactWidth = isCompactWidth,
                    onToggleStartMenu = { viewModel.toggleStartMenu() },
                    onSelectWorkspace = { viewModel.selectWorkspace(it) },
                    onWindowTabClick = { viewModel.toggleTaskbarWindow(it) },
                    onExternalAppClick = { viewModel.switchToExternalApp(it) },
                    onDismissExternalApp = { viewModel.removeRecentExternalApp(it) },
                    onLaunchPinnedApp = { viewModel.launchAndroidApp(it) },
                    onUnpinTaskbarApp = { viewModel.togglePinTaskbarApp(it) },
                    onToggleSystemTray = { viewModel.toggleSystemTray() },
                    onToggleOrientation = onToggleOrientation,
                    onToggleKeyboard = {
                        softKeyboard?.hide()
                        keyboardState.toggleVisible()
                    },
                    modifier = Modifier.zIndex(1000f),
                )
            }
        }
    }
    }

    CreateDesktopItemDialog(
        kind = state.createItemKind,
        onDismiss = { viewModel.dismissCreateItemDialog() },
        onConfirm = { name -> viewModel.confirmCreateItem(name) },
    )
    }
}
