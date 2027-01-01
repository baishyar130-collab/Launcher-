package com.example.system

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight AccessibilityService that applies a system-level
 * [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] orientation lock
 * (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`) whenever an external app with
 * Desktop Mode toggled ON is in the foreground.
 *
 * This bypasses OEM restrictions (e.g. Vivo Funtouch OS) that ignore
 * standard `SYSTEM_ALERT_WINDOW` orientation hints and block `setLaunchBounds`.
 * `canRetrieveWindowContent` is `false` — this service never inspects screen content.
 */
class DesktopAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var lockView: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        _isConnected.value = true
        loadSavedPackagesFromPrefs()
        if (forcedLockActive) {
            applyLandscapeLock(true)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        // Ignore transient system UI overlays so notification shade / IME won't flicker orientation
        if (pkg == "com.android.systemui" ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
        ) {
            return
        }

        if (pkg == packageName) {
            // Back on DevDesk: release temporary external lock so DevDesk manages its own orientation
            forcedLockActive = false
            forcedTargetPackage = null
            applyLandscapeLock(false)
            return
        }

        val shouldLock = manualGlobalLock ||
            (forcedLockActive && (forcedTargetPackage == null || forcedTargetPackage == pkg)) ||
            desktopModePackages.contains(pkg)

        applyLandscapeLock(shouldLock)
    }

    override fun onInterrupt() {
        applyLandscapeLock(false)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        applyLandscapeLock(false)
        _isConnected.value = false
        if (instance === this) {
            instance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        applyLandscapeLock(false)
        _isConnected.value = false
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    private fun loadSavedPackagesFromPrefs() {
        runCatching {
            val prefs = getSharedPreferences("devdesk_prefs", Context.MODE_PRIVATE)
            val saved = prefs.getStringSet("desktop_mode_allowed_apps", emptySet()).orEmpty()
            if (desktopModePackages.isEmpty() && saved.isNotEmpty()) {
                desktopModePackages = saved.toSet()
            }
        }
    }

    private fun applyLandscapeLock(enable: Boolean) {
        val wm = windowManager ?: (getSystemService(Context.WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return

        if (enable) {
            if (lockView != null) {
                _isLockOverlayActive.value = true
                return
            }
            val view = View(this)
            val params = WindowManager.LayoutParams(
                1,
                1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                screenOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            runCatching {
                wm.addView(view, params)
                lockView = view
                _isLockOverlayActive.value = true
            }
        } else {
            val view = lockView
            if (view != null) {
                runCatching { wm.removeViewImmediate(view) }
                lockView = null
            }
            _isLockOverlayActive.value = false
        }
    }

    companion object {
        @Volatile
        private var instance: DesktopAccessibilityService? = null

        @Volatile
        private var desktopModePackages: Set<String> = emptySet()

        @Volatile
        private var forcedLockActive: Boolean = false

        @Volatile
        private var forcedTargetPackage: String? = null

        @Volatile
        private var manualGlobalLock: Boolean = false

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _isLockOverlayActive = MutableStateFlow(false)
        val isLockOverlayActive: StateFlow<Boolean> = _isLockOverlayActive.asStateFlow()

        fun setDesktopModePackages(packages: Set<String>) {
            desktopModePackages = packages.toSet()
        }

        fun setForcedLockActive(active: Boolean, targetPackage: String? = null) {
            forcedLockActive = active
            forcedTargetPackage = if (active) targetPackage else null
            instance?.apply {
                val mainHandler = android.os.Handler(mainLooper)
                mainHandler.post { applyLandscapeLock(active || manualGlobalLock) }
            }
        }

        fun setManualGlobalLock(enable: Boolean) {
            manualGlobalLock = enable
            instance?.apply {
                val mainHandler = android.os.Handler(mainLooper)
                mainHandler.post { applyLandscapeLock(enable || forcedLockActive) }
            }
        }

        fun isServiceEnabled(context: Context): Boolean {
            if (_isConnected.value) return true
            val expected = ComponentName(context, DesktopAccessibilityService::class.java)
            val enabledServices = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                )
            }.getOrNull() ?: return false
            return enabledServices.split(':')
                .mapNotNull { ComponentName.unflattenFromString(it) }
                .any { it == expected }
        }

        fun openAccessibilitySettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                    )
                }
            }
        }
    }
}
