package com.example.files

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val codeExtensions = setOf("py", "html", "htm", "js", "mjs", "css", "kt", "kts", "java", "txt", "md", "json", "sh", "xml")

@Composable
fun NativeFileManagerView(
    state: FileManagerStateHolder,
    onOpenInEditor: (FileEntryItem) -> Unit,
    onOpenInBrowser: (FileEntryItem) -> Unit,
    onOpenTerminalHere: (String) -> Unit,
    onRequestStoragePermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(2_200L)
            state.statusMessage = null
        }
    }

    val filteredEntries = remember(state.entries.size, state.currentDirPath, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) state.entries.toList()
        else state.entries.filter { it.name.lowercase(Locale.ROOT).contains(q) }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SlateCanvas),
    ) {
        val isNarrow = maxWidth < 460.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // 1. Left Sidebar Bookmarks
            if (!isNarrow) {
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .fillMaxHeight()
                        .background(SlateObsidian)
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "PLACES",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    val bookmarks = buildList {
                        add(FileBookmark.HOME_WORKSPACE to Icons.Rounded.Home)
                        add(FileBookmark.PROJECTS to Icons.Rounded.Folder)
                        add(FileBookmark.DOWNLOADS to Icons.Rounded.Download)
                        add(FileBookmark.DESKTOP to Icons.Rounded.DesktopWindows)
                        add(FileBookmark.TRASH to Icons.Rounded.DeleteOutline)
                        if (state.hasAllFilesAccess) {
                            add(FileBookmark.EXTERNAL_STORAGE to Icons.Rounded.Storage)
                        }
                    }
                    bookmarks.forEach { (bm, icon) ->
                        val active = state.activeBookmark == bm
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) ElectricSky.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { state.navigateBookmark(bm) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = when {
                                    active -> ElectricSky
                                    bm == FileBookmark.TRASH -> DangerRose
                                    bm == FileBookmark.PROJECTS -> UbuntuAmber
                                    else -> TextSecondary
                                },
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = bm.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) TextPrimary else TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (!state.hasAllFilesAccess) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(UbuntuAmber.copy(alpha = 0.14f))
                                .border(1.dp, UbuntuAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable { onRequestStoragePermission() }
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "Grant /sdcard Access",
                                style = MaterialTheme.typography.labelSmall,
                                color = UbuntuAmber,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                VerticalDivider(color = SlateBorder.copy(alpha = 0.6f))
            }

            // 2. Right Main Content Pane
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Top Path Breadcrumb Bar + View Toggle + Search
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(SlatePanel)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { state.navigateUp() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Parent folder",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Breadcrumb segments
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val crumbs = state.breadcrumbSegments()
                        crumbs.forEachIndexed { idx, (label, path) ->
                            Text(
                                text = label,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (idx == crumbs.lastIndex) FontWeight.Bold else FontWeight.Normal,
                                    color = if (idx == crumbs.lastIndex) ElectricSky else TextSecondary,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable { state.navigateTo(path) }
                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                            )
                            if (idx < crumbs.lastIndex) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    // View Toggle (Grid <-> Detailed List)
                    IconButton(
                        onClick = {
                            state.viewMode = if (state.viewMode == FileViewMode.LIST) {
                                FileViewMode.GRID
                            } else {
                                FileViewMode.LIST
                            }
                        },
                        modifier = Modifier.testTag("fm_view_toggle"),
                    ) {
                        Icon(
                            imageVector = if (state.viewMode == FileViewMode.LIST) {
                                Icons.Rounded.GridView
                            } else {
                                Icons.AutoMirrored.Rounded.ViewList
                            },
                            contentDescription = "Toggle Grid or List View",
                            tint = ElectricSky,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    IconButton(onClick = { state.refresh() }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh directory",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Action Toolbar (+ New Folder, + New File, Paste, Open Terminal Here, Search)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateObsidian.copy(alpha = 0.72f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ActionPill(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = "Folder",
                        tint = UbuntuAmber,
                        onClick = { state.dialogState = FileManagerDialog.NewFolder },
                    )
                    ActionPill(
                        icon = Icons.Rounded.NoteAdd,
                        label = "File",
                        tint = ElectricSky,
                        onClick = { state.dialogState = FileManagerDialog.NewFile },
                    )
                    if (state.clipboard != null) {
                        ActionPill(
                            icon = Icons.Rounded.ContentPaste,
                            label = "Paste",
                            tint = TerminalEmerald,
                            onClick = { state.pasteClipboard() },
                        )
                    }
                    ActionPill(
                        icon = Icons.Rounded.Terminal,
                        label = "Terminal Here",
                        tint = TerminalEmerald,
                        testTag = "fm_open_terminal_here",
                        onClick = { onOpenTerminalHere(state.currentDirPath) },
                    )
                    if (state.isInsideTrash && state.entries.isNotEmpty()) {
                        ActionPill(
                            icon = Icons.Rounded.Delete,
                            label = "Empty Trash",
                            tint = DangerRose,
                            onClick = { state.emptyTrash() },
                        )
                    }

                    // Compact Search Input
                    Row(
                        modifier = Modifier
                            .width(142.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SlateCanvas)
                            .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = { state.searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 11.5.sp, color = TextPrimary),
                            cursorBrush = SolidColor(ElectricSky),
                            modifier = Modifier.weight(1f),
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextMuted,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { state.searchQuery = "" },
                            )
                        }
                    }
                }

                state.statusMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ElectricSky.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = ElectricSky)
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

                // 3. File Grid / Detailed List Viewport
                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.searchQuery.isNotEmpty()) "No matching files." else "This folder is empty.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                } else if (state.viewMode == FileViewMode.GRID) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 96.dp),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredEntries, key = { it.path }) { item ->
                            FileEntryContainer(
                                item = item,
                                isMenuOpen = state.contextMenuTarget?.path == item.path,
                                onOpen = {
                                    if (item.isDirectory) state.navigateTo(item.path)
                                    else if (item.extension in codeExtensions) onOpenInEditor(item)
                                    else state.dialogState = FileManagerDialog.Properties(item)
                                },
                                onShowMenu = { state.contextMenuTarget = item },
                                onDismissMenu = { state.contextMenuTarget = null },
                                onOpenInEditor = {
                                    state.contextMenuTarget = null
                                    onOpenInEditor(item)
                                },
                                onOpenInBrowser = {
                                    state.contextMenuTarget = null
                                    onOpenInBrowser(item)
                                },
                                onRename = {
                                    state.contextMenuTarget = null
                                    state.dialogState = FileManagerDialog.Rename(item)
                                },
                                onCopy = { state.copyToClipboard(item) },
                                onCut = { state.cutToClipboard(item) },
                                onDelete = {
                                    state.contextMenuTarget = null
                                    state.dialogState = FileManagerDialog.DeleteConfirm(item, state.isInsideTrash)
                                },
                                onProperties = {
                                    state.contextMenuTarget = null
                                    state.dialogState = FileManagerDialog.Properties(item)
                                },
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SlateSurface.copy(alpha = 0.55f))
                                        .border(1.dp, SlateBorder.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = fileIconFor(item),
                                        contentDescription = null,
                                        tint = fileTintFor(item),
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredEntries, key = { it.path }) { item ->
                            FileEntryContainer(
                                item = item,
                                isMenuOpen = state.contextMenuTarget?.path == item.path,
                                onOpen = {
                                    if (item.isDirectory) state.navigateTo(item.path)
                                    else if (item.extension in codeExtensions) onOpenInEditor(item)
                                    else state.dialogState = FileManagerDialog.Properties(item)
                                },
                                onShowMenu = { state.contextMenuTarget = item },
                                onDismissMenu = { state.contextMenuTarget = null },
                                onOpenInEditor = {
                                    state.contextMenuTarget = null
                                    onOpenInEditor(item)
                                },
                                onOpenInBrowser = {
                                    state.contextMenuTarget = null
                                    onOpenInBrowser(item)
                                },
                                onRename = {
                                    state.contextMenuTarget = null
                                    state.dialogState = FileManagerDialog.Rename(item)
                                },
                                onCopy = { state.copyToClipboard(item) },
                                onCut = { state.cutToClipboard(item) },
                                onDelete = {
                                    state.contextMenuTarget = null
                                    state.dialogState = FileManagerDialog.DeleteConfirm(item, state.isInsideTrash)
                                },
                                onProperties = {
                                    state.contextMenuTarget = null
                                    state.dialogState = FileManagerDialog.Properties(item)
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SlateSurface.copy(alpha = 0.5f))
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = fileIconFor(item),
                                        contentDescription = null,
                                        tint = fileTintFor(item),
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!isNarrow) {
                                        Text(
                                            text = dateFormatter.format(Date(item.lastModifiedMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            modifier = Modifier.padding(end = 12.dp),
                                        )
                                    }
                                    Text(
                                        text = if (item.isDirectory) "DIR" else humanSize(item.sizeBytes),
                                        style = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.5.sp,
                                            color = TextSecondary,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    FileManagerActionDialog(
        dialog = state.dialogState,
        onDismiss = { state.dialogState = FileManagerDialog.None },
        onCreateFolder = { state.createFolder(it) },
        onCreateFile = { state.createFile(it) },
        onRename = { item, newName -> state.renameItem(item, newName) },
        onDelete = { item, perm -> state.deleteItem(item, perm) },
    )
}

@Composable
private fun FileEntryContainer(
    item: FileEntryItem,
    isMenuOpen: Boolean,
    onOpen: () -> Unit,
    onShowMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onOpenInEditor: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit,
    onProperties: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .pointerInput(item.path) {
                detectTapGestures(
                    onTap = { onOpen() },
                    onDoubleTap = { onOpen() },
                    onLongPress = { onShowMenu() },
                )
            }
            .pointerInput(item.path) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            onShowMenu()
                        }
                    }
                }
            },
    ) {
        content()
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = onDismissMenu,
            containerColor = SlatePanel,
        ) {
            if (!item.isDirectory) {
                DropdownMenuItem(
                    text = { Text("Open in Code Editor", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = IndigoAccent) },
                    onClick = onOpenInEditor,
                )
                DropdownMenuItem(
                    text = { Text("Open in Browser", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = ElectricSky) },
                    onClick = onOpenInBrowser,
                )
            }
            DropdownMenuItem(
                text = { Text("Rename", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = TextSecondary) },
                onClick = onRename,
            )
            DropdownMenuItem(
                text = { Text("Copy", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextSecondary) },
                onClick = onCopy,
            )
            DropdownMenuItem(
                text = { Text("Cut", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = TextSecondary) },
                onClick = onCut,
            )
            DropdownMenuItem(
                text = { Text("Delete", color = DangerRose) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerRose) },
                onClick = onDelete,
            )
            DropdownMenuItem(
                text = { Text("Properties", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = ElectricSky) },
                onClick = onProperties,
            )
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SlateSurfaceElevated.copy(alpha = 0.72f))
            .border(1.dp, SlateBorder.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun FileManagerActionDialog(
    dialog: FileManagerDialog,
    onDismiss: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onRename: (FileEntryItem, String) -> Unit,
    onDelete: (FileEntryItem, Boolean) -> Unit,
) {
    if (dialog is FileManagerDialog.None) return

    var input by remember(dialog) {
        mutableStateOf(
            when (dialog) {
                is FileManagerDialog.NewFolder -> "new-folder"
                is FileManagerDialog.NewFile -> "notes.md"
                is FileManagerDialog.Rename -> dialog.item.name
                else -> ""
            },
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SlatePanel,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.widthIn(min = 300.dp, max = 420.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                when (dialog) {
                    is FileManagerDialog.Properties -> {
                        val f = File(dialog.item.path)
                        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        Text("Properties", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        PropertyRow("Name", dialog.item.name)
                        PropertyRow("Type", if (dialog.item.isDirectory) "Directory" else (dialog.item.extension.uppercase().ifEmpty { "File" }))
                        PropertyRow("Size", if (dialog.item.isDirectory) "${f.list()?.size ?: 0} items" else "${dialog.item.sizeBytes} bytes (${humanSize(dialog.item.sizeBytes)})")
                        PropertyRow("Modified", fmt.format(Date(dialog.item.lastModifiedMs)))
                        PropertyRow("Permissions", "${if (f.canRead()) "r" else "-"}${if (f.canWrite()) "w" else "-"}${if (f.canExecute()) "x" else "-"}")
                        PropertyRow("Path", dialog.item.path)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricSky, contentColor = SlateObsidian),
                            ) { Text("Close") }
                        }
                    }
                    is FileManagerDialog.DeleteConfirm -> {
                        Text(
                            if (dialog.isPermanent) "Permanently Delete?" else "Move to Trash?",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (dialog.isPermanent) "This cannot be undone: ${dialog.item.name}"
                            else "Move '${dialog.item.name}' to the Trash folder?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onDelete(dialog.item, dialog.isPermanent) },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRose, contentColor = SlateObsidian),
                            ) { Text(if (dialog.isPermanent) "Delete" else "Move to Trash") }
                        }
                    }
                    else -> {
                        val title = when (dialog) {
                            is FileManagerDialog.NewFolder -> "New Folder"
                            is FileManagerDialog.NewFile -> "New File"
                            is FileManagerDialog.Rename -> "Rename ${dialog.item.name}"
                            else -> ""
                        }
                        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricSky,
                                unfocusedBorderColor = SlateBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = ElectricSky,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    when (dialog) {
                                        is FileManagerDialog.NewFolder -> onCreateFolder(input)
                                        is FileManagerDialog.NewFile -> onCreateFile(input)
                                        is FileManagerDialog.Rename -> onRename(dialog.item, input)
                                        else -> Unit
                                    }
                                },
                                enabled = input.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricSky, contentColor = SlateObsidian),
                            ) { Text("Confirm") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text("$label:", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(88.dp))
        Text(
            text = value,
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextPrimary),
            modifier = Modifier.weight(1f),
        )
    }
}

private fun fileIconFor(item: FileEntryItem): ImageVector = when {
    item.isDirectory -> Icons.Rounded.Folder
    item.extension in setOf("py", "js", "mjs", "kt", "kts", "java", "html", "css", "sh", "json") -> Icons.Rounded.Code
    else -> Icons.Rounded.Description
}

private fun fileTintFor(item: FileEntryItem): Color = when {
    item.isDirectory -> UbuntuAmber
    item.extension == "py" -> Color(0xFF61AFEF)
    item.extension in setOf("js", "mjs", "json") -> Color(0xFFE5C07B)
    item.extension in setOf("html", "htm") -> Color(0xFFE06C75)
    item.extension in setOf("kt", "kts") -> IndigoAccent
    item.extension == "md" -> TerminalEmerald
    else -> ElectricSky
}

private fun humanSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
}
