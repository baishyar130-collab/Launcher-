package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.DesktopWindow
import com.example.model.WindowSnapMode
import com.example.ui.theme.DangerRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateChrome
import com.example.ui.theme.SlateChromeUnfocused
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isFocused: Boolean,
    isVisible: Boolean = true,
    isZenMode: Boolean = false,
    isBorderless: Boolean = false,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onSnapLeft: () -> Unit,
    onSnapRight: () -> Unit,
    onToggleMaximize: () -> Unit,
    onToggleZen: () -> Unit = {},
    onClose: () -> Unit,
    onMoveBy: (Float, Float) -> Unit,
    onResizeBy: (Float, Float) -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    val cornerRadius = if (isZenMode || window.snapMode == WindowSnapMode.MAXIMIZED) 0.dp else 10.dp
    val borderColor = if (isFocused) accent.copy(alpha = 0.52f) else SlateBorder.copy(alpha = 0.7f)
    val chromeColor = if (isFocused) SlateChrome else SlateChromeUnfocused

    val xPx = when {
        !isVisible -> -10_000
        isZenMode -> 0
        else -> with(density) { window.xDp.dp.roundToPx() }
    }
    val yPx = when {
        !isVisible -> -10_000
        isZenMode -> 0
        else -> with(density) { window.yDp.dp.roundToPx() }
    }

    Surface(
        modifier = Modifier
            .zIndex(if (isVisible) window.zIndex.toFloat() else -100f)
            .then(
                if (isZenMode) {
                    Modifier
                        .offset { IntOffset(if (isVisible) 0 else -10_000, if (isVisible) 0 else -10_000) }
                        .fillMaxSize()
                } else {
                    Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(width = window.widthDp.dp, height = window.heightDp.dp)
                },
            )
            .graphicsLayer { alpha = if (isVisible) 1f else 0f }
            .focusProperties { canFocus = isVisible }
            .then(
                if (isVisible) {
                    Modifier
                        .pointerInput(window.id) {
                            detectTapGestures(onPress = {
                                onFocus()
                                tryAwaitRelease()
                            })
                        }
                        .testTag("window_${window.appId.name.lowercase()}")
                } else {
                    Modifier.clearAndSetSemantics {}
                },
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = SlatePanel.copy(alpha = 0.97f),
        shadowElevation = if (!isVisible || isZenMode) 0.dp else if (isFocused) 14.dp else 6.dp,
        border = if (isZenMode) null else BorderStroke(if (isFocused) 1.dp else 0.75.dp, borderColor),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Ultra-slim 26dp Window Title Bar (Zen, -, □, ×) — hidden in Zen or Borderless Web-App mode
                if (!isZenMode && !isBorderless) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .background(chromeColor)
                            .pointerInput(window.id) {
                                detectTapGestures(
                                    onTap = { onFocus() },
                                    onDoubleTap = { onToggleMaximize() },
                                )
                            }
                            .pointerInput(window.id) {
                                detectDragGestures(
                                    onDragStart = { onFocus() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onMoveBy(
                                            with(density) { dragAmount.x.toDp().value },
                                            with(density) { dragAmount.y.toDp().value },
                                        )
                                    },
                                )
                            }
                            .padding(start = 8.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BuiltInAppIconBadge(
                            appId = window.appId,
                            size = 15.dp,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = window.title,
                            fontFamily = if (window.appId.name == "TERMINAL") JetBrainsMonoFontFamily else null,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isFocused) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        SlimWindowButton(
                            icon = Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen Zen mode",
                            testTag = "win_zen_${window.appId.name.lowercase()}",
                            tint = accent,
                            onClick = onToggleZen,
                        )
                        SlimWindowButton(
                            icon = Icons.Rounded.HorizontalRule,
                            contentDescription = stringResource(R.string.cd_window_minimize),
                            testTag = "win_min_${window.appId.name.lowercase()}",
                            onClick = onMinimize,
                        )
                        SlimWindowButton(
                            icon = if (window.snapMode == WindowSnapMode.MAXIMIZED) {
                                Icons.Rounded.FilterNone
                            } else {
                                Icons.Rounded.CropSquare
                            },
                            contentDescription = stringResource(R.string.cd_window_maximize),
                            testTag = "win_max_${window.appId.name.lowercase()}",
                            onClick = onToggleMaximize,
                        )
                        SlimWindowButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_window_close),
                            testTag = "win_close_${window.appId.name.lowercase()}",
                            tint = DangerRose,
                            onClick = onClose,
                        )
                    }

                    HorizontalDivider(color = borderColor.copy(alpha = 0.45f), thickness = 0.75.dp)
                }

                // App Content Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    content()
                }
            }

            // Bottom-Right subtle drag-to-resize grip (floating visible windows only)
            if (isVisible && !isZenMode && window.snapMode != WindowSnapMode.MAXIMIZED) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onResizeBy(
                                        with(density) { dragAmount.x.toDp().value },
                                        with(density) { dragAmount.y.toDp().value },
                                    )
                                },
                            )
                        }
                        .testTag("win_resize_${window.appId.name.lowercase()}"),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Canvas(
                        modifier = Modifier
                            .padding(3.dp)
                            .size(10.dp),
                    ) {
                        val color = if (isFocused) accent.copy(alpha = 0.7f) else TextMuted.copy(alpha = 0.45f)
                        drawLine(
                            color = color,
                            start = Offset(size.width * 0.25f, size.height),
                            end = Offset(size.width, size.height * 0.25f),
                            strokeWidth = 1.8f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = color,
                            start = Offset(size.width * 0.65f, size.height),
                            end = Offset(size.width, size.height * 0.65f),
                            strokeWidth = 1.8f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlimWindowButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    tint: Color = TextSecondary,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 28.dp, height = 24.dp)
            .clip(RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
    }
}
