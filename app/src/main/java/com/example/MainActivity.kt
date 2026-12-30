package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppId
import com.example.model.LaunchOrientationMode
import com.example.ui.DesktopScreen
import com.example.ui.DesktopViewModel
import com.example.ui.theme.DevDeskTheme

class MainActivity : ComponentActivity() {

    private lateinit var desktopViewModel: DesktopViewModel
    private var isPortraitMode by mutableStateOf(false)
    private var isImmersiveEnabled by mutableStateOf(true)
    private var suppressSystemIme by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        desktopViewModel = ViewModelProvider(this)[DesktopViewModel::class.java]

        val initialState = desktopViewModel.uiState.value
        isImmersiveEnabled = initialState.isImmersiveMode
        applyOrientationMode(initialState.launchOrientation)

        enableEdgeToEdge()
        applyImmersiveMode(isImmersiveEnabled)

        setContent {
            val state by desktopViewModel.uiState.collectAsStateWithLifecycle()
            DevDeskTheme(
                accentTheme = state.accentTheme,
                uiScalePercent = state.uiScalePercent,
            ) {
                DesktopScreen(
                    isPortraitMode = isPortraitMode,
                    onToggleOrientation = { toggleScreenOrientation() },
                    onApplyOrientationMode = { applyOrientationMode(it) },
                    onApplyImmersiveMode = { enabled ->
                        isImmersiveEnabled = enabled
                        applyImmersiveMode(enabled)
                    },
                    onSuppressSystemIme = { suppress ->
                        suppressSystemIme = suppress
                        if (suppress) hideSystemIme()
                    },
                    viewModel = desktopViewModel,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::desktopViewModel.isInitialized) {
            desktopViewModel.refreshLauncherStatus()
        }
        applyImmersiveMode(isImmersiveEnabled)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && ::desktopViewModel.isInitialized) {
            val keyCode = event.keyCode
            val isCtrl = event.isCtrlPressed
            val isAlt = event.isAltPressed

            when {
                keyCode == KeyEvent.KEYCODE_META_LEFT || keyCode == KeyEvent.KEYCODE_META_RIGHT -> {
                    desktopViewModel.toggleStartMenu()
                    return true
                }
                isCtrl && isAlt && keyCode == KeyEvent.KEYCODE_T -> {
                    desktopViewModel.openAppWindow(AppId.TERMINAL)
                    return true
                }
                isCtrl && isAlt && keyCode == KeyEvent.KEYCODE_B -> {
                    desktopViewModel.openAppWindow(AppId.BROWSER)
                    return true
                }
                isCtrl && isAlt && keyCode == KeyEvent.KEYCODE_E -> {
                    desktopViewModel.openAppWindow(AppId.CODE_EDITOR)
                    return true
                }
                isAlt && keyCode == KeyEvent.KEYCODE_TAB -> {
                    desktopViewModel.cycleOpenWindows()
                    return true
                }
                isAlt && keyCode == KeyEvent.KEYCODE_R -> {
                    toggleScreenOrientation()
                    return true
                }
                isAlt && keyCode == KeyEvent.KEYCODE_1 -> {
                    desktopViewModel.selectWorkspace(1)
                    return true
                }
                isAlt && keyCode == KeyEvent.KEYCODE_2 -> {
                    desktopViewModel.selectWorkspace(2)
                    return true
                }
                isAlt && keyCode == KeyEvent.KEYCODE_3 -> {
                    desktopViewModel.selectWorkspace(3)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun applyOrientationMode(mode: LaunchOrientationMode) {
        when (mode) {
            LaunchOrientationMode.AUTO_LANDSCAPE -> {
                isPortraitMode = false
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            LaunchOrientationMode.LOCK_LANDSCAPE -> {
                isPortraitMode = false
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            LaunchOrientationMode.LOCK_PORTRAIT -> {
                isPortraitMode = true
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    private fun toggleScreenOrientation() {
        val nextPortrait = !isPortraitMode
        isPortraitMode = nextPortrait
        requestedOrientation = if (nextPortrait) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        applyImmersiveMode(isImmersiveEnabled)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveMode(isImmersiveEnabled)
            if (suppressSystemIme) hideSystemIme()
        }
    }

    private fun hideSystemIme() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.ime())
    }

    private fun applyImmersiveMode(enabled: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        if (suppressSystemIme) {
            controller.hide(WindowInsetsCompat.Type.ime())
        }
    }
}
