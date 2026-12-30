package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.DesktopWindow
import com.example.model.WindowSnapMode
import com.example.ui.theme.DangerRose
import com.example.ui.theme.DangerRoseHover
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateChrome
import com.example.ui.theme.SlateChromeUnfocused
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onSnapLeft: () -> Unit,
    onSnapRight: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onMoveBy: (Float, Float) -> Unit,
    onResizeBy: (Float, Float) -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val cornerRadius = if (window.snapMode == WindowSnapMode.MAXIMIZED) 0.dp else 12.dp
    val borderColor = if (isFocused) ElectricSky.copy(alpha = 0.58f) else SlateBorder.copy(alpha = 0.8f)
    val chromeColor = if (isFocused) SlateChrome else SlateChromeUnfocused

    val xPx = with(density) { window.xDp.dp.roundToPx() }
    val yPx = with(density) { window.yDp.dp.roundToPx() }

    Surface(
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset { IntOffset(xPx, yPx) }
            .size(width = window.widthDp.dp, height = window.heightDp.dp)
            .pointerInput(window.id) {
                detectTapGestures(onPress = {
                    onFocus()
                    tryAwaitRelease()
                })
            }
            .testTag("window_${window.appId.name.lowercase()}"),
        shape = RoundedCornerShape(cornerRadius),
        color = SlatePanel.copy(alpha = 0.96f),
        shadowElevation = if (isFocused) 18.dp else 8.dp,
        tonalElevation = if (isFocused) 6.dp else 2.dp,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Linux-style Title Bar with touch-friendly drag, double-tap maximize, and 48dp buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BuiltInAppIconBadge(
                        appId = window.appId,
                        size = 24.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = if (window.appId.name == "TERMINAL") JetBrainsMonoFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isFocused) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (window.snapMode != WindowSnapMode.FLOATING) {
                        Box(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ElectricSky.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = when (window.snapMode) {
                                    WindowSnapMode.SPLIT_LEFT -> "L"
                                    WindowSnapMode.SPLIT_RIGHT -> "R"
                                    WindowSnapMode.MAXIMIZED -> "MAX"
                                    WindowSnapMode.FLOATING -> ""
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricSky,
                            )
                        }
                    }

                    // Window control buttons (48dp touch target each, crisp 16-17dp icons)
                    WindowControlButton(
                        icon = Icons.Rounded.HorizontalRule,
                        contentDescription = stringResource(R.string.cd_window_minimize),
                        testTag = "win_min_${window.appId.name.lowercase()}",
                        onClick = onMinimize,
                    )
                    if (window.widthDp >= 420f) {
                        WindowControlButton(
                            icon = Icons.Rounded.ViewSidebar,
                            contentDescription = stringResource(R.string.cd_window_split_left),
                            testTag = "win_left_${window.appId.name.lowercase()}",
                            active = window.snapMode == WindowSnapMode.SPLIT_LEFT,
                            flipHorizontal = true,
                            onClick = onSnapLeft,
                        )
                        WindowControlButton(
                            icon = Icons.Rounded.ViewSidebar,
                            contentDescription = stringResource(R.string.cd_window_split_right),
                            testTag = "win_right_${window.appId.name.lowercase()}",
                            active = window.snapMode == WindowSnapMode.SPLIT_RIGHT,
                            onClick = onSnapRight,
                        )
                    }
                    WindowControlButton(
                        icon = if (window.snapMode == WindowSnapMode.MAXIMIZED) {
                            Icons.Rounded.FilterNone
                        } else {
                            Icons.Rounded.CropSquare
                        },
                        contentDescription = stringResource(R.string.cd_window_maximize),
                        testTag = "win_max_${window.appId.name.lowercase()}",
                        active = window.snapMode == WindowSnapMode.MAXIMIZED,
                        onClick = onToggleMaximize,
                    )
                    WindowControlButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_window_close),
                        testTag = "win_close_${window.appId.name.lowercase()}",
                        isClose = true,
                        onClick = onClose,
                    )
                }

                HorizontalDivider(color = borderColor.copy(alpha = 0.45f), thickness = 1.dp)

                // App Content Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    content()
                }
            }

            // Bottom-Right Drag-to-Resize Corner Handle (visible grip + 48dp touch area)
            if (window.snapMode != WindowSnapMode.MAXIMIZED) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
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
                            .padding(5.dp)
                            .size(14.dp),
                    ) {
                        val color = if (isFocused) ElectricSky.copy(alpha = 0.72f) else TextMuted.copy(alpha = 0.55f)
                        drawLine(
                            color = color,
                            start = Offset(size.width * 0.25f, size.height),
                            end = Offset(size.width, size.height * 0.25f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = color,
                            start = Offset(size.width * 0.6f, size.height),
                            end = Offset(size.width, size.height * 0.6f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowControlButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    active: Boolean = false,
    isClose: Boolean = false,
    flipHorizontal: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    val iconTint = when {
        isClose && hovered -> Color.White
        isClose -> DangerRose
        active -> ElectricSky
        hovered -> TextPrimary
        else -> TextSecondary
    }
    val pillBg = when {
        isClose && hovered -> DangerRoseHover
        isClose -> DangerRose.copy(alpha = 0.14f)
        active -> ElectricSky.copy(alpha = 0.18f)
        hovered -> SlateSurfaceElevated
        else -> Color.Transparent
    }

    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .hoverable(interaction)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(pillBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier
                    .size(16.dp)
                    .then(
                        if (flipHorizontal) {
                            Modifier.offset(x = 0.dp)
                        } else {
                            Modifier
                        },
                    ),
            )
            // Subtle orientation bar for split-left vs split-right visual clarity
            if (testTag.startsWith("win_left_")) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 7.dp)
                        .size(width = 4.dp, height = 10.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(iconTint),
                )
            } else if (testTag.startsWith("win_right_")) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 7.dp)
                        .size(width = 4.dp, height = 10.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(iconTint),
                )
            }
        }
    }
}
