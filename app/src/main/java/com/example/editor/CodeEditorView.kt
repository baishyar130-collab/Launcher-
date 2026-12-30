package com.example.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.KeyboardTarget
import com.example.keyboard.LocalFloatingKeyboard
import com.example.keyboard.applyKeyboardEventToTextField
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun NativeCodeEditorView(
    editorState: EditorStateHolder,
    onOpenInBrowser: (String, String) -> Unit,
    onRunInTerminal: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTab = editorState.activeTab

    LaunchedEffect(editorState.statusMessage) {
        if (editorState.statusMessage != null) {
            delay(2_200L)
            editorState.statusMessage = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(OneDarkPalette.EditorBg)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    keyEvent.isCtrlPressed && keyEvent.key == Key.S -> {
                        editorState.saveActiveFile()
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.N -> {
                        editorState.dialogState = EditorDialogState.NewFile(editorState.workspaceRoot.absolutePath)
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.isShiftPressed && keyEvent.key == Key.Z -> {
                        editorState.redo()
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Z -> {
                        editorState.undo()
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.Y -> {
                        editorState.redo()
                        true
                    }
                    keyEvent.key == Key.Tab && !keyEvent.isCtrlPressed -> {
                        editorState.insertSymbol("Tab")
                        true
                    }
                    else -> false
                }
            },
    ) {
        val isNarrow = maxWidth < 500.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Action Toolbar (Explorer toggle, Save, Green Run/Preview, Open in Browser, Console toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(OneDarkPalette.SidebarBg)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { editorState.isSidebarOpen = !editorState.isSidebarOpen },
                    modifier = Modifier.testTag("editor_toggle_sidebar"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewSidebar,
                        contentDescription = "Toggle File Explorer",
                        tint = if (editorState.isSidebarOpen) ElectricSky else TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }

                if (activeTab != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(languageColor(activeTab.language).copy(alpha = 0.16f))
                            .border(1.dp, languageColor(activeTab.language).copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = activeTab.language.badge,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = languageColor(activeTab.language),
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                editorState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = OneDarkPalette.StringLiteral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } ?: Spacer(modifier = Modifier.weight(1f))

                // Save Button (Ctrl+S)
                IconButton(
                    onClick = { editorState.saveActiveFile() },
                    enabled = activeTab != null,
                    modifier = Modifier.testTag("editor_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = "Save file (Ctrl+S)",
                        tint = if (activeTab?.isDirty == true) OneDarkPalette.Type else TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Run / Preview Button (Green Play)
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeTab != null) OneDarkPalette.StringLiteral else OneDarkPalette.Border)
                        .clickable(enabled = activeTab != null) {
                            editorState.runOrPreviewActiveFile()
                        }
                        .testTag("editor_run_button")
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Run or Preview file",
                        tint = SlateObsidian,
                        modifier = Modifier.size(18.dp),
                    )
                    if (!isNarrow) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = if (activeTab?.language?.isWebPreviewable == true) "Preview" else "Run",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SlateObsidian,
                        )
                    }
                }

                // Open in Multi-Tab Browser
                IconButton(
                    onClick = {
                        if (activeTab != null) {
                            editorState.saveActiveFile()
                            val html = editorState.buildPreviewHtmlForActiveTab()
                                ?: wrapCodePreviewForBrowser(activeTab.fileName, activeTab.content)
                            onOpenInBrowser(activeTab.fileName, html)
                        }
                    },
                    enabled = activeTab != null,
                    modifier = Modifier.testTag("editor_open_browser_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = "Open in Multi-Tab Browser",
                        tint = ElectricSky,
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Toggle Output Drawer
                IconButton(
                    onClick = {
                        editorState.outputMode = if (editorState.outputMode == EditorOutputMode.HIDDEN) {
                            if (activeTab?.language?.isWebPreviewable == true) {
                                EditorOutputMode.PREVIEW_WEB
                            } else {
                                EditorOutputMode.CONSOLE
                            }
                        } else {
                            EditorOutputMode.HIDDEN
                        }
                    },
                    modifier = Modifier.testTag("editor_output_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = "Toggle Output Drawer",
                        tint = if (editorState.outputMode != EditorOutputMode.HIDDEN) TerminalEmerald else TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            HorizontalDivider(color = OneDarkPalette.Border)

            // 2. Main Split Body: Collapsible File Explorer + Tabs/Code/Output
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Collapsible File Explorer Sidebar
                AnimatedVisibility(visible = editorState.isSidebarOpen) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        Column(
                            modifier = Modifier
                                .width(if (isNarrow) 144.dp else 172.dp)
                                .fillMaxHeight()
                                .background(OneDarkPalette.SidebarBg),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "WORKSPACE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clickable {
                                            editorState.dialogState = EditorDialogState.NewFile(editorState.workspaceRoot.absolutePath)
                                        }
                                        .testTag("editor_new_file_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = "New File", tint = ElectricSky, modifier = Modifier.size(15.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clickable {
                                            editorState.dialogState = EditorDialogState.NewFolder(editorState.workspaceRoot.absolutePath)
                                        }
                                        .testTag("editor_new_folder_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = OneDarkPalette.Type, modifier = Modifier.size(15.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clickable { editorState.refreshTree() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Files", tint = TextMuted, modifier = Modifier.size(15.dp))
                                }
                            }
                            HorizontalDivider(color = OneDarkPalette.Border.copy(alpha = 0.6f))
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                            ) {
                                items(editorState.treeNodes, key = { it.path }) { node ->
                                    FileTreeNodeRow(
                                        node = node,
                                        isActive = node.path == editorState.activeTabPath,
                                        onSelect = {
                                            if (node.isDirectory) editorState.toggleFolder(node.path)
                                            else editorState.openFile(node.path)
                                        },
                                        onRename = { editorState.dialogState = EditorDialogState.Rename(node) },
                                        onDelete = { editorState.dialogState = EditorDialogState.DeleteConfirm(node) },
                                    )
                                }
                            }
                        }
                        VerticalDivider(color = OneDarkPalette.Border)
                    }
                }

                // Editor Right Pane: Tab Bar + Code Viewport + Symbol Bar + Output Drawer
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Multi-File Tab Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .background(OneDarkPalette.TabBarBg)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        editorState.openTabs.forEach { tab ->
                            val isSelected = tab.filePath == activeTab?.filePath
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(min = 96.dp, max = 180.dp)
                                    .background(if (isSelected) OneDarkPalette.TabActiveBg else Color.Transparent)
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) OneDarkPalette.Border else Color.Transparent,
                                    )
                                    .clickable { editorState.selectTab(tab.filePath) }
                                    .testTag("editor_tab_${tab.fileName}")
                                    .padding(start = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(languageColor(tab.language)),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.fileName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (tab.isDirty) {
                                    Text(
                                        text = "●",
                                        color = OneDarkPalette.Type,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(24.dp)
                                        .clickable { editorState.closeTab(tab.filePath) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close ${tab.fileName}",
                                        tint = TextMuted,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = OneDarkPalette.Border)

                    // Code Editor Canvas (Synchronized Line Numbers Gutter + Active Line + Syntax Highlighting)
                    if (activeTab == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(OneDarkPalette.EditorBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Select or create a file from the workspace sidebar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    } else {
                        MonospaceCodeCanvas(
                            tab = activeTab,
                            onValueChange = { value ->
                                editorState.onEditorValueChanged(value.text, value.selection)
                            },
                            onSave = { editorState.saveActiveFile() },
                            onUndo = { editorState.undo() },
                            onRedo = { editorState.redo() },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Bottom Output Drawer (Web Preview OR Script Console)
                    AnimatedVisibility(visible = editorState.outputMode != EditorOutputMode.HIDDEN) {
                        EditorOutputDrawer(
                            editorState = editorState,
                            onRunInTerminal = onRunInTerminal,
                        )
                    }

                    HorizontalDivider(color = OneDarkPalette.Border)

                    // Touch-Friendly Developer Symbol Bar
                    DeveloperSymbolBar(
                        canUndo = activeTab?.undoStack?.isNotEmpty() == true,
                        canRedo = activeTab?.redoStack?.isNotEmpty() == true,
                        onUndo = { editorState.undo() },
                        onRedo = { editorState.redo() },
                        onInsertSymbol = { editorState.insertSymbol(it) },
                    )
                }
            }
        }
    }

    EditorActionDialog(
        dialogState = editorState.dialogState,
        onDismiss = { editorState.dialogState = EditorDialogState.None },
        onCreateFile = { parent, name -> editorState.createFile(parent, name) },
        onCreateFolder = { parent, name -> editorState.createFolder(parent, name) },
        onRename = { node, newName -> editorState.renameNode(node, newName) },
        onDelete = { node -> editorState.deleteNode(node) },
    )
}

@Composable
private fun MonospaceCodeCanvas(
    tab: OpenEditorTab,
    onValueChange: (TextFieldValue) -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val lineHeightSp = 20.sp
    val fontSizeSp = 12.5.sp
    val lines = remember(tab.content) { tab.content.split('\n') }
    val activeLineIndex = remember(tab.content, tab.selection) {
        val cursor = tab.selection.start.coerceIn(0, tab.content.length)
        tab.content.substring(0, cursor).count { it == '\n' }
    }
    val visualTransform = remember(tab.language) { OneDarkSyntaxTransformation(tab.language) }
    val textFieldValue = TextFieldValue(text = tab.content, selection = tab.selection)

    val keyboard = LocalFloatingKeyboard.current
    val softKeyboard = LocalSoftwareKeyboardController.current
    val latestValue by rememberUpdatedState(textFieldValue)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestSave by rememberUpdatedState(onSave)
    val latestUndo by rememberUpdatedState(onUndo)
    val latestRedo by rememberUpdatedState(onRedo)

    val editorTarget = remember(keyboard) {
        keyboard?.let { kb ->
            KeyboardTarget(
                id = "code_editor",
                label = "EDITOR",
                onEvent = { ev ->
                    val updated = applyKeyboardEventToTextField(
                        current = latestValue,
                        event = ev,
                        clipboardText = kb.readClipboard(),
                        onCopy = { kb.copyToClipboard(it) },
                        onSave = { latestSave() },
                        onUndo = { latestUndo() },
                        onRedo = { latestRedo() },
                        multiline = true,
                    )
                    if (updated != latestValue) {
                        latestOnChange(updated)
                    }
                    true
                },
            )
        }
    }

    DisposableEffect(editorTarget) {
        onDispose { keyboard?.clearTarget("code_editor") }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(OneDarkPalette.EditorBg)
            .verticalScroll(verticalScroll),
    ) {
        // Synchronized Line Numbers Gutter
        Column(
            modifier = Modifier
                .width(42.dp)
                .background(OneDarkPalette.SidebarBg)
                .padding(top = 10.dp, bottom = 32.dp, end = 6.dp),
            horizontalAlignment = Alignment.End,
        ) {
            lines.forEachIndexed { index, _ ->
                val isCurrent = index == activeLineIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .background(if (isCurrent) OneDarkPalette.ActiveLineBg else Color.Transparent),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "${index + 1}",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = lineHeightSp,
                            color = if (isCurrent) OneDarkPalette.GutterActiveText else OneDarkPalette.GutterText,
                        ),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }

        VerticalDivider(color = OneDarkPalette.Border.copy(alpha = 0.5f))

        // Code Viewport with Active Line Highlight + Real-time Syntax Highlighting
        Box(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(horizontalScroll)
                .padding(start = 10.dp, end = 24.dp, top = 10.dp, bottom = 32.dp),
        ) {
            // Active line band
            Box(
                modifier = Modifier
                    .offset(y = (activeLineIndex * 20).dp)
                    .widthIn(min = 600.dp)
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(OneDarkPalette.ActiveLineBg.copy(alpha = 0.72f)),
            )

            BasicTextField(
                value = textFieldValue,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = fontSizeSp,
                    lineHeight = lineHeightSp,
                    color = OneDarkPalette.Foreground,
                ),
                cursorBrush = SolidColor(ElectricSky),
                visualTransformation = visualTransform,
                modifier = Modifier
                    .widthIn(min = 600.dp)
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && editorTarget != null) {
                            keyboard?.onTextFieldFocusGained(editorTarget)
                            if (keyboard?.config?.isVisible == true && keyboard.config.suppressSystemIme) {
                                softKeyboard?.hide()
                            }
                        }
                    }
                    .testTag("editor_code_textfield"),
            )
        }
    }
}

@Composable
private fun DeveloperSymbolBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertSymbol: (String) -> Unit,
) {
    val symbols = remember {
        listOf("Tab", "{ }", "( )", "[ ]", "< >", ";", ":", "=", "\" \"", "' '", "#", "/", "->")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(OneDarkPalette.TabBarBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onUndo, enabled = canUndo) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) TextPrimary else TextMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onRedo, enabled = canRedo) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) TextPrimary else TextMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        VerticalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = OneDarkPalette.Border,
        )
        symbols.forEach { sym ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(38.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(OneDarkPalette.ActiveLineBg)
                    .border(1.dp, OneDarkPalette.Border.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                    .clickable { onInsertSymbol(sym) }
                    .testTag("sym_$sym")
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = sym,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (sym == "Tab") ElectricSky else OneDarkPalette.Foreground,
                    ),
                )
            }
        }
    }
}

private fun wrapCodePreviewForBrowser(fileName: String, code: String): String {
    val escaped = code
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <title>$fileName</title>
          <style>
            body { background:#282C34; color:#ABB2BF; font-family:monospace; padding:16px; margin:0; }
            h3 { color:#61AFEF; margin:0 0 10px 0; }
            pre { background:#21252B; border:1px solid #3A3F4B; border-radius:8px; padding:12px; overflow:auto; }
          </style>
        </head>
        <body>
          <h3>$fileName</h3>
          <pre>$escaped</pre>
        </body>
        </html>
    """.trimIndent()
}
