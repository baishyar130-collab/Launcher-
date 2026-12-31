package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.InstalledAppInfo
import com.example.model.TerminalEntry
import com.example.model.WorkspaceFileEntry
import com.example.system.AppLaunchMode
import com.example.system.DesktopWebAppCatalog
import com.example.system.DesktopWebAppSpec
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxFunction
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxType
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber
import java.io.File

@Composable
fun TerminalAppView(
    entries: List<TerminalEntry>,
    onRunCommand: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1A))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(entries) { entry ->
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "dev@android-linux",
                            style = monoStyle(TerminalEmerald, FontWeight.SemiBold),
                        )
                        Text(text = ":", style = monoStyle(TextMuted))
                        Text(text = "~", style = monoStyle(ElectricSky, FontWeight.SemiBold))
                        Text(text = "$ ", style = monoStyle(TextSecondary))
                        Text(text = entry.command, style = monoStyle(TextPrimary))
                    }
                    entry.output.forEach { line ->
                        Text(
                            text = line,
                            style = monoStyle(if (entry.isError) DangerRose else TextSecondary),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            color = SlateBorder.copy(alpha = 0.45f),
            modifier = Modifier.padding(vertical = 6.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "dev@android-linux", style = monoStyle(TerminalEmerald, FontWeight.SemiBold))
            Text(text = ":~$ ", style = monoStyle(ElectricSky))
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = monoStyle(TextPrimary),
                cursorBrush = SolidColor(TerminalEmerald),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (input.isNotBlank()) {
                            onRunCommand(input)
                            input = ""
                        }
                    },
                ),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onRunCommand(input)
                        input = ""
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Run command",
                    tint = TerminalEmerald,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun CodeEditorAppView(
    selectedFile: String,
    onSelectFile: (String) -> Unit,
) {
    val files = remember { listOf("Main.kt", "README.md", "workspace.sh") }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C1220)),
    ) {
        // Mini file explorer sidebar
        Column(
            modifier = Modifier
                .width(136.dp)
                .fillMaxHeight()
                .background(SlateObsidian)
                .padding(8.dp),
        ) {
            Text(
                text = "EXPLORER",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            files.forEach { file ->
                val active = file == selectedFile
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) ElectricSky.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectFile(file) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (file.endsWith(".kt")) Icons.Rounded.Code else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (file.endsWith(".kt")) IndigoAccent else ElectricSky,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = file,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        VerticalDivider(color = SlateBorder.copy(alpha = 0.5f))

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Editor tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(SlatePanel)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(Color(0xFF0C1220))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = selectedFile,
                        style = monoStyle(ElectricSky),
                    )
                }
            }

            // Code viewport
            val codeText = remember(selectedFile) { buildSampleCodeSnippet(selectedFile) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                codeText.forEachIndexed { idx, line ->
                    Row {
                        Text(
                            text = "${idx + 1}".padStart(2, ' '),
                            style = monoStyle(TextMuted),
                            modifier = Modifier.width(28.dp),
                        )
                        Text(text = line)
                    }
                }
            }

            // Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(Color(0xFF102A43))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Phase 1 Editor Shell · Ready", style = monoStyle(ElectricSky, FontWeight.Medium, 10f))
                Text("UTF-8 · LF · ${if (selectedFile.endsWith(".kt")) "Kotlin" else "Text"}", style = monoStyle(TextSecondary, FontWeight.Normal, 10f))
            }
        }
    }
}

@Composable
fun BrowserAppView() {
    val tabs = remember { mutableStateListOf("developer.android.com", "github.com") }
    var activeTab by remember { mutableIntStateOf(0) }
    var urlInput by remember(activeTab) { mutableStateOf("https://${tabs.getOrElse(activeTab) { "localhost:3000" }}") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateCanvas),
    ) {
        // Tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(SlateObsidian)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEachIndexed { idx, title ->
                val selected = idx == activeTab
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) SlateSurfaceElevated else SlateSurface.copy(alpha = 0.5f))
                        .clickable { activeTab = idx }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = if (selected) ElectricSky else TextMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) TextPrimary else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
            IconButton(
                onClick = {
                    tabs.add("localhost:3000")
                    activeTab = tabs.lastIndex
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New browser tab",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // URL / Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SlatePanel)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {}) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextMuted, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = {}) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = TextMuted, modifier = Modifier.size(18.dp))
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SlateCanvas)
                    .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = TerminalEmerald, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                BasicTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    textStyle = monoStyle(TextPrimary, FontWeight.Normal, 11.5f),
                    cursorBrush = SolidColor(ElectricSky),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            IconButton(onClick = {}) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

        // Ready state viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlatePanel,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth(0.88f),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BuiltInAppIconBadge(appId = com.example.model.AppId.BROWSER, size = 48.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Multi-Tab Browser Ready",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Phase 1 placeholder workspace. Full WebView engine, DevTools console, and local server preview connect in Phase 2.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("localhost:3000", "github.com", "kotlinlang.org").forEach { site ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SlateSurface)
                                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (!tabs.contains(site)) tabs.add(site)
                                        activeTab = tabs.indexOf(site)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(site, style = monoStyle(ElectricSky, FontWeight.Medium, 10.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FileManagerAppView(
    currentDirPath: String,
    entries: List<WorkspaceFileEntry>,
    hasAllFilesAccess: Boolean,
    onNavigateUp: () -> Unit,
    onNavigateSubdir: (String?) -> Unit,
    onOpenDirectory: (File) -> Unit,
    onCreateFolder: () -> Unit,
    onCreateFile: () -> Unit,
    onRequestStorageAccess: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateCanvas),
    ) {
        // Places sidebar
        Column(
            modifier = Modifier
                .width(126.dp)
                .fillMaxHeight()
                .background(SlateObsidian)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "PLACES",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            )
            listOf(
                "Home" to null,
                "Projects" to "projects",
                "Documents" to "documents",
                "Downloads" to "downloads",
            ).forEach { (label, sub) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateSubdir(sub) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (sub == null) Icons.Rounded.Home else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = if (sub == null) ElectricSky else UbuntuAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
            }
        }

        VerticalDivider(color = SlateBorder.copy(alpha = 0.55f))

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlatePanel)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Parent directory", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = currentDirPath.substringAfter("devdesk_home").ifEmpty { "~/" }.let { if (it.startsWith("/")) "~$it" else it },
                    style = monoStyle(TextPrimary, FontWeight.Medium, 11f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCreateFolder) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder", tint = UbuntuAmber, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onCreateFile) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = "New file", tint = ElectricSky, modifier = Modifier.size(18.dp))
                }
            }

            if (!hasAllFilesAccess) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UbuntuAmber.copy(alpha = 0.14f))
                        .clickable { onRequestStorageAccess() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = UbuntuAmber, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Showing sandbox workspace · Tap to grant All Files Access for /sdcard",
                        style = MaterialTheme.typography.labelSmall,
                        color = UbuntuAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(entries, key = { it.path }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SlateSurface.copy(alpha = 0.45f))
                            .clickable {
                                if (item.isDirectory) onOpenDirectory(File(item.path))
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                            contentDescription = null,
                            tint = if (item.isDirectory) UbuntuAmber else ElectricSky,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (item.isDirectory) "DIR" else "${item.sizeBytes} B",
                            style = monoStyle(TextMuted, FontWeight.Normal, 10f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InstalledAppsAppView(
    apps: List<InstalledAppInfo>,
    pinnedPackages: Set<String>,
    pinnedTaskbarPackages: Set<String> = emptySet(),
    desktopModePackages: Set<String> = emptySet(),
    onLaunchApp: (String) -> Unit,
    onLaunchAppWithMode: (String, AppLaunchMode, String?) -> Unit = { pkg, _, _ -> onLaunchApp(pkg) },
    onOpenDesktopWebApp: (DesktopWebAppSpec) -> Unit = {},
    onToggleDesktopMode: (String) -> Unit = {},
    onTogglePin: (InstalledAppInfo) -> Unit,
    onTogglePinTaskbar: (InstalledAppInfo) -> Unit = {},
    onRefresh: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showDesktopAllowedOnly by remember { mutableStateOf(false) }
    val filtered = remember(apps, query, showDesktopAllowedOnly, desktopModePackages) {
        val q = query.trim().lowercase()
        apps.filter { app ->
            val modeMatch = !showDesktopAllowedOnly || desktopModePackages.contains(app.packageName)
            val queryMatch = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            modeMatch && queryMatch
        }
    }
    val allowedCount = remember(apps, desktopModePackages) {
        apps.count { desktopModePackages.contains(it.packageName) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateCanvas)
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Filter installed packages…", style = MaterialTheme.typography.bodySmall, color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricSky, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricSky,
                    unfocusedBorderColor = SlateBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                ("All Apps (${apps.size})" to false),
                ("Desktop Allowed ($allowedCount)" to true),
            ).forEach { (label, onlyAllowed) ->
                val selected = showDesktopAllowedOnly == onlyAllowed
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) ElectricSky.copy(alpha = 0.2f) else SlateSurface)
                        .border(
                            1.dp,
                            if (selected) ElectricSky.copy(alpha = 0.7f) else SlateBorder.copy(alpha = 0.6f),
                            RoundedCornerShape(8.dp),
                        )
                        .clickable { showDesktopAllowedOnly = onlyAllowed }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) ElectricSky else TextSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "DESKTOP MODE",
                style = MaterialTheme.typography.labelSmall,
                color = TerminalEmerald.copy(alpha = 0.85f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (showDesktopAllowedOnly) {
                        "No apps have Desktop Mode enabled yet. Switch to 'All Apps' and toggle Desktop Mode ON."
                    } else {
                        "No matching installed apps found."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
        } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val pinnedDesktop = pinnedPackages.contains(app.packageName)
                val pinnedTaskbar = pinnedTaskbarPackages.contains(app.packageName)
                val isDesktopAllowed = desktopModePackages.contains(app.packageName)
                val webMatch = remember(app.packageName, app.label) {
                    DesktopWebAppCatalog.match(app.packageName, app.label)
                }
                var menuOpen by remember(app.packageName) { mutableStateOf(false) }

                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SlateSurface.copy(alpha = 0.55f))
                            .combinedClickable(
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { menuOpen = true },
                            )
                            .padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AndroidAppIconView(drawable = app.icon, contentDescription = app.label, size = 34.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (webMatch != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(TerminalEmerald.copy(alpha = 0.2f))
                                            .border(0.75.dp, TerminalEmerald.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                            .clickable { onOpenDesktopWebApp(webMatch) }
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = "WEB",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TerminalEmerald,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = buildString {
                                    append(if (isDesktopAllowed) "Desktop Mode ON" else "Standard Full-Screen")
                                    if (pinnedTaskbar) append(" · Taskbar")
                                },
                                style = monoStyle(if (isDesktopAllowed) TerminalEmerald else TextMuted, FontWeight.Normal, 10f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = isDesktopAllowed,
                            onCheckedChange = { onToggleDesktopMode(app.packageName) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SlateCanvas,
                                checkedTrackColor = TerminalEmerald,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SlateSurface,
                                uncheckedBorderColor = SlateBorder,
                            ),
                            modifier = Modifier.scale(0.78f),
                        )
                        IconButton(onClick = { onTogglePin(app) }) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (pinnedDesktop) "Unpin from desktop" else "Pin to desktop",
                                tint = if (pinnedDesktop) ElectricSky else TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = SlatePanel,
                    ) {
                        if (webMatch != null) {
                            DropdownMenuItem(
                                text = { Text("Desktop Web-App (${webMatch.label})", color = TerminalEmerald) },
                                leadingIcon = { Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = TerminalEmerald) },
                                onClick = {
                                    menuOpen = false
                                    onOpenDesktopWebApp(webMatch)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Open in Freeform Window", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null, tint = ElectricSky) },
                            onClick = {
                                menuOpen = false
                                onLaunchAppWithMode(app.packageName, AppLaunchMode.FREEFORM, app.label)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Open with Landscape Lock", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.ScreenLockLandscape, contentDescription = null, tint = UbuntuAmber) },
                            onClick = {
                                menuOpen = false
                                onLaunchAppWithMode(app.packageName, AppLaunchMode.LANDSCAPE_LOCK, app.label)
                            },
                        )
                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                        DropdownMenuItem(
                            text = { Text(if (pinnedDesktop) "Unpin from Desktop" else "Pin to Desktop", color = TextPrimary) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = if (pinnedDesktop) UbuntuAmber else ElectricSky,
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onTogglePin(app)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (pinnedTaskbar) "Unpin from Taskbar" else "Pin to Taskbar", color = TextPrimary) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Dock,
                                    contentDescription = null,
                                    tint = if (pinnedTaskbar) UbuntuAmber else ElectricSky,
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onTogglePinTaskbar(app)
                            },
                        )
                    }
                }
            }
        }
        }
    }
}

private fun monoStyle(
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    sizeSp: Float = 12f,
): TextStyle = TextStyle(
    fontFamily = JetBrainsMonoFontFamily,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = (sizeSp + 5f).sp,
    color = color,
)

private fun buildSampleCodeSnippet(fileName: String) = when (fileName) {
    "README.md" -> listOf(
        buildAnnotatedString { withStyle(SpanStyle(color = ElectricSky, fontWeight = FontWeight.Bold)) { append("# Hello DevDesk") } },
        buildAnnotatedString { withStyle(SpanStyle(color = TextSecondary)) { append("Developer-focused Linux desktop launcher on Android.") } },
        buildAnnotatedString { append("") },
        buildAnnotatedString { withStyle(SpanStyle(color = TerminalEmerald)) { append("## Shortcuts") } },
        buildAnnotatedString { withStyle(SpanStyle(color = TextPrimary)) { append("- Alt+Space : Toggle Applications Menu") } },
        buildAnnotatedString { withStyle(SpanStyle(color = TextPrimary)) { append("- Alt+1/2/3 : Switch Workspaces") } },
        buildAnnotatedString { withStyle(SpanStyle(color = TextPrimary)) { append("- Alt+T     : Launch Terminal") } },
        buildAnnotatedString { withStyle(SpanStyle(color = TextPrimary)) { append("- Alt+W     : Close Active Window") } },
    )
    "workspace.sh" -> listOf(
        buildAnnotatedString { withStyle(SpanStyle(color = SyntaxComment)) { append("#!/usr/bin/env bash") } },
        buildAnnotatedString {
            withStyle(SpanStyle(color = SyntaxKeyword)) { append("export ") }
            withStyle(SpanStyle(color = TextPrimary)) { append("EDITOR=") }
            withStyle(SpanStyle(color = SyntaxString)) { append("\"devdesk-code\"") }
        },
        buildAnnotatedString {
            withStyle(SpanStyle(color = SyntaxFunction)) { append("echo ") }
            withStyle(SpanStyle(color = SyntaxString)) { append("\"Workspace initialized.\"") }
        },
    )
    else -> listOf(
        buildAnnotatedString {
            withStyle(SpanStyle(color = SyntaxKeyword)) { append("package ") }
            withStyle(SpanStyle(color = TextPrimary)) { append("devdesk.hello") }
        },
        buildAnnotatedString { append("") },
        buildAnnotatedString {
            withStyle(SpanStyle(color = SyntaxKeyword)) { append("fun ") }
            withStyle(SpanStyle(color = SyntaxFunction)) { append("main") }
            withStyle(SpanStyle(color = TextPrimary)) { append("() {") }
        },
        buildAnnotatedString {
            withStyle(SpanStyle(color = TextPrimary)) { append("    ") }
            withStyle(SpanStyle(color = SyntaxKeyword)) { append("val ") }
            withStyle(SpanStyle(color = TextPrimary)) { append("env: ") }
            withStyle(SpanStyle(color = SyntaxType)) { append("String ") }
            withStyle(SpanStyle(color = TextPrimary)) { append("= ") }
            withStyle(SpanStyle(color = SyntaxString)) { append("\"Android Linux Desktop\"") }
        },
        buildAnnotatedString {
            withStyle(SpanStyle(color = TextPrimary)) { append("    ") }
            withStyle(SpanStyle(color = SyntaxFunction)) { append("println") }
            withStyle(SpanStyle(color = TextPrimary)) { append("(") }
            withStyle(SpanStyle(color = SyntaxString)) { append("\"DevDesk \$env ready.\"") }
            withStyle(SpanStyle(color = TextPrimary)) { append(")") }
        },
        buildAnnotatedString { withStyle(SpanStyle(color = TextPrimary)) { append("}") } },
    )
}
