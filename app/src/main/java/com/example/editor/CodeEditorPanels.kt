package com.example.editor

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber

@Composable
fun FileTreeNodeRow(
    node: WorkspaceNode,
    isActive: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) OneDarkPalette.ActiveLineBg else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(start = (6 + node.depth * 10).dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (node.isDirectory) {
            Icon(
                imageVector = if (node.isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(14.dp),
            )
            Icon(
                imageVector = if (node.isExpanded) Icons.Rounded.FolderOpen else Icons.Rounded.Folder,
                contentDescription = null,
                tint = OneDarkPalette.Type,
                modifier = Modifier.size(15.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = languageColor(EditorLanguage.fromFileName(node.name)),
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = node.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (isActive) TextPrimary else OneDarkPalette.Foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(24.dp)
                .clickable(onClick = onRename),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Rename ${node.name}",
                tint = TextMuted,
                modifier = Modifier.size(12.dp),
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(24.dp)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete ${node.name}",
                tint = OneDarkPalette.Coral.copy(alpha = 0.8f),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EditorOutputDrawer(
    editorState: EditorStateHolder,
    onRunInTerminal: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTab = editorState.activeTab
    val listState = rememberLazyListState()

    LaunchedEffect(editorState.consoleLines.size) {
        if (editorState.consoleLines.isNotEmpty()) {
            listState.animateScrollToItem(editorState.consoleLines.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .background(OneDarkPalette.TabBarBg)
            .border(width = 1.dp, color = OneDarkPalette.Border),
    ) {
        // Drawer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(OneDarkPalette.SidebarBg)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DrawerTabChip(
                label = "Preview",
                active = editorState.outputMode == EditorOutputMode.PREVIEW_WEB,
                onClick = { editorState.outputMode = EditorOutputMode.PREVIEW_WEB },
            )
            DrawerTabChip(
                label = "Console (${editorState.consoleLines.size})",
                active = editorState.outputMode == EditorOutputMode.CONSOLE,
                onClick = { editorState.outputMode = EditorOutputMode.CONSOLE },
            )
            Spacer(modifier = Modifier.weight(1f))

            if (activeTab != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(TerminalEmerald.copy(alpha = 0.16f))
                        .border(1.dp, TerminalEmerald.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable {
                            editorState.saveActiveFile()
                            onRunInTerminal(activeTab.filePath, activeTab.fileName)
                        }
                        .testTag("editor_run_in_terminal")
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = TerminalEmerald,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Run in Linux Terminal",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalEmerald,
                        maxLines = 1,
                    )
                }
            }

            IconButton(onClick = { editorState.clearConsole() }) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear output",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = { editorState.outputMode = EditorOutputMode.HIDDEN }) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close output drawer",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        HorizontalDivider(color = OneDarkPalette.Border)

        if (editorState.outputMode == EditorOutputMode.PREVIEW_WEB) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Live WebView Preview
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .background(Color(0xFF181C24)),
                ) {
                    val html = editorState.previewHtmlContent
                    val ver = editorState.previewVersion
                    if (html.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Tap Run / Preview on an .html or .js file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    setBackgroundColor(0xFF181C24.toInt())
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = false
                                    @Suppress("DEPRECATION")
                                    settings.allowUniversalAccessFromFileURLs = false
                                    webViewClient = WebViewClient()
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                                            if (cm != null) {
                                                val lvl = when (cm.messageLevel()) {
                                                    ConsoleMessage.MessageLevel.ERROR -> EditorLogLevel.ERROR
                                                    ConsoleMessage.MessageLevel.WARNING -> EditorLogLevel.WARN
                                                    ConsoleMessage.MessageLevel.TIP -> EditorLogLevel.INFO
                                                    else -> EditorLogLevel.LOG
                                                }
                                                editorState.appendConsole(lvl, cm.message().orEmpty())
                                            }
                                            return true
                                        }
                                    }
                                }
                            },
                            update = { webView ->
                                if (webView.tag != ver) {
                                    webView.tag = ver
                                    webView.loadDataWithBaseURL(
                                        "http://localhost:3000/",
                                        html,
                                        "text/html",
                                        "UTF-8",
                                        null,
                                    )
                                }
                            },
                            onRelease = { webView ->
                                webView.stopLoading()
                                webView.destroy()
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                VerticalDivider(color = OneDarkPalette.Border)

                // Captured Console Strip
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFF12151C))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (editorState.consoleLines.isEmpty()) {
                        item {
                            Text(
                                text = "console.log output appears here.",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    color = TextMuted,
                                ),
                            )
                        }
                    } else {
                        items(editorState.consoleLines, key = { it.id }) { line ->
                            ConsoleLineRow(line)
                        }
                    }
                }
            }
        } else {
            // Full Output Console Panel (Python / Kotlin / general scripts)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF12151C))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (editorState.consoleLines.isEmpty()) {
                    item {
                        Text(
                            text = "No output yet. Press Run / Preview or 'Run in Linux Terminal'.",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TextMuted,
                            ),
                        )
                    }
                } else {
                    items(editorState.consoleLines, key = { it.id }) { line ->
                        ConsoleLineRow(line)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleLineRow(line: EditorConsoleLine) {
    val color = when (line.level) {
        EditorLogLevel.ERROR -> DangerRose
        EditorLogLevel.WARN -> UbuntuAmber
        EditorLogLevel.INFO -> ElectricSky
        EditorLogLevel.LOG -> OneDarkPalette.StringLiteral
    }
    Text(
        text = "[${line.level.name}] ${line.text}",
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            color = color,
        ),
    )
}

@Composable
private fun DrawerTabChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) OneDarkPalette.ActiveLineBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) ElectricSky else TextMuted,
        )
    }
}

@Composable
fun EditorActionDialog(
    dialogState: EditorDialogState,
    onDismiss: () -> Unit,
    onCreateFile: (String, String) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onRename: (WorkspaceNode, String) -> Unit,
    onDelete: (WorkspaceNode) -> Unit,
) {
    if (dialogState is EditorDialogState.None) return

    val initialText = when (dialogState) {
        is EditorDialogState.NewFile -> "new_file.py"
        is EditorDialogState.NewFolder -> "src"
        is EditorDialogState.Rename -> dialogState.node.name
        is EditorDialogState.DeleteConfirm -> ""
        EditorDialogState.None -> ""
    }
    var input by remember(dialogState) { mutableStateOf(initialText) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = OneDarkPalette.SidebarBg,
            border = BorderStroke(1.dp, OneDarkPalette.Border),
            modifier = Modifier.widthIn(min = 300.dp, max = 400.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                val title = when (dialogState) {
                    is EditorDialogState.NewFile -> "New File"
                    is EditorDialogState.NewFolder -> "New Folder"
                    is EditorDialogState.Rename -> "Rename ${dialogState.node.name}"
                    is EditorDialogState.DeleteConfirm -> "Delete ${dialogState.node.name}?"
                    EditorDialogState.None -> ""
                }
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                if (dialogState is EditorDialogState.DeleteConfirm) {
                    Text(
                        text = if (dialogState.node.isDirectory) {
                            "This permanently removes this folder and all files inside it."
                        } else {
                            "This permanently deletes ${dialogState.node.name} from the workspace."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                } else {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        label = {
                            Text(
                                when (dialogState) {
                                    is EditorDialogState.NewFolder -> "Folder name"
                                    else -> "File name"
                                },
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricSky,
                            unfocusedBorderColor = OneDarkPalette.Border,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = ElectricSky,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_dialog_input"),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            when (dialogState) {
                                is EditorDialogState.NewFile -> onCreateFile(dialogState.parentPath, input)
                                is EditorDialogState.NewFolder -> onCreateFolder(dialogState.parentPath, input)
                                is EditorDialogState.Rename -> onRename(dialogState.node, input)
                                is EditorDialogState.DeleteConfirm -> onDelete(dialogState.node)
                                EditorDialogState.None -> Unit
                            }
                        },
                        enabled = dialogState is EditorDialogState.DeleteConfirm || input.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (dialogState is EditorDialogState.DeleteConfirm) DangerRose else ElectricSky,
                            contentColor = SlateObsidian,
                        ),
                        modifier = Modifier.testTag("editor_dialog_confirm"),
                    ) {
                        Text(if (dialogState is EditorDialogState.DeleteConfirm) "Delete" else "Confirm")
                    }
                }
            }
        }
    }
}

fun languageColor(language: EditorLanguage): Color = when (language) {
    EditorLanguage.HTML -> OneDarkPalette.Coral
    EditorLanguage.CSS -> OneDarkPalette.Cyan
    EditorLanguage.JAVASCRIPT -> OneDarkPalette.Type
    EditorLanguage.PYTHON -> OneDarkPalette.Function
    EditorLanguage.KOTLIN -> OneDarkPalette.Keyword
    EditorLanguage.JAVA -> OneDarkPalette.Number
    EditorLanguage.JSON -> OneDarkPalette.Type
    EditorLanguage.MARKDOWN -> OneDarkPalette.StringLiteral
    EditorLanguage.PLAIN -> TextSecondary
}
