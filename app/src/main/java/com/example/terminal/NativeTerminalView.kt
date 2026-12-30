package com.example.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.KeyboardTarget
import com.example.keyboard.LocalFloatingKeyboard
import com.example.keyboard.applyKeyboardEventToTextField
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val TermBg = Color(0xFF0A0E16)
private val TermHeader = Color(0xFF131823)
private val TermTabActive = Color(0xFF1B2333)
private val TermPromptUser = Color(0xFF4ADE80)
private val TermPromptPath = Color(0xFF38BDF8)

@Composable
fun NativeTerminalView(
    terminalState: TerminalStateHolder,
    modifier: Modifier = Modifier,
) {
    val active = terminalState.activeSession ?: return
    var inputValue by remember(active.id) { mutableStateOf(TextFieldValue("")) }
    val listState = rememberLazyListState()

    val keyboard = LocalFloatingKeyboard.current
    val softKeyboard = LocalSoftwareKeyboardController.current
    val latestInput by rememberUpdatedState(inputValue)
    val latestSessionId by rememberUpdatedState(active.id)

    val terminalTarget = remember(keyboard) {
        keyboard?.let { kb ->
            KeyboardTarget(
                id = "terminal",
                label = "TERM",
                onEvent = { ev ->
                    val sid = latestSessionId
                    var handledSpecial = false
                    val updated = applyKeyboardEventToTextField(
                        current = latestInput,
                        event = ev,
                        clipboardText = kb.readClipboard(),
                        onCopy = { kb.copyToClipboard(it) },
                        onSubmit = {
                            if (latestInput.text.isNotBlank()) {
                                terminalState.executeCommand(latestInput.text, sid)
                                inputValue = TextFieldValue("")
                                handledSpecial = true
                            }
                        },
                        onMoveHistoryUp = {
                            terminalState.navigateHistory(sid, up = true)?.let {
                                inputValue = TextFieldValue(it, TextRange(it.length))
                            }
                            handledSpecial = true
                        },
                        onMoveHistoryDown = {
                            terminalState.navigateHistory(sid, up = false)?.let {
                                inputValue = TextFieldValue(it, TextRange(it.length))
                            }
                            handledSpecial = true
                        },
                        onTab = {
                            val completed = terminalState.autocomplete(sid, latestInput.text)
                            inputValue = TextFieldValue(completed, TextRange(completed.length))
                            handledSpecial = true
                        },
                        onCtrlC = {
                            terminalState.cancelRunning(sid)
                            handledSpecial = true
                        },
                        onCtrlL = {
                            terminalState.clearSession(sid)
                            handledSpecial = true
                        },
                        multiline = false,
                    )
                    if (!handledSpecial && updated != latestInput) {
                        inputValue = updated
                    }
                    true
                },
            )
        }
    }

    DisposableEffect(terminalTarget) {
        onDispose { keyboard?.clearTarget("terminal") }
    }

    LaunchedEffect(active.id, active.lines.size) {
        if (active.lines.isNotEmpty()) {
            listState.animateScrollToItem(active.lines.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TermBg),
    ) {
        // 1. Ultra-Slim Multi-Tab Terminal Session Bar (26dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(TermHeader)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                terminalState.sessions.forEach { session ->
                    val selected = session.id == active.id
                    Row(
                        modifier = Modifier
                            .height(22.dp)
                            .widthIn(min = 76.dp, max = 140.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) TermTabActive else Color.Transparent)
                            .border(
                                width = 0.75.dp,
                                color = if (selected) TermPromptUser.copy(alpha = 0.55f) else Color.Transparent,
                                shape = RoundedCornerShape(5.dp),
                            )
                            .clickable { terminalState.selectSession(session.id) }
                            .padding(start = 8.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (session.isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(9.dp),
                                strokeWidth = 1.5.dp,
                                color = TermPromptUser,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = session.title,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) TextPrimary else TextSecondary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { terminalState.closeSession(session.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close ${session.title}",
                                tint = TextMuted,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { terminalState.createSession() }
                    .testTag("terminal_new_tab"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New terminal tab",
                    tint = TermPromptUser,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

        // 2. Scrollable Terminal Buffer
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(active.lines, key = { it.id }) { line ->
                when (line.kind) {
                    TerminalLineKind.PROMPT -> {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TermPromptUser, fontWeight = FontWeight.Bold)) {
                                    append("dev@android-linux")
                                }
                                withStyle(SpanStyle(color = TextMuted)) { append(":") }
                                withStyle(SpanStyle(color = TermPromptPath, fontWeight = FontWeight.Bold)) {
                                    append(line.promptDir ?: "~/workspace")
                                }
                                withStyle(SpanStyle(color = TextSecondary)) { append("$ ") }
                                withStyle(SpanStyle(color = TextPrimary)) { append(line.commandText ?: line.text) }
                            },
                            style = termMonoStyle(TextPrimary),
                        )
                    }
                    TerminalLineKind.STDERR -> Text(line.text, style = termMonoStyle(DangerRose))
                    TerminalLineKind.INFO -> Text(line.text, style = termMonoStyle(ElectricSky))
                    TerminalLineKind.ASCII_ART -> Text(line.text, style = termMonoStyle(TermPromptUser, 10.8f))
                    TerminalLineKind.STDOUT -> Text(line.text, style = termMonoStyle(Color(0xFFE2E8F0)))
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.45f))

        // 3. Active Prompt Input Row
        val promptDisplay = terminalState.displayPath(active.cwdPath)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E1420))
                .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        ev.key == Key.DirectionUp -> {
                            terminalState.navigateHistory(active.id, up = true)?.let {
                                inputValue = TextFieldValue(it, TextRange(it.length))
                            }
                            true
                        }
                        ev.key == Key.DirectionDown -> {
                            terminalState.navigateHistory(active.id, up = false)?.let {
                                inputValue = TextFieldValue(it, TextRange(it.length))
                            }
                            true
                        }
                        ev.key == Key.Tab -> {
                            val completed = terminalState.autocomplete(active.id, inputValue.text)
                            inputValue = TextFieldValue(completed, TextRange(completed.length))
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.C -> {
                            terminalState.cancelRunning(active.id)
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.L -> {
                            terminalState.clearSession(active.id)
                            true
                        }
                        else -> false
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TermPromptUser, fontWeight = FontWeight.Bold)) {
                        append("dev@android-linux")
                    }
                    withStyle(SpanStyle(color = TextMuted)) { append(":") }
                    withStyle(SpanStyle(color = TermPromptPath, fontWeight = FontWeight.Bold)) {
                        append(promptDisplay)
                    }
                    withStyle(SpanStyle(color = TextSecondary)) { append("$ ") }
                },
                style = termMonoStyle(TextPrimary, 11.5f),
            )
            BasicTextField(
                value = inputValue,
                onValueChange = { inputValue = it },
                singleLine = true,
                textStyle = termMonoStyle(TextPrimary, 12f),
                cursorBrush = SolidColor(TermPromptUser),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputValue.text.isNotBlank()) {
                            terminalState.executeCommand(inputValue.text, active.id)
                            inputValue = TextFieldValue("")
                        }
                    },
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && terminalTarget != null) {
                            keyboard?.onTextFieldFocusGained(terminalTarget)
                            if (keyboard?.config?.suppressSystemIme == true) {
                                softKeyboard?.hide()
                            }
                        }
                    }
                    .testTag("terminal_input"),
            )
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable {
                        if (inputValue.text.isNotBlank()) {
                            terminalState.executeCommand(inputValue.text, active.id)
                            inputValue = TextFieldValue("")
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Execute command",
                    tint = TermPromptUser,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // 4. Ultra-Slim Touch Helper Bar (30dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(TermHeader)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TermKeyChip("↑", TermPromptPath) {
                terminalState.navigateHistory(active.id, up = true)?.let {
                    inputValue = TextFieldValue(it, TextRange(it.length))
                }
            }
            TermKeyChip("↓", TermPromptPath) {
                terminalState.navigateHistory(active.id, up = false)?.let {
                    inputValue = TextFieldValue(it, TextRange(it.length))
                }
            }
            TermKeyChip("Tab", TermPromptUser) {
                val completed = terminalState.autocomplete(active.id, inputValue.text)
                inputValue = TextFieldValue(completed, TextRange(completed.length))
            }
            TermKeyChip("Ctrl+C", DangerRose) {
                terminalState.cancelRunning(active.id)
            }
            TermKeyChip("Clear", TextSecondary) {
                terminalState.clearSession(active.id)
            }
            TermKeyChip("ls -la", TerminalEmerald) {
                terminalState.executeCommand("ls -la", active.id)
            }
            TermKeyChip("neofetch", ElectricSky) {
                terminalState.executeCommand("neofetch", active.id)
            }
            TermKeyChip("df -h", TextSecondary) {
                terminalState.executeCommand("df -h", active.id)
            }
            TermKeyChip("..", TextSecondary) {
                val next = "${inputValue.text}.."
                inputValue = TextFieldValue(next, TextRange(next.length))
            }
            TermKeyChip("/", TextSecondary) {
                val next = "${inputValue.text}/"
                inputValue = TextFieldValue(next, TextRange(next.length))
            }
        }
    }
}

@Composable
private fun TermKeyChip(
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(22.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(TermTabActive)
            .border(0.75.dp, SlateBorder.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
            ),
        )
    }
}

private fun termMonoStyle(color: Color, sizeSp: Float = 11.5f): TextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = sizeSp.sp,
    lineHeight = (sizeSp + 4.5f).sp,
    color = color,
)
