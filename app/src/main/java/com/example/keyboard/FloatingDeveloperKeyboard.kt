package com.example.keyboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DangerRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber
import kotlin.math.roundToInt

@Composable
fun FloatingDeveloperKeyboard(
    keyboardState: KeyboardStateHolder,
    modifier: Modifier = Modifier,
) {
    val cfg = keyboardState.config
    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    var showInlineCustomizer by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false },
    ) {
        val parentWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val parentHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Default compact size: 280dp x 160dp (expands slightly when inline customizer is open)
        val desiredWDp = if (showInlineCustomizer) cfg.widthDp.coerceAtLeast(290f) else cfg.widthDp
        val desiredHDp = if (showInlineCustomizer) cfg.heightDp.coerceAtLeast(210f) else cfg.heightDp
        val panelWidthDp = desiredWDp.dp.coerceAtMost(maxWidth - 12.dp).coerceAtLeast(220.dp)
        val panelHeightDp = desiredHDp.dp.coerceAtMost(maxHeight - 12.dp).coerceAtLeast(130.dp)

        val panelWidthPx = with(density) { panelWidthDp.toPx() }
        val panelHeightPx = with(density) { panelHeightDp.toPx() }

        val maxOffsetX = (parentWidthPx - panelWidthPx).coerceAtLeast(0f)
        val maxOffsetY = (parentHeightPx - panelHeightPx).coerceAtLeast(0f)

        val currentOffsetX = (cfg.xFraction * parentWidthPx).coerceIn(0f, maxOffsetX)
        val currentOffsetY = (cfg.yFraction * parentHeightPx).coerceIn(0f, maxOffsetY)

        var liveDragX by remember(cfg.xFraction) { mutableFloatStateOf(currentOffsetX) }
        var liveDragY by remember(cfg.yFraction) { mutableFloatStateOf(currentOffsetY) }

        Surface(
            modifier = Modifier
                .offset { IntOffset(currentOffsetX.roundToInt(), currentOffsetY.roundToInt()) }
                .width(panelWidthDp)
                .height(panelHeightDp)
                .alpha(cfg.opacity)
                .focusProperties { canFocus = false }
                .testTag("floating_developer_keyboard"),
            shape = RoundedCornerShape(12.dp),
            color = SlatePanel.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            shadowElevation = 14.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Ultra-clean Top Bar: Drag Handle (⋮⋮), - / + Size, ⚙ Customize, × Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .background(SlateObsidian)
                        .pointerInput(parentWidthPx, parentHeightPx, panelWidthPx, panelHeightPx) {
                            detectDragGestures(
                                onDragStart = {
                                    liveDragX = currentOffsetX
                                    liveDragY = currentOffsetY
                                },
                                onDragEnd = {
                                    val snapMargin = with(density) { 28.dp.toPx() }
                                    val nearLeft = liveDragX <= snapMargin
                                    val nearRight = liveDragX >= maxOffsetX - snapMargin
                                    val nearTop = liveDragY <= snapMargin
                                    val nearBottom = liveDragY >= maxOffsetY - snapMargin
                                    val corner = when {
                                        nearTop && nearLeft -> KeyboardSnapCorner.TOP_LEFT
                                        nearTop && nearRight -> KeyboardSnapCorner.TOP_RIGHT
                                        nearBottom && nearLeft -> KeyboardSnapCorner.BOTTOM_LEFT
                                        nearBottom && nearRight -> KeyboardSnapCorner.BOTTOM_RIGHT
                                        else -> null
                                    }
                                    if (corner != null) {
                                        keyboardState.snapTo(corner)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    liveDragX = (liveDragX + dragAmount.x).coerceIn(0f, maxOffsetX)
                                    liveDragY = (liveDragY + dragAmount.y).coerceIn(0f, maxOffsetY)
                                    keyboardState.setPosition(
                                        xFraction = liveDragX / parentWidthPx,
                                        yFraction = liveDragY / parentHeightPx,
                                        snapCorner = KeyboardSnapCorner.FREE,
                                    )
                                },
                            )
                        }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag floating keyboard",
                        tint = TextMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (showInlineCustomizer) "Customize" else (keyboardState.activeTarget?.label ?: "Keys"),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )

                    // Instant - / + Size Buttons
                    BarIconBtn(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Shrink keyboard",
                        tint = TextPrimary,
                        onClick = { keyboardState.adjustSizeBy(-28f, -16f) },
                    )
                    BarIconBtn(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Enlarge keyboard",
                        tint = TextPrimary,
                        onClick = { keyboardState.adjustSizeBy(28f, 16f) },
                    )

                    // Toggle Simple Inline Customizer
                    BarIconBtn(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Customize keys",
                        tint = if (showInlineCustomizer) TerminalEmerald else TextSecondary,
                        highlighted = showInlineCustomizer,
                        tag = "kb_customizer_button",
                        onClick = { showInlineCustomizer = !showInlineCustomizer },
                    )

                    // Close
                    BarIconBtn(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close floating keyboard",
                        tint = DangerRose,
                        tag = "kb_close_button",
                        onClick = { keyboardState.setVisible(false) },
                    )
                }

                if (showInlineCustomizer) {
                    InlineKeyboardCustomizer(
                        keyboardState = keyboardState,
                        accent = accent,
                        onDone = { showInlineCustomizer = false },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    // Clean Mode Switcher: Mini QWERTY vs Code Symbols
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(SlateObsidian.copy(alpha = 0.65f))
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val isSymbols = cfg.layoutMode == KeyboardLayoutMode.SYMBOL_NAV_PAD
                        MiniModeTab(
                            label = "Mini QWERTY",
                            selected = !isSymbols,
                            accent = accent,
                            onClick = { keyboardState.setLayoutMode(KeyboardLayoutMode.COMPACT_QWERTY) },
                        )
                        MiniModeTab(
                            label = "Code Symbols",
                            selected = isSymbols,
                            accent = accent,
                            onClick = { keyboardState.setLayoutMode(KeyboardLayoutMode.SYMBOL_NAV_PAD) },
                        )
                    }

                    val bodyMod = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(4.dp)

                    if (cfg.layoutMode == KeyboardLayoutMode.SYMBOL_NAV_PAD) {
                        CompactSymbolsBody(keyboardState = keyboardState, accent = accent, modifier = bodyMod)
                    } else {
                        CompactMiniQwertyBody(keyboardState = keyboardState, accent = accent, modifier = bodyMod)
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineKeyboardCustomizer(
    keyboardState: KeyboardStateHolder,
    accent: Color,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfg = keyboardState.config
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var slotText by remember { mutableStateOf("") }
    var editSymbolIdx by remember { mutableStateOf<Int?>(null) }
    var symbolText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .background(SlatePanel)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. One-Tap Layout Toggle
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            val isSymbols = cfg.layoutMode == KeyboardLayoutMode.SYMBOL_NAV_PAD
            MiniModeTab(
                label = "Mini QWERTY",
                selected = !isSymbols,
                accent = accent,
                onClick = { keyboardState.setLayoutMode(KeyboardLayoutMode.COMPACT_QWERTY) },
            )
            MiniModeTab(
                label = "Code Symbols",
                selected = isSymbols,
                accent = accent,
                onClick = { keyboardState.setLayoutMode(KeyboardLayoutMode.SYMBOL_NAV_PAD) },
            )
        }

        // 2. Width, Height, Transparency Sliders
        CompactSlider("Width ${cfg.widthDp.roundToInt()}dp", cfg.widthDp, 220f..480f, accent) {
            keyboardState.setSizeDp(it, cfg.heightDp)
        }
        CompactSlider("Height ${cfg.heightDp.roundToInt()}dp", cfg.heightDp, 130f..280f, accent) {
            keyboardState.setSizeDp(cfg.widthDp, it)
        }
        CompactSlider("Opacity ${(cfg.opacity * 100).roundToInt()}%", cfg.opacity, 0.40f..1.0f, accent) {
            keyboardState.setOpacity(it)
        }

        // 3. Tap any Symbol / Shortcut Key to change it
        Text(
            text = "Tap any key to edit (e.g. Tab, { }, ;, .com):",
            fontSize = 9.5.sp,
            color = TextMuted,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            cfg.customSymbolRow.forEachIndexed { idx, sym ->
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (editSymbolIdx == idx) accent.copy(alpha = 0.28f) else SlateSurface)
                        .border(1.dp, if (editSymbolIdx == idx) accent else SlateBorder, RoundedCornerShape(5.dp))
                        .clickable {
                            editSymbolIdx = idx
                            symbolText = sym
                            selectedSlot = null
                        }
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(sym, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextPrimary)
                }
            }
        }

        if (editSymbolIdx != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = symbolText,
                    onValueChange = { symbolText = it },
                    singleLine = true,
                    placeholder = { Text("New key or .com", fontSize = 10.sp) },
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = SlateBorder),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .clickable {
                            editSymbolIdx?.let { keyboardState.updateSymbolAt(it, symbolText) }
                            editSymbolIdx = null
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Save", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SlateObsidian)
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Tab", "{ }", "( )", ";", ".com", "=>", "println()").forEach { preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(TerminalEmerald.copy(alpha = 0.16f))
                            .clickable {
                                editSymbolIdx?.let { keyboardState.updateSymbolAt(it, preset) }
                                editSymbolIdx = null
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        Text(preset, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = TerminalEmerald)
                    }
                }
            }
        }

        // 4. Tap any QWERTY key to remap
        defaultQwertyRows().first().let { topRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                topRow.forEachIndexed { colIdx, defaultChar ->
                    val slotKey = "qwerty_0_$colIdx"
                    val shown = cfg.customRowOverrides[slotKey] ?: defaultChar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selectedSlot == slotKey) accent.copy(alpha = 0.25f) else SlateSurface)
                            .border(0.75.dp, if (selectedSlot == slotKey) accent else SlateBorder, RoundedCornerShape(4.dp))
                            .clickable {
                                selectedSlot = slotKey
                                slotText = shown
                                editSymbolIdx = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(shown, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = TextPrimary)
                    }
                }
            }
        }

        if (selectedSlot != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = slotText,
                    onValueChange = { slotText = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = SlateBorder),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .clickable {
                            selectedSlot?.let { keyboardState.setRowKeyOverride(it, slotText) }
                            selectedSlot = null
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Set", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SlateObsidian)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Reset",
                fontSize = 10.sp,
                color = DangerRose,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { keyboardState.resetDefaults() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent)
                    .clickable(onClick = onDone)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text("Done", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SlateObsidian)
            }
        }
    }
}

@Composable
private fun CompactMiniQwertyBody(
    keyboardState: KeyboardStateHolder,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val cfg = keyboardState.config
    val gap = cfg.keySpacingDp.dp
    val rows = remember { defaultQwertyRows() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        // Slim Symbol / Shortcut Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.88f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            cfg.customSymbolRow.forEach { sym ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(SlateSurfaceElevated)
                        .border(0.75.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                        .clickable {
                            when (sym) {
                                "Tab" -> keyboardState.dispatch(KeyboardInputEvent.Tab)
                                else -> keyboardState.pressTextKey(sym)
                            }
                        }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(sym, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = accent)
                }
            }
        }

        rows.forEachIndexed { rIdx, rowKeys ->
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                if (rIdx == 2) {
                    KeyCap("⇧", 1.2f, accent, keyboardState.isShiftOn || keyboardState.isCapsLockOn) {
                        keyboardState.toggleShift()
                    }
                }
                rowKeys.forEachIndexed { cIdx, ch ->
                    val label = keyboardState.resolveKeyLabel("qwerty_${rIdx}_$cIdx", ch)
                    KeyCap(label, 1f, accent) { keyboardState.pressTextKey(label) }
                }
                if (rIdx == 2) {
                    IconKeyCap(Icons.AutoMirrored.Rounded.Backspace, "Backspace", 1.25f, DangerRose) {
                        keyboardState.dispatch(KeyboardInputEvent.Backspace)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().weight(0.95f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            KeyCap("Tab", 0.95f, TerminalEmerald) { keyboardState.dispatch(KeyboardInputEvent.Tab) }
            KeyCap("Ctrl", 0.95f, UbuntuAmber, keyboardState.isCtrlOn) { keyboardState.isCtrlOn = !keyboardState.isCtrlOn }
            KeyCap("Space", 2.4f, accent) { keyboardState.pressTextKey(" ") }
            KeyCap(".com", 1.05f, accent) { keyboardState.pressTextKey(".com") }
            IconKeyCap(Icons.AutoMirrored.Rounded.KeyboardReturn, "Enter", 1.2f, SlateObsidian, accent) {
                keyboardState.dispatch(KeyboardInputEvent.Enter)
            }
        }
    }
}

@Composable
private fun CompactSymbolsBody(
    keyboardState: KeyboardStateHolder,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val gap = keyboardState.config.keySpacingDp.dp
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf("{", "}", "(", ")", "[", "]", "<", ">").forEach { sym ->
                KeyCap(sym, 1f, accent) { keyboardState.pressTextKey(sym) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf(";", ":", "=", "!", "&", "|", "/", "\"").forEach { sym ->
                KeyCap(sym, 1f, accent) { keyboardState.pressTextKey(sym) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf("'", "_", "#", "$", "+", "-", "*", ".com").forEach { sym ->
                KeyCap(sym, 1f, accent) { keyboardState.pressTextKey(sym) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            KeyCap("Tab", 1f, TerminalEmerald) { keyboardState.dispatch(KeyboardInputEvent.Tab) }
            IconKeyCap(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Left", 0.8f, accent) {
                keyboardState.dispatch(KeyboardInputEvent.ArrowLeft)
            }
            IconKeyCap(Icons.Rounded.KeyboardArrowUp, "Up", 0.8f, accent) {
                keyboardState.dispatch(KeyboardInputEvent.ArrowUp)
            }
            IconKeyCap(Icons.Rounded.KeyboardArrowDown, "Down", 0.8f, accent) {
                keyboardState.dispatch(KeyboardInputEvent.ArrowDown)
            }
            IconKeyCap(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Right", 0.8f, accent) {
                keyboardState.dispatch(KeyboardInputEvent.ArrowRight)
            }
            KeyCap("^C", 0.85f, DangerRose) { keyboardState.dispatch(KeyboardInputEvent.CtrlShortcut('c')) }
            KeyCap("^V", 0.85f, accent) { keyboardState.dispatch(KeyboardInputEvent.CtrlShortcut('v')) }
            IconKeyCap(Icons.AutoMirrored.Rounded.Backspace, "Backspace", 0.9f, DangerRose) {
                keyboardState.dispatch(KeyboardInputEvent.Backspace)
            }
            IconKeyCap(Icons.AutoMirrored.Rounded.KeyboardReturn, "Enter", 1f, SlateObsidian, accent) {
                keyboardState.dispatch(KeyboardInputEvent.Enter)
            }
        }
    }
}

@Composable
private fun RowScope.MiniModeTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else SlateSurface.copy(alpha = 0.6f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) accent else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun BarIconBtn(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    highlighted: Boolean = false,
    tag: String? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (highlighted) tint.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun CompactSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = TextSecondary,
            modifier = Modifier.width(82.dp),
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SlateBorder,
            ),
            modifier = Modifier
                .weight(1f)
                .height(20.dp),
        )
    }
}

@Composable
private fun RowScope.KeyCap(
    label: String,
    weight: Float,
    accent: Color,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .focusProperties { canFocus = false }
            .clip(RoundedCornerShape(5.dp))
            .background(if (isActive) accent.copy(alpha = 0.28f) else SlateSurface)
            .border(
                width = 0.75.dp,
                color = if (isActive) accent else SlateBorder.copy(alpha = 0.55f),
                shape = RoundedCornerShape(5.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = if (label.length > 2) 8.5.sp else 10.sp,
            fontWeight = if (isActive || label.length > 1) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) accent else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun RowScope.IconKeyCap(
    icon: ImageVector,
    contentDescription: String,
    weight: Float,
    tint: Color,
    containerColor: Color = SlateSurfaceElevated,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .focusProperties { canFocus = false }
            .clip(RoundedCornerShape(5.dp))
            .background(containerColor)
            .border(0.75.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
    }
}
