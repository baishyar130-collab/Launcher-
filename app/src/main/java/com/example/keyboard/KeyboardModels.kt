package com.example.keyboard

import androidx.compose.ui.text.input.TextFieldValue
import java.util.UUID

enum class KeyboardLayoutMode(val label: String, val shortLabel: String) {
    COMPACT_QWERTY("Compact QWERTY + Code Symbols", "QWERTY+"),
    ONE_HANDED_MINI("One-Handed Mini Pad", "Mini Pad"),
    SYMBOL_NAV_PAD("Coding Symbols & Navigation Pad", "Sym & Nav"),
}

enum class KeyboardSnapCorner(val label: String, val shortLabel: String) {
    FREE("Free Position", "Free"),
    TOP_LEFT("Top-Left", "TL"),
    TOP_RIGHT("Top-Right", "TR"),
    BOTTOM_LEFT("Bottom-Left", "BL"),
    BOTTOM_CENTER("Bottom-Center", "BC"),
    BOTTOM_RIGHT("Bottom-Right", "BR"),
}

data class CustomMacroKey(
    val id: String = "mac_${UUID.randomUUID().toString().take(6)}",
    val label: String,
    val text: String,
)

data class FloatingKeyboardConfig(
    val isVisible: Boolean = false,
    val suppressSystemIme: Boolean = true,
    val autoShowOnFocus: Boolean = false,
    val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.COMPACT_QWERTY,
    val widthDp: Float = 280f,
    val heightDp: Float = 160f,
    val widthFraction: Float = 0.36f,
    val heightFraction: Float = 0.40f,
    val xFraction: Float = 0.62f,
    val yFraction: Float = 0.56f,
    val snapCorner: KeyboardSnapCorner = KeyboardSnapCorner.BOTTOM_RIGHT,
    val opacity: Float = 0.92f,
    val keySpacingDp: Float = 2.5f,
    val keyFontScale: Float = 1.0f,
    val customSymbolRow: List<String> = defaultCustomSymbols(),
    val customRowOverrides: Map<String, String> = emptyMap(),
    val macros: List<CustomMacroKey> = defaultMacros(),
)

sealed interface KeyboardInputEvent {
    data class InsertText(val text: String) : KeyboardInputEvent
    data object Backspace : KeyboardInputEvent
    data object Enter : KeyboardInputEvent
    data object Tab : KeyboardInputEvent
    data object Escape : KeyboardInputEvent
    data object ArrowLeft : KeyboardInputEvent
    data object ArrowRight : KeyboardInputEvent
    data object ArrowUp : KeyboardInputEvent
    data object ArrowDown : KeyboardInputEvent
    data object Home : KeyboardInputEvent
    data object End : KeyboardInputEvent
    data class CtrlShortcut(val key: Char) : KeyboardInputEvent
}

data class KeyboardTarget(
    val id: String,
    val label: String,
    val onEvent: (KeyboardInputEvent) -> Boolean,
)

fun defaultCustomSymbols(): List<String> = listOf(
    "{", "}", "(", ")", "[", "]", "<", ">", ";", ":", "=", "/", "\"", "'", "#", "_",
)

fun defaultMacros(): List<CustomMacroKey> = listOf(
    CustomMacroKey(id = "mac_println", label = "println()", text = "println()"),
    CustomMacroKey(id = "mac_log", label = "log()", text = "console.log()"),
    CustomMacroKey(id = "mac_def", label = "def ", text = "def "),
    CustomMacroKey(id = "mac_fun", label = "fun ", text = "fun "),
    CustomMacroKey(id = "mac_ret", label = "return ", text = "return "),
    CustomMacroKey(id = "mac_arrow", label = "=>", text = " => "),
)

fun defaultQwertyRows(): List<List<String>> = listOf(
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
    listOf("z", "x", "c", "v", "b", "n", "m", ".", ","),
)

fun defaultNumberRow(): List<String> = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

fun defaultSymbolPadRows(): List<List<String>> = listOf(
    listOf("{", "}", "(", ")", "[", "]", "<", ">"),
    listOf(";", ":", "=", "!", "&", "|", "?", "@"),
    listOf("+", "-", "*", "/", "\\", "%", "^", "~"),
    listOf("\"", "'", "`", "_", "#", "$", ".", ","),
)

fun snapCoordinates(
    corner: KeyboardSnapCorner,
    widthFraction: Float,
    heightFraction: Float,
): Pair<Float, Float> {
    val margin = 0.015f
    val maxX = (1f - widthFraction - margin).coerceAtLeast(0f)
    val maxY = (1f - heightFraction - margin).coerceAtLeast(0f)
    return when (corner) {
        KeyboardSnapCorner.TOP_LEFT -> margin to margin
        KeyboardSnapCorner.TOP_RIGHT -> maxX to margin
        KeyboardSnapCorner.BOTTOM_LEFT -> margin to maxY
        KeyboardSnapCorner.BOTTOM_CENTER -> ((1f - widthFraction) / 2f).coerceIn(0f, maxX) to maxY
        KeyboardSnapCorner.BOTTOM_RIGHT -> maxX to maxY
        KeyboardSnapCorner.FREE -> maxX to maxY
    }
}

/**
 * Helper to apply a FloatingDeveloperKeyboard event directly to a Compose TextFieldValue.
 */
fun applyKeyboardEventToTextField(
    current: TextFieldValue,
    event: KeyboardInputEvent,
    clipboardText: String?,
    onCopy: (String) -> Unit,
    onSubmit: (() -> Unit)? = null,
    onMoveHistoryUp: (() -> Unit)? = null,
    onMoveHistoryDown: (() -> Unit)? = null,
    onTab: (() -> Unit)? = null,
    onCtrlC: (() -> Unit)? = null,
    onCtrlL: (() -> Unit)? = null,
    onSave: (() -> Unit)? = null,
    onUndo: (() -> Unit)? = null,
    onRedo: (() -> Unit)? = null,
    multiline: Boolean = false,
): TextFieldValue {
    val text = current.text
    val start = current.selection.min.coerceIn(0, text.length)
    val end = current.selection.max.coerceIn(0, text.length)

    return when (event) {
        is KeyboardInputEvent.InsertText -> {
            val ins = event.text
            val next = text.substring(0, start) + ins + text.substring(end)
            val cursor = when (ins) {
                "println()" -> start + 8
                "console.log()" -> start + 12
                else -> start + ins.length
            }
            TextFieldValue(next, androidx.compose.ui.text.TextRange(cursor.coerceIn(0, next.length)))
        }
        KeyboardInputEvent.Backspace -> {
            if (start != end) {
                val next = text.substring(0, start) + text.substring(end)
                TextFieldValue(next, androidx.compose.ui.text.TextRange(start))
            } else if (start > 0) {
                val next = text.substring(0, start - 1) + text.substring(end)
                TextFieldValue(next, androidx.compose.ui.text.TextRange(start - 1))
            } else {
                current
            }
        }
        KeyboardInputEvent.Enter -> {
            if (multiline) {
                val next = text.substring(0, start) + "\n" + text.substring(end)
                TextFieldValue(next, androidx.compose.ui.text.TextRange(start + 1))
            } else {
                onSubmit?.invoke()
                current
            }
        }
        KeyboardInputEvent.Tab -> {
            if (onTab != null) {
                onTab()
                current
            } else {
                val indent = "    "
                val next = text.substring(0, start) + indent + text.substring(end)
                TextFieldValue(next, androidx.compose.ui.text.TextRange(start + indent.length))
            }
        }
        KeyboardInputEvent.Escape -> current
        KeyboardInputEvent.ArrowLeft -> {
            val nextPos = (if (start != end) start else start - 1).coerceIn(0, text.length)
            TextFieldValue(text, androidx.compose.ui.text.TextRange(nextPos))
        }
        KeyboardInputEvent.ArrowRight -> {
            val nextPos = (if (start != end) end else end + 1).coerceIn(0, text.length)
            TextFieldValue(text, androidx.compose.ui.text.TextRange(nextPos))
        }
        KeyboardInputEvent.ArrowUp -> {
            if (onMoveHistoryUp != null) {
                onMoveHistoryUp()
                current
            } else if (multiline) {
                moveCursorVertically(current, up = true)
            } else {
                current
            }
        }
        KeyboardInputEvent.ArrowDown -> {
            if (onMoveHistoryDown != null) {
                onMoveHistoryDown()
                current
            } else if (multiline) {
                moveCursorVertically(current, up = false)
            } else {
                current
            }
        }
        KeyboardInputEvent.Home -> {
            val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let {
                if (start == 0 || it < 0) 0 else it + 1
            }
            TextFieldValue(text, androidx.compose.ui.text.TextRange(lineStart))
        }
        KeyboardInputEvent.End -> {
            val lineEnd = text.indexOf('\n', end).let { if (it < 0) text.length else it }
            TextFieldValue(text, androidx.compose.ui.text.TextRange(lineEnd))
        }
        is KeyboardInputEvent.CtrlShortcut -> when (event.key.lowercaseChar()) {
            'c' -> {
                if (start != end) {
                    onCopy(text.substring(start, end))
                } else if (onCtrlC != null) {
                    onCtrlC()
                } else {
                    onCopy(text)
                }
                current
            }
            'x' -> {
                if (start != end) {
                    onCopy(text.substring(start, end))
                    val next = text.substring(0, start) + text.substring(end)
                    TextFieldValue(next, androidx.compose.ui.text.TextRange(start))
                } else {
                    current
                }
            }
            'v' -> {
                val clip = clipboardText.orEmpty()
                if (clip.isEmpty()) current else {
                    val next = text.substring(0, start) + clip + text.substring(end)
                    TextFieldValue(next, androidx.compose.ui.text.TextRange(start + clip.length))
                }
            }
            'a' -> TextFieldValue(text, androidx.compose.ui.text.TextRange(0, text.length))
            's' -> {
                onSave?.invoke()
                current
            }
            'z' -> {
                onUndo?.invoke()
                current
            }
            'y' -> {
                onRedo?.invoke()
                current
            }
            'l' -> {
                onCtrlL?.invoke()
                current
            }
            else -> current
        }
    }
}

private fun moveCursorVertically(current: TextFieldValue, up: Boolean): TextFieldValue {
    val text = current.text
    val cursor = current.selection.start.coerceIn(0, text.length)
    val currentLineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let {
        if (cursor == 0 || it < 0) 0 else it + 1
    }
    val col = cursor - currentLineStart
    val currentLineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }

    return if (up) {
        if (currentLineStart == 0) {
            TextFieldValue(text, androidx.compose.ui.text.TextRange(0))
        } else {
            val prevLineEnd = currentLineStart - 1
            val prevLineStart = text.lastIndexOf('\n', (prevLineEnd - 1).coerceAtLeast(0)).let {
                if (prevLineEnd == 0 || it < 0) 0 else it + 1
            }
            val target = (prevLineStart + col).coerceAtMost(prevLineEnd)
            TextFieldValue(text, androidx.compose.ui.text.TextRange(target))
        }
    } else {
        if (currentLineEnd >= text.length) {
            TextFieldValue(text, androidx.compose.ui.text.TextRange(text.length))
        } else {
            val nextLineStart = currentLineEnd + 1
            val nextLineEnd = text.indexOf('\n', nextLineStart).let { if (it < 0) text.length else it }
            val target = (nextLineStart + col).coerceAtMost(nextLineEnd)
            TextFieldValue(text, androidx.compose.ui.text.TextRange(target))
        }
    }
}
