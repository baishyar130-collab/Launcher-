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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false },
    ) {
        val parentWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val parentHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val isPortrait = maxWidth < maxHeight

        // On narrow portrait screens, gently widen so keys remain ergonomic while still compact
        val effectiveWFraction = if (isPortrait) cfg.widthFraction.coerceAtLeast(0.84f) else cfg.widthFraction
        val effectiveHFraction = if (isPortrait) cfg.heightFraction.coerceAtMost(0.46f) else cfg.heightFraction

        val panelWidthPx = (parentWidthPx * effectiveWFraction).coerceIn(
            with(density) { 260.dp.toPx() }.coerceAtMost(parentWidthPx * 0.96f),
            parentWidthPx * 0.96f,
        )
        val panelHeightPx = (parentHeightPx * effectiveHFraction).coerceIn(
            with(density) { 188.dp.toPx() }.coerceAtMost(parentHeightPx * 0.80f),
            parentHeightPx * 0.80f,
        )

        val maxOffsetX = (parentWidthPx - panelWidthPx).coerceAtLeast(0f)
        val maxOffsetY = (parentHeightPx - panelHeightPx).coerceAtLeast(0f)

        val currentOffsetX = (cfg.xFraction * parentWidthPx).coerceIn(0f, maxOffsetX)
        val currentOffsetY = (cfg.yFraction * parentHeightPx).coerceIn(0f, maxOffsetY)

        val panelWidthDp = with(density) { panelWidthPx.toDp() }
        val panelHeightDp = with(density) { panelHeightPx.toDp() }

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
            shape = RoundedCornerShape(14.dp),
            color = SlatePanel.copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            shadowElevation = 18.dp,
            tonalElevation = 10.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Top Drag Handle & Control Bar (opacity slider, snap, gear, hide)
                    KeyboardHeaderBar(
                        targetLabel = keyboardState.activeTarget?.label ?: "DEV",
                        opacity = cfg.opacity,
                        snapCorner = cfg.snapCorner,
                        accent = accent,
                        onDragStart = {
                            liveDragX = currentOffsetX
                            liveDragY = currentOffsetY
                        },
                        onDragDelta = { dx, dy ->
                            liveDragX = (liveDragX + dx).coerceIn(0f, maxOffsetX)
                            liveDragY = (liveDragY + dy).coerceIn(0f, maxOffsetY)
                            keyboardState.setPosition(
                                xFraction = liveDragX / parentWidthPx,
                                yFraction = liveDragY / parentHeightPx,
                                snapCorner = KeyboardSnapCorner.FREE,
                            )
                        },
                        onDragEnd = {
                            val snapThreshold = with(density) { 26.dp.toPx() }
                            val nearLeft = liveDragX <= snapThreshold
                            val nearRight = liveDragX >= maxOffsetX - snapThreshold
                            val nearTop = liveDragY <= snapThreshold
                            val nearBottom = liveDragY >= maxOffsetY - snapThreshold
                            val centerX = kotlin.math.abs(liveDragX - maxOffsetX / 2f) <= snapThreshold

                            val snapped = when {
                                nearTop && nearLeft -> KeyboardSnapCorner.TOP_LEFT
                                nearTop && nearRight -> KeyboardSnapCorner.TOP_RIGHT
                                nearBottom && nearLeft -> KeyboardSnapCorner.BOTTOM_LEFT
                                nearBottom && nearRight -> KeyboardSnapCorner.BOTTOM_RIGHT
                                nearBottom && centerX -> KeyboardSnapCorner.BOTTOM_CENTER
                                else -> null
                            }
                            if (snapped != null) {
                                keyboardState.snapTo(snapped)
                            }
                        },
                        onOpacityChange = { keyboardState.setOpacity(it) },
                        onCycleSnap = {
                            val order = listOf(
                                KeyboardSnapCorner.BOTTOM_RIGHT,
                                KeyboardSnapCorner.BOTTOM_CENTER,
                                KeyboardSnapCorner.BOTTOM_LEFT,
                                KeyboardSnapCorner.TOP_LEFT,
                                KeyboardSnapCorner.TOP_RIGHT,
                            )
                            val nextIdx = (order.indexOf(cfg.snapCorner) + 1) % order.size
                            keyboardState.snapTo(order[nextIdx])
                        },
                        onOpenCustomizer = { keyboardState.isCustomizerOpen = true },
                        onHide = { keyboardState.setVisible(false) },
                    )

                    // 2. Quick Layout Tabs + Editable Macro Strip
                    KeyboardMacroAndLayoutBar(
                        activeMode = cfg.layoutMode,
                        macros = cfg.macros,
                        accent = accent,
                        keySpacingDp = cfg.keySpacingDp,
                        fontScale = cfg.keyFontScale,
                        onSelectMode = { keyboardState.setLayoutMode(it) },
                        onMacroClick = { keyboardState.dispatch(KeyboardInputEvent.InsertText(it.text)) },
                    )

                    // 3. Active Keyboard Body (scaled proportionally to current panel size)
                    val bodyModifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            start = 6.dp,
                            end = 6.dp,
                            top = 3.dp,
                            bottom = 8.dp,
                        )
                    when (cfg.layoutMode) {
                        KeyboardLayoutMode.COMPACT_QWERTY -> CompactQwertyBody(
                            keyboardState = keyboardState,
                            accent = accent,
                            modifier = bodyModifier,
                        )
                        KeyboardLayoutMode.ONE_HANDED_MINI -> OneHandedMiniBody(
                            keyboardState = keyboardState,
                            accent = accent,
                            modifier = bodyModifier,
                        )
                        KeyboardLayoutMode.SYMBOL_NAV_PAD -> SymbolNavPadBody(
                            keyboardState = keyboardState,
                            accent = accent,
                            modifier = bodyModifier,
                        )
                    }
                }

                // Bottom-Right Corner Resize Handle (scales width + height smoothly)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .pointerInput(parentWidthPx, parentHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextW = keyboardState.config.widthFraction + (dragAmount.x / parentWidthPx)
                                val nextH = keyboardState.config.heightFraction + (dragAmount.y / parentHeightPx)
                                keyboardState.setSize(nextW, nextH, anchorRight = false)
                            }
                        }
                        .semantics { contentDescription = "Resize keyboard corner" }
                        .testTag("kb_resize_corner_br"),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.85f),
                        modifier = Modifier
                            .padding(3.dp)
                            .size(13.dp),
                    )
                }

                // Bottom-Left Corner Resize Handle (scales width leftwards + height)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(24.dp)
                        .pointerInput(parentWidthPx, parentHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextW = keyboardState.config.widthFraction - (dragAmount.x / parentWidthPx)
                                val nextH = keyboardState.config.heightFraction + (dragAmount.y / parentHeightPx)
                                keyboardState.setSize(nextW, nextH, anchorRight = true)
                            }
                        }
                        .semantics { contentDescription = "Resize keyboard left corner" },
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SlateBorder.copy(alpha = 0.9f)),
                    )
                }

                // Right Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(10.dp)
                        .fillMaxHeight(0.55f)
                        .pointerInput(parentWidthPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextW = keyboardState.config.widthFraction + (dragAmount.x / parentWidthPx)
                                keyboardState.setSize(nextW, keyboardState.config.heightFraction, anchorRight = false)
                            }
                        },
                )

                // Left Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(10.dp)
                        .fillMaxHeight(0.55f)
                        .pointerInput(parentWidthPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextW = keyboardState.config.widthFraction - (dragAmount.x / parentWidthPx)
                                keyboardState.setSize(nextW, keyboardState.config.heightFraction, anchorRight = true)
                            }
                        },
                )

                // Bottom Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .height(9.dp)
                        .fillMaxWidth(0.5f)
                        .pointerInput(parentHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextH = keyboardState.config.heightFraction + (dragAmount.y / parentHeightPx)
                                keyboardState.setSize(keyboardState.config.widthFraction, nextH, anchorRight = false)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SlateBorder.copy(alpha = 0.85f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardHeaderBar(
    targetLabel: String,
    opacity: Float,
    snapCorner: KeyboardSnapCorner,
    accent: Color,
    onDragStart: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCycleSnap: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onHide: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(SlateObsidian.copy(alpha = 0.94f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    },
                )
            }
            .padding(start = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = "Drag keyboard",
            tint = TextMuted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(
                text = targetLabel,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Direct Opacity Slider (40% - 100%)
        Text(
            text = "${(opacity * 100).roundToInt()}%",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = TextMuted,
            ),
        )
        Slider(
            value = opacity,
            onValueChange = onOpacityChange,
            valueRange = 0.40f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SlateBorder,
            ),
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .padding(horizontal = 2.dp)
                .testTag("kb_opacity_slider"),
        )

        // Snap Corner Quick Button
        HeaderMiniAction(
            label = snapCorner.shortLabel,
            icon = Icons.Rounded.PushPin,
            tint = if (snapCorner == KeyboardSnapCorner.FREE) TextMuted else accent,
            contentDescription = "Snap keyboard corner",
            onClick = onCycleSnap,
        )

        // Gear Customizer Button
        HeaderMiniIconButton(
            icon = Icons.Rounded.Settings,
            tint = TextPrimary,
            contentDescription = "Customize floating keyboard",
            tag = "kb_customizer_button",
            onClick = onOpenCustomizer,
        )

        // Hide Keyboard Button
        HeaderMiniIconButton(
            icon = Icons.Rounded.Close,
            tint = TextSecondary,
            contentDescription = "Hide floating keyboard",
            tag = "kb_close_button",
            onClick = onHide,
        )
    }
}

@Composable
private fun HeaderMiniAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(SlateSurface.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(11.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
            ),
        )
    }
}

@Composable
private fun HeaderMiniIconButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun KeyboardMacroAndLayoutBar(
    activeMode: KeyboardLayoutMode,
    macros: List<CustomMacroKey>,
    accent: Color,
    keySpacingDp: Float,
    fontScale: Float,
    onSelectMode: (KeyboardLayoutMode) -> Unit,
    onMacroClick: (CustomMacroKey) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(SlateObsidian.copy(alpha = 0.72f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(keySpacingDp.dp),
    ) {
        KeyboardLayoutMode.entries.forEach { mode ->
            val selected = mode == activeMode
            Box(
                modifier = Modifier
                    .height(21.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (selected) accent.copy(alpha = 0.24f) else SlateSurface.copy(alpha = 0.65f))
                    .border(
                        1.dp,
                        if (selected) accent.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.45f),
                        RoundedCornerShape(5.dp),
                    )
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mode.shortLabel,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (9f * fontScale).sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) accent else TextSecondary,
                    ),
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(SlateBorder.copy(alpha = 0.6f)),
        )

        macros.forEach { macro ->
            Box(
                modifier = Modifier
                    .height(21.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(TerminalEmerald.copy(alpha = 0.14f))
                    .border(1.dp, TerminalEmerald.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                    .clickable { onMacroClick(macro) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = macro.label,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (9f * fontScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TerminalEmerald,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CompactQwertyBody(
    keyboardState: KeyboardStateHolder,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val cfg = keyboardState.config
    val gap = cfg.keySpacingDp.dp
    val fs = cfg.keyFontScale
    val rows = remember { defaultQwertyRows() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Custom Symbol Row (horizontally scrollable so unlimited symbols fit compactly)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.92f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cfg.customSymbolRow.forEach { sym ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width((28f * fs).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SlateSurfaceElevated.copy(alpha = 0.85f))
                        .border(1.dp, SlateBorder.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .clickable { keyboardState.pressTextKey(sym) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = sym,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (11f * fs).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                        ),
                    )
                }
            }
        }

        // 3 Compact QWERTY Rows
        rows.forEachIndexed { rowIdx, rowKeys ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                if (rowIdx == 2) {
                    KeyCap(
                        label = if (keyboardState.isCapsLockOn) "CAPS" else "⇧",
                        weight = 1.25f,
                        isActive = keyboardState.isShiftOn || keyboardState.isCapsLockOn,
                        accent = accent,
                        fontScale = fs,
                        onClick = { keyboardState.toggleShift() },
                    )
                }
                rowKeys.forEachIndexed { colIdx, defaultKey ->
                    val slotKey = "qwerty_${rowIdx}_$colIdx"
                    val label = keyboardState.resolveKeyLabel(slotKey, defaultKey)
                    KeyCap(
                        label = label,
                        weight = 1f,
                        accent = accent,
                        fontScale = fs,
                        onClick = { keyboardState.pressTextKey(label) },
                    )
                }
                if (rowIdx == 2) {
                    IconKeyCap(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        weight = 1.35f,
                        tint = DangerRose,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.Backspace) },
                    )
                }
            }
        }

        // Bottom Modifier + Space + Arrows + Enter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.02f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            KeyCap(
                label = "Ctrl",
                weight = 1.15f,
                isActive = keyboardState.isCtrlOn,
                accent = UbuntuAmber,
                fontScale = fs,
                onClick = { keyboardState.isCtrlOn = !keyboardState.isCtrlOn },
            )
            KeyCap(
                label = "Tab",
                weight = 0.95f,
                accent = TerminalEmerald,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Tab) },
            )
            KeyCap(
                label = "Space",
                weight = 2.6f,
                accent = accent,
                fontScale = fs,
                onClick = { keyboardState.pressTextKey(" ") },
            )
            IconKeyCap(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Left Arrow",
                weight = 0.85f,
                tint = TextPrimary,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.ArrowLeft) },
            )
            IconKeyCap(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Right Arrow",
                weight = 0.85f,
                tint = TextPrimary,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.ArrowRight) },
            )
            IconKeyCap(
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                contentDescription = "Enter",
                weight = 1.35f,
                tint = SlateObsidian,
                containerColor = accent,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Enter) },
            )
        }
    }
}

@Composable
private fun OneHandedMiniBody(
    keyboardState: KeyboardStateHolder,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val cfg = keyboardState.config
    val gap = cfg.keySpacingDp.dp
    val fs = cfg.keyFontScale

    val gridRows = when (keyboardState.miniLayerIndex) {
        1 -> listOf(
            listOf("1", "2", "3", "+", "-"),
            listOf("4", "5", "6", "*", "/"),
            listOf("7", "8", "9", "=", "%"),
            listOf("0", ".", ",", "_", ";"),
        )
        2 -> listOf(
            listOf("{", "}", "(", ")", "["),
            listOf("]", "<", ">", ":", ";"),
            listOf("\"", "'", "`", "#", "$"),
            listOf("!", "&", "|", "?", "\\"),
        )
        else -> listOf(
            listOf("a", "b", "c", "d", "e", "f", "g"),
            listOf("h", "i", "j", "k", "l", "m", "n"),
            listOf("o", "p", "q", "r", "s", "t", "u"),
            listOf("v", "w", "x", "y", "z", ".", ","),
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Layer Toggle + Quick Nav Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf("ABC" to 0, "123" to 1, "SYM" to 2).forEach { (label, idx) ->
                KeyCap(
                    label = label,
                    weight = 1f,
                    isActive = keyboardState.miniLayerIndex == idx,
                    accent = accent,
                    fontScale = fs,
                    onClick = { keyboardState.miniLayerIndex = idx },
                )
            }
            KeyCap(
                label = "⇧",
                weight = 0.85f,
                isActive = keyboardState.isShiftOn || keyboardState.isCapsLockOn,
                accent = UbuntuAmber,
                fontScale = fs,
                onClick = { keyboardState.toggleShift() },
            )
            KeyCap(
                label = "Ctrl",
                weight = 0.95f,
                isActive = keyboardState.isCtrlOn,
                accent = UbuntuAmber,
                fontScale = fs,
                onClick = { keyboardState.isCtrlOn = !keyboardState.isCtrlOn },
            )
        }

        gridRows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                row.forEach { ch ->
                    val display = if ((keyboardState.isShiftOn || keyboardState.isCapsLockOn) && ch.length == 1 && ch[0].isLetter()) {
                        ch.uppercase()
                    } else {
                        ch
                    }
                    KeyCap(
                        label = display,
                        weight = 1f,
                        accent = accent,
                        fontScale = fs,
                        onClick = { keyboardState.pressTextKey(display) },
                    )
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            KeyCap(
                label = "Tab",
                weight = 1f,
                accent = TerminalEmerald,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Tab) },
            )
            KeyCap(
                label = "Space",
                weight = 2f,
                accent = accent,
                fontScale = fs,
                onClick = { keyboardState.pressTextKey(" ") },
            )
            IconKeyCap(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                weight = 1f,
                tint = DangerRose,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Backspace) },
            )
            IconKeyCap(
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                contentDescription = "Enter",
                weight = 1.1f,
                tint = SlateObsidian,
                containerColor = accent,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Enter) },
            )
        }
    }
}

@Composable
private fun SymbolNavPadBody(
    keyboardState: KeyboardStateHolder,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val cfg = keyboardState.config
    val gap = cfg.keySpacingDp.dp
    val fs = cfg.keyFontScale
    val symRows = remember { defaultSymbolPadRows() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: Action / Shortcut Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            KeyCap(
                label = "Esc",
                weight = 1f,
                accent = UbuntuAmber,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Escape) },
            )
            KeyCap(
                label = "Tab",
                weight = 1f,
                accent = TerminalEmerald,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.Tab) },
            )
            KeyCap(
                label = "Ctrl",
                weight = 1f,
                isActive = keyboardState.isCtrlOn,
                accent = UbuntuAmber,
                fontScale = fs,
                onClick = { keyboardState.isCtrlOn = !keyboardState.isCtrlOn },
            )
            KeyCap(
                label = "Alt",
                weight = 1f,
                isActive = keyboardState.isAltOn,
                accent = UbuntuAmber,
                fontScale = fs,
                onClick = { keyboardState.isAltOn = !keyboardState.isAltOn },
            )
            KeyCap(
                label = "^C",
                weight = 0.9f,
                accent = DangerRose,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.CtrlShortcut('c')) },
            )
            KeyCap(
                label = "^V",
                weight = 0.9f,
                accent = accent,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.CtrlShortcut('v')) },
            )
            KeyCap(
                label = "^S",
                weight = 0.9f,
                accent = TerminalEmerald,
                fontScale = fs,
                onClick = { keyboardState.dispatch(KeyboardInputEvent.CtrlShortcut('s')) },
            )
        }

        // Symbol Matrix + Right Navigation D-Pad
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(3.6f),
            horizontalArrangement = Arrangement.spacedBy(gap + 2.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(3.2f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                symRows.take(3).forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        row.take(6).forEachIndexed { cIdx, ch ->
                            val slotKey = "sym_${rIdx}_$cIdx"
                            val label = keyboardState.resolveKeyLabel(slotKey, ch)
                            KeyCap(
                                label = label,
                                weight = 1f,
                                accent = accent,
                                fontScale = fs,
                                onClick = { keyboardState.pressTextKey(label) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    listOf("\"", "'", "->", "=>", "_", "#").forEach { tok ->
                        KeyCap(
                            label = tok,
                            weight = 1f,
                            accent = accent,
                            fontScale = fs,
                            onClick = { keyboardState.pressTextKey(tok) },
                        )
                    }
                }
            }

            // Navigation D-Pad Column
            Column(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    KeyCap(
                        label = "Home",
                        weight = 1f,
                        accent = TextSecondary,
                        fontScale = fs * 0.85f,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.Home) },
                    )
                    KeyCap(
                        label = "End",
                        weight = 1f,
                        accent = TextSecondary,
                        fontScale = fs * 0.85f,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.End) },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))
                    IconKeyCap(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Arrow Up",
                        weight = 1f,
                        tint = accent,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.ArrowUp) },
                    )
                    Spacer(modifier = Modifier.weight(0.5f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    IconKeyCap(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Arrow Left",
                        weight = 1f,
                        tint = accent,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.ArrowLeft) },
                    )
                    IconKeyCap(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Arrow Down",
                        weight = 1f,
                        tint = accent,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.ArrowDown) },
                    )
                    IconKeyCap(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Arrow Right",
                        weight = 1f,
                        tint = accent,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.ArrowRight) },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    IconKeyCap(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        weight = 1f,
                        tint = DangerRose,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.Backspace) },
                    )
                    IconKeyCap(
                        icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Enter",
                        weight = 1f,
                        tint = SlateObsidian,
                        containerColor = accent,
                        onClick = { keyboardState.dispatch(KeyboardInputEvent.Enter) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.KeyCap(
    label: String,
    weight: Float,
    accent: Color,
    fontScale: Float,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .focusProperties { canFocus = false }
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) accent.copy(alpha = 0.28f) else SlateSurface.copy(alpha = 0.92f))
            .border(
                width = 1.dp,
                color = if (isActive) accent.copy(alpha = 0.85f) else SlateBorder.copy(alpha = 0.55f),
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = (11f * fontScale).sp,
                fontWeight = if (isActive || label.length > 1) FontWeight.Bold else FontWeight.Medium,
                color = if (isActive) accent else TextPrimary,
            ),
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
    containerColor: Color = SlateSurfaceElevated.copy(alpha = 0.9f),
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .focusProperties { canFocus = false }
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .border(1.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}
