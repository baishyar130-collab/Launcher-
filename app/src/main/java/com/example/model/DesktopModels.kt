package com.example.model

import android.content.ComponentName
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable

enum class AppId(
    val displayTitle: String,
    val shortTitle: String,
    val defaultWorkspaceId: Int,
    val defaultWidthDp: Float,
    val defaultHeightDp: Float,
    val category: AppCategory,
    val description: String,
) {
    BROWSER(
        displayTitle = "Multi-Tab Browser",
        shortTitle = "Browser",
        defaultWorkspaceId = 2,
        defaultWidthDp = 560f,
        defaultHeightDp = 340f,
        category = AppCategory.DEV_TOOLS,
        description = "Lightweight developer web workspace with tab management",
    ),
    CODE_EDITOR(
        displayTitle = "Code Editor",
        shortTitle = "Code Editor",
        defaultWorkspaceId = 1,
        defaultWidthDp = 540f,
        defaultHeightDp = 330f,
        category = AppCategory.DEV_TOOLS,
        description = "Syntax-aware editor for Kotlin, Python, JS & shell scripts",
    ),
    TERMINAL(
        displayTitle = "Linux Terminal",
        shortTitle = "Terminal",
        defaultWorkspaceId = 3,
        defaultWidthDp = 500f,
        defaultHeightDp = 300f,
        category = AppCategory.DEV_TOOLS,
        description = "Developer shell environment with live system telemetry",
    ),
    FILE_MANAGER(
        displayTitle = "File Manager",
        shortTitle = "File Manager",
        defaultWorkspaceId = 1,
        defaultWidthDp = 510f,
        defaultHeightDp = 310f,
        category = AppCategory.DEV_TOOLS,
        description = "Browse local project folders and coding workspace files",
    ),
    INSTALLED_APPS(
        displayTitle = "Installed Apps",
        shortTitle = "Apps",
        defaultWorkspaceId = 1,
        defaultWidthDp = 540f,
        defaultHeightDp = 320f,
        category = AppCategory.SYSTEM,
        description = "Inspect, launch, and pin installed Android applications",
    ),
    SETTINGS(
        displayTitle = "Desktop Settings",
        shortTitle = "Settings",
        defaultWorkspaceId = 1,
        defaultWidthDp = 480f,
        defaultHeightDp = 310f,
        category = AppCategory.SYSTEM,
        description = "Wallpaper, default home launcher, and storage permissions",
    ),
}

enum class AppCategory(val label: String) {
    ALL("All Apps"),
    DESKTOP_ALLOWED("Desktop Allowed"),
    DEV_TOOLS("Dev Tools"),
    ANDROID_APPS("Android Apps"),
    SYSTEM("System"),
}

enum class DesktopWallpaper(val label: String, val subtitle: String) {
    UBUNTU_DARK("Ubuntu Dark", "Sculptural dark GNOME waves"),
    KALI_MATRIX("Kali Matrix", "Emerald digital terminal rain"),
    ARCH_MINIMAL("Arch Minimal", "Clean geometric midnight slate"),
    CYBER_GRID("Cyber Grid", "Midnight cyan blueprint planes"),
}

enum class AccentTheme(val label: String, val colorHex: Long) {
    UBUNTU_ORANGE("Ubuntu Orange", 0xFFF97316),
    ARCH_BLUE("Arch Blue", 0xFF38BDF8),
    KALI_CYAN("Kali Cyan", 0xFF22D3EE),
    MATRIX_GREEN("Matrix Green", 0xFF34D399),
}

enum class LaunchOrientationMode(val label: String, val subtitle: String) {
    AUTO_LANDSCAPE("Auto-Landscape", "Sensor landscape (default)"),
    LOCK_LANDSCAPE("Lock Landscape", "Fixed horizontal desktop"),
    LOCK_PORTRAIT("Lock Portrait", "One-handed vertical mode"),
}

enum class WindowSnapMode {
    FLOATING,
    SPLIT_LEFT,
    SPLIT_RIGHT,
    MAXIMIZED,
}

@Immutable
data class WorkspaceInfo(
    val id: Int,
    val name: String,
    val shortHint: String,
)

@Immutable
data class DesktopWindow(
    val id: String,
    val appId: AppId,
    val title: String,
    val workspaceId: Int,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isMinimized: Boolean = false,
    val snapMode: WindowSnapMode = WindowSnapMode.FLOATING,
    val zIndex: Int = 1,
    val savedFloatingX: Float = xDp,
    val savedFloatingY: Float = yDp,
    val savedFloatingW: Float = widthDp,
    val savedFloatingH: Float = heightDp,
    val webAppTabId: String? = null,
    val webAppUrl: String? = null,
    val isBorderless: Boolean = false,
)

enum class ShortcutType {
    BUILT_IN_APP,
    ANDROID_APP,
    FOLDER,
    FILE,
}

@Immutable
data class DesktopShortcut(
    val id: String,
    val label: String,
    val type: ShortcutType,
    val appId: AppId? = null,
    val packageName: String? = null,
    val xDp: Float,
    val yDp: Float,
    val filePath: String? = null,
)

@Immutable
data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val icon: Drawable? = null,
    val isSystemApp: Boolean = false,
)

@Immutable
data class SystemStatus(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val networkLabel: String = "Offline",
    val isWifiConnected: Boolean = false,
    val isNetworkConnected: Boolean = false,
    val usedRamMb: Long = 0L,
    val totalRamMb: Long = 0L,
    val ramUsagePercent: Int = 0,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val timeText: String = "00:00",
    val timeWithSeconds: String = "00:00:00",
    val dateText: String = "",
    val hasAllFilesAccess: Boolean = false,
    val isFreeformEnabled: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isLandscapeLockActive: Boolean = false,
    val hasAccessibilityRotationService: Boolean = false,
    val isAccessibilityLockActive: Boolean = false,
)

@Immutable
data class ContextMenuState(
    val isVisible: Boolean = false,
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val targetShortcutId: String? = null,
)

enum class CreateItemKind {
    FOLDER,
    FILE,
}

@Immutable
data class TerminalEntry(
    val command: String,
    val output: List<String>,
    val isError: Boolean = false,
)

@Immutable
data class WorkspaceFileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
)
