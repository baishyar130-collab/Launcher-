package com.example.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject

val LocalFloatingKeyboard = compositionLocalOf<KeyboardStateHolder?> { null }

@Stable
class KeyboardStateHolder(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("devdesk_keyboard_prefs", Context.MODE_PRIVATE)
    private val clipboardManager = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    var config by mutableStateOf(loadConfig())
        private set

    var isShiftOn by mutableStateOf(false)
    var isCapsLockOn by mutableStateOf(false)
    var isCtrlOn by mutableStateOf(false)
    var isAltOn by mutableStateOf(false)
    var miniLayerIndex by mutableStateOf(0) // 0=ABC, 1=123, 2=SYM
    var isCustomizerOpen by mutableStateOf(false)

    var activeTarget by mutableStateOf<KeyboardTarget?>(null)
        private set

    var fallbackHandler: ((KeyboardInputEvent) -> Boolean)? = null

    fun registerTarget(target: KeyboardTarget) {
        activeTarget = target
    }

    fun clearTarget(id: String) {
        if (activeTarget?.id == id) {
            activeTarget = null
        }
    }

    fun onTextFieldFocusGained(target: KeyboardTarget) {
        activeTarget = target
        if (config.autoShowOnFocus && !config.isVisible) {
            config = config.copy(isVisible = true)
            persistConfig(config)
        }
    }

    fun toggleVisible() {
        updateConfig { it.copy(isVisible = !it.isVisible) }
    }

    fun setVisible(visible: Boolean) {
        if (config.isVisible == visible) return
        updateConfig { it.copy(isVisible = visible) }
    }

    fun setLayoutMode(mode: KeyboardLayoutMode) {
        updateConfig { it.copy(layoutMode = mode) }
    }

    fun setOpacity(opacity: Float) {
        updateConfig { it.copy(opacity = opacity.coerceIn(0.40f, 1.0f)) }
    }

    fun setKeySpacing(dp: Float) {
        updateConfig { it.copy(keySpacingDp = dp.coerceIn(1f, 8f)) }
    }

    fun setKeyFontScale(scale: Float) {
        updateConfig { it.copy(keyFontScale = scale.coerceIn(0.80f, 1.35f)) }
    }

    fun setSuppressSystemIme(suppress: Boolean) {
        updateConfig { it.copy(suppressSystemIme = suppress) }
    }

    fun setAutoShowOnFocus(autoShow: Boolean) {
        updateConfig { it.copy(autoShowOnFocus = autoShow) }
    }

    fun setPosition(xFraction: Float, yFraction: Float, snapCorner: KeyboardSnapCorner = KeyboardSnapCorner.FREE) {
        val maxX = (1f - config.widthFraction).coerceAtLeast(0f)
        val maxY = (1f - config.heightFraction).coerceAtLeast(0f)
        updateConfig {
            it.copy(
                xFraction = xFraction.coerceIn(0f, maxX),
                yFraction = yFraction.coerceIn(0f, maxY),
                snapCorner = snapCorner,
            )
        }
    }

    fun snapTo(corner: KeyboardSnapCorner) {
        val (nx, ny) = snapCoordinates(corner, config.widthFraction, config.heightFraction)
        updateConfig {
            it.copy(
                xFraction = nx,
                yFraction = ny,
                snapCorner = corner,
            )
        }
    }

    fun setSizeDp(widthDp: Float, heightDp: Float) {
        updateConfig {
            it.copy(
                widthDp = widthDp.coerceIn(220f, 520f),
                heightDp = heightDp.coerceIn(130f, 300f),
            )
        }
    }

    fun adjustSizeBy(deltaWidthDp: Float, deltaHeightDp: Float) {
        setSizeDp(config.widthDp + deltaWidthDp, config.heightDp + deltaHeightDp)
    }

    fun setSize(widthFraction: Float, heightFraction: Float, anchorRight: Boolean = false) {
        val w = widthFraction.coerceIn(0.26f, 0.96f)
        val h = heightFraction.coerceIn(0.26f, 0.78f)
        val prevRight = config.xFraction + config.widthFraction
        val rawX = if (anchorRight) prevRight - w else config.xFraction
        val maxX = (1f - w).coerceAtLeast(0f)
        val maxY = (1f - h).coerceAtLeast(0f)
        updateConfig {
            it.copy(
                widthFraction = w,
                heightFraction = h,
                xFraction = rawX.coerceIn(0f, maxX),
                yFraction = it.yFraction.coerceIn(0f, maxY),
            )
        }
    }

    fun updateSymbolAt(index: Int, symbol: String) {
        val trimmed = symbol.ifBlank { return }
        val updated = config.customSymbolRow.toMutableList()
        if (index in updated.indices) {
            updated[index] = trimmed
            updateConfig { it.copy(customSymbolRow = updated) }
        }
    }

    fun addCustomSymbol(symbol: String) {
        val trimmed = symbol.trim()
        if (trimmed.isEmpty()) return
        updateConfig { it.copy(customSymbolRow = it.customSymbolRow + trimmed) }
    }

    fun removeSymbolAt(index: Int) {
        if (config.customSymbolRow.size <= 1) return
        val updated = config.customSymbolRow.toMutableList()
        if (index in updated.indices) {
            updated.removeAt(index)
            updateConfig { it.copy(customSymbolRow = updated) }
        }
    }

    fun moveSymbol(index: Int, delta: Int) {
        val updated = config.customSymbolRow.toMutableList()
        val target = index + delta
        if (index !in updated.indices || target !in updated.indices) return
        val item = updated.removeAt(index)
        updated.add(target, item)
        updateConfig { it.copy(customSymbolRow = updated) }
    }

    fun setRowKeyOverride(slotKey: String, value: String) {
        val next = config.customRowOverrides.toMutableMap()
        if (value.isBlank()) next.remove(slotKey) else next[slotKey] = value
        updateConfig { it.copy(customRowOverrides = next) }
    }

    fun clearRowOverrides() {
        updateConfig { it.copy(customRowOverrides = emptyMap()) }
    }

    fun addMacro(label: String, text: String) {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty() || text.isEmpty()) return
        updateConfig {
            it.copy(macros = it.macros + CustomMacroKey(label = cleanLabel, text = text))
        }
    }

    fun updateMacro(id: String, label: String, text: String) {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty() || text.isEmpty()) return
        updateConfig { cfg ->
            cfg.copy(macros = cfg.macros.map { if (it.id == id) it.copy(label = cleanLabel, text = text) else it })
        }
    }

    fun deleteMacro(id: String) {
        updateConfig { cfg -> cfg.copy(macros = cfg.macros.filterNot { it.id == id }) }
    }

    fun resetDefaults() {
        val wasVisible = config.isVisible
        val fresh = FloatingKeyboardConfig(isVisible = wasVisible)
        config = fresh
        persistConfig(fresh)
    }

    fun readClipboard(): String? = runCatching {
        clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString()
    }.getOrNull()

    fun copyToClipboard(text: String) {
        runCatching {
            clipboardManager?.setPrimaryClip(ClipData.newPlainText("DevDesk", text))
        }
    }

    fun resolveKeyLabel(slotKey: String, defaultChar: String): String {
        val overridden = config.customRowOverrides[slotKey] ?: defaultChar
        return if ((isShiftOn || isCapsLockOn) && overridden.length == 1 && overridden[0].isLetter()) {
            overridden.uppercase()
        } else {
            overridden
        }
    }

    fun toggleShift() {
        if (isCapsLockOn) {
            isCapsLockOn = false
            isShiftOn = false
        } else if (isShiftOn) {
            isCapsLockOn = true
            isShiftOn = false
        } else {
            isShiftOn = true
        }
    }

    fun pressTextKey(rawText: String) {
        if (isCtrlOn && rawText.length == 1) {
            isCtrlOn = false
            isAltOn = false
            dispatch(KeyboardInputEvent.CtrlShortcut(rawText[0]))
            return
        }
        val text = if ((isShiftOn || isCapsLockOn) && rawText.length == 1 && rawText[0].isLetter()) {
            rawText.uppercase()
        } else {
            rawText
        }
        dispatch(KeyboardInputEvent.InsertText(text))
        if (isShiftOn) isShiftOn = false
        if (isAltOn) isAltOn = false
    }

    fun dispatch(event: KeyboardInputEvent) {
        val handledByTarget = activeTarget?.onEvent?.invoke(event) ?: false
        if (!handledByTarget) {
            fallbackHandler?.invoke(event)
        }
        if (event is KeyboardInputEvent.CtrlShortcut) {
            isCtrlOn = false
        }
    }

    private fun updateConfig(transform: (FloatingKeyboardConfig) -> FloatingKeyboardConfig) {
        val next = transform(config)
        config = next
        persistConfig(next)
    }

    private fun loadConfig(): FloatingKeyboardConfig {
        val layoutRaw = prefs.getString("layout_mode", null)
        val snapRaw = prefs.getString("snap_corner", null)
        val symbolsJson = prefs.getString("custom_symbols", null)
        val overridesJson = prefs.getString("row_overrides", null)
        val macrosJson = prefs.getString("macros", null)

        val symbols = symbolsJson?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { arr.getString(it) }.takeIf { it.isNotEmpty() }
            }.getOrNull()
        } ?: defaultCustomSymbols()

        val overrides = overridesJson?.let { raw ->
            runCatching {
                val obj = JSONObject(raw)
                buildMap {
                    obj.keys().forEach { key -> put(key, obj.getString(key)) }
                }
            }.getOrNull()
        } ?: emptyMap()

        val macros = macrosJson?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { i ->
                    val obj = arr.getJSONObject(i)
                    CustomMacroKey(
                        id = obj.optString("id", "mac_$i"),
                        label = obj.getString("label"),
                        text = obj.getString("text"),
                    )
                }
            }.getOrNull()
        } ?: defaultMacros()

        return FloatingKeyboardConfig(
            isVisible = prefs.getBoolean("is_visible", false),
            suppressSystemIme = prefs.getBoolean("suppress_system_ime", true),
            autoShowOnFocus = prefs.getBoolean("auto_show_on_focus", false),
            layoutMode = KeyboardLayoutMode.entries.firstOrNull { it.name == layoutRaw }
                ?: KeyboardLayoutMode.COMPACT_QWERTY,
            widthDp = prefs.getFloat("width_dp", 280f).coerceIn(220f, 520f),
            heightDp = prefs.getFloat("height_dp", 160f).coerceIn(130f, 300f),
            widthFraction = prefs.getFloat("width_fraction", 0.36f).coerceIn(0.26f, 0.96f),
            heightFraction = prefs.getFloat("height_fraction", 0.40f).coerceIn(0.26f, 0.78f),
            xFraction = prefs.getFloat("x_fraction", 0.62f).coerceIn(0f, 0.9f),
            yFraction = prefs.getFloat("y_fraction", 0.56f).coerceIn(0f, 0.9f),
            snapCorner = KeyboardSnapCorner.entries.firstOrNull { it.name == snapRaw }
                ?: KeyboardSnapCorner.BOTTOM_RIGHT,
            opacity = prefs.getFloat("opacity", 0.92f).coerceIn(0.40f, 1.0f),
            keySpacingDp = prefs.getFloat("key_spacing_dp", 3f).coerceIn(1f, 8f),
            keyFontScale = prefs.getFloat("key_font_scale", 1.0f).coerceIn(0.80f, 1.35f),
            customSymbolRow = symbols,
            customRowOverrides = overrides,
            macros = macros,
        )
    }

    private fun persistConfig(cfg: FloatingKeyboardConfig) {
        val symArr = JSONArray().apply { cfg.customSymbolRow.forEach { put(it) } }
        val ovObj = JSONObject().apply { cfg.customRowOverrides.forEach { (k, v) -> put(k, v) } }
        val macArr = JSONArray().apply {
            cfg.macros.forEach { m ->
                put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("label", m.label)
                        put("text", m.text)
                    },
                )
            }
        }
        prefs.edit()
            .putBoolean("is_visible", cfg.isVisible)
            .putBoolean("suppress_system_ime", cfg.suppressSystemIme)
            .putBoolean("auto_show_on_focus", cfg.autoShowOnFocus)
            .putString("layout_mode", cfg.layoutMode.name)
            .putFloat("width_dp", cfg.widthDp)
            .putFloat("height_dp", cfg.heightDp)
            .putFloat("width_fraction", cfg.widthFraction)
            .putFloat("height_fraction", cfg.heightFraction)
            .putFloat("x_fraction", cfg.xFraction)
            .putFloat("y_fraction", cfg.yFraction)
            .putString("snap_corner", cfg.snapCorner.name)
            .putFloat("opacity", cfg.opacity)
            .putFloat("key_spacing_dp", cfg.keySpacingDp)
            .putFloat("key_font_scale", cfg.keyFontScale)
            .putString("custom_symbols", symArr.toString())
            .putString("row_overrides", ovObj.toString())
            .putString("macros", macArr.toString())
            .apply()
    }
}

@Composable
fun rememberKeyboardStateHolder(): KeyboardStateHolder {
    val context = LocalContext.current
    return remember(context) { KeyboardStateHolder(context) }
}
