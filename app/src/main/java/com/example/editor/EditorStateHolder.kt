package com.example.editor

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Root-scoped Code Editor state holder managing the dedicated real workspace
 * directory (`context.filesDir/workspace`), multi-file tabs, undo/redo stacks,
 * auto-indentation, live HTML/JS preview payload, and integrated output console.
 */
class EditorStateHolder(context: Context) {

    val workspaceRoot: File = File(context.filesDir, "workspace").apply {
        if (!exists()) {
            mkdirs()
        }
        seedStarterFiles(this)
    }

    val treeNodes: SnapshotStateList<WorkspaceNode> = mutableStateListOf()
    val openTabs: SnapshotStateList<OpenEditorTab> = mutableStateListOf()
    val consoleLines: SnapshotStateList<EditorConsoleLine> = mutableStateListOf()
    private val expandedFolders = mutableStateMapOf<String, Boolean>()

    var activeTabPath: String by mutableStateOf("")
        private set

    var isSidebarOpen: Boolean by mutableStateOf(true)
    var outputMode: EditorOutputMode by mutableStateOf(EditorOutputMode.HIDDEN)
    var dialogState: EditorDialogState by mutableStateOf(EditorDialogState.None)
    var previewHtmlContent: String by mutableStateOf("")
        private set
    var previewVersion: Int by mutableIntStateOf(0)
        private set
    var statusMessage: String? by mutableStateOf(null)

    init {
        expandedFolders[workspaceRoot.absolutePath] = true
        refreshTree()
        val defaultFile = File(workspaceRoot, "index.html")
        if (defaultFile.exists()) {
            openFile(defaultFile.absolutePath)
        }
        val secondFile = File(workspaceRoot, "App.kt")
        if (secondFile.exists()) {
            openFile(secondFile.absolutePath, focus = false)
        }
    }

    val activeTab: OpenEditorTab?
        get() = openTabs.firstOrNull { it.filePath == activeTabPath } ?: openTabs.firstOrNull()

    fun refreshTree() {
        val result = mutableListOf<WorkspaceNode>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles()
                ?.sortedWith(
                    compareByDescending<File> { it.isDirectory }
                        .thenBy { it.name.lowercase(Locale.getDefault()) },
                )
                .orEmpty()
            for (child in children) {
                val expanded = expandedFolders[child.absolutePath] ?: false
                val rel = child.relativeTo(workspaceRoot).path
                result.add(
                    WorkspaceNode(
                        name = child.name,
                        path = child.absolutePath,
                        relativePath = rel,
                        isDirectory = child.isDirectory,
                        depth = depth,
                        sizeBytes = if (child.isDirectory) 0L else child.length(),
                        isExpanded = expanded,
                    ),
                )
                if (child.isDirectory && expanded) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(workspaceRoot, 0)
        treeNodes.clear()
        treeNodes.addAll(result)
    }

    fun toggleFolder(path: String) {
        expandedFolders[path] = !(expandedFolders[path] ?: false)
        refreshTree()
    }

    fun openFile(path: String, focus: Boolean = true) {
        val file = File(path)
        if (!file.exists() || file.isDirectory) return

        val existing = openTabs.firstOrNull { it.filePath == file.absolutePath }
        if (existing != null) {
            if (focus) activeTabPath = existing.filePath
            return
        }

        val text = runCatching { file.readText() }.getOrDefault("")
        val tab = OpenEditorTab(
            filePath = file.absolutePath,
            fileName = file.name,
            content = text,
            savedContent = text,
        )
        openTabs.add(tab)
        if (focus || activeTabPath.isEmpty()) {
            activeTabPath = tab.filePath
        }
    }

    fun selectTab(path: String) {
        if (openTabs.any { it.filePath == path }) {
            activeTabPath = path
        }
    }

    fun closeTab(path: String) {
        val idx = openTabs.indexOfFirst { it.filePath == path }
        if (idx < 0) return
        openTabs.removeAt(idx)
        if (activeTabPath == path) {
            activeTabPath = openTabs.getOrNull((idx - 1).coerceAtLeast(0))?.filePath.orEmpty()
        }
    }

    fun onEditorValueChanged(newText: String, newSelection: TextRange) {
        val idx = openTabs.indexOfFirst { it.filePath == activeTabPath }
        if (idx < 0) return
        val tab = openTabs[idx]

        // Apply smart auto-indentation when user presses Enter
        val (processedText, processedSelection) = applyAutoIndentIfNeeded(
            oldText = tab.content,
            newText = newText,
            newSelection = newSelection,
        )

        val textChanged = processedText != tab.content
        val nextUndo = if (textChanged) {
            (tab.undoStack + tab.content).takeLast(60)
        } else {
            tab.undoStack
        }
        val nextRedo = if (textChanged) emptyList() else tab.redoStack

        openTabs[idx] = tab.copy(
            content = processedText,
            selection = processedSelection,
            undoStack = nextUndo,
            redoStack = nextRedo,
        )
    }

    fun insertSymbol(symbol: String) {
        val idx = openTabs.indexOfFirst { it.filePath == activeTabPath }
        if (idx < 0) return
        val tab = openTabs[idx]

        val start = tab.selection.min.coerceIn(0, tab.content.length)
        val end = tab.selection.max.coerceIn(0, tab.content.length)
        val selected = tab.content.substring(start, end)

        val insertion: String
        val cursorOffsetFromStart: Int
        when (symbol) {
            "Tab" -> {
                insertion = "    "
                cursorOffsetFromStart = 4
            }
            "{ }" -> {
                insertion = "{$selected}"
                cursorOffsetFromStart = if (selected.isEmpty()) 1 else insertion.length
            }
            "( )" -> {
                insertion = "($selected)"
                cursorOffsetFromStart = if (selected.isEmpty()) 1 else insertion.length
            }
            "[ ]" -> {
                insertion = "[$selected]"
                cursorOffsetFromStart = if (selected.isEmpty()) 1 else insertion.length
            }
            "< >" -> {
                insertion = "<$selected>"
                cursorOffsetFromStart = if (selected.isEmpty()) 1 else insertion.length
            }
            "\" \"" -> {
                insertion = "\"$selected\""
                cursorOffsetFromStart = if (selected.isEmpty()) 1 else insertion.length
            }
            "' '" -> {
                insertion = "'$selected'"
                cursorOffsetFromStart = if (selected.isEmpty()) 1 else insertion.length
            }
            else -> {
                insertion = symbol
                cursorOffsetFromStart = insertion.length
            }
        }

        val updated = buildString {
            append(tab.content, 0, start)
            append(insertion)
            append(tab.content, end, tab.content.length)
        }
        val newCursor = (start + cursorOffsetFromStart).coerceIn(0, updated.length)

        openTabs[idx] = tab.copy(
            content = updated,
            selection = TextRange(newCursor),
            undoStack = (tab.undoStack + tab.content).takeLast(60),
            redoStack = emptyList(),
        )
    }

    fun undo() {
        val idx = openTabs.indexOfFirst { it.filePath == activeTabPath }
        if (idx < 0) return
        val tab = openTabs[idx]
        if (tab.undoStack.isEmpty()) return
        val previous = tab.undoStack.last()
        openTabs[idx] = tab.copy(
            content = previous,
            selection = TextRange(previous.length.coerceAtMost(tab.selection.end)),
            undoStack = tab.undoStack.dropLast(1),
            redoStack = (tab.redoStack + tab.content).takeLast(60),
        )
    }

    fun redo() {
        val idx = openTabs.indexOfFirst { it.filePath == activeTabPath }
        if (idx < 0) return
        val tab = openTabs[idx]
        if (tab.redoStack.isEmpty()) return
        val next = tab.redoStack.last()
        openTabs[idx] = tab.copy(
            content = next,
            selection = TextRange(next.length.coerceAtMost(tab.selection.end)),
            undoStack = (tab.undoStack + tab.content).takeLast(60),
            redoStack = tab.redoStack.dropLast(1),
        )
    }

    fun saveActiveFile(): Boolean {
        val idx = openTabs.indexOfFirst { it.filePath == activeTabPath }
        if (idx < 0) return false
        val tab = openTabs[idx]
        return runCatching {
            val file = File(tab.filePath)
            file.parentFile?.mkdirs()
            file.writeText(tab.content)
            openTabs[idx] = tab.copy(savedContent = tab.content)
            statusMessage = "Saved ${tab.fileName}"
            refreshTree()
            true
        }.getOrElse { err ->
            statusMessage = "Save failed: ${err.message}"
            false
        }
    }

    fun createFile(parentPath: String, rawName: String) {
        val safeName = sanitizeName(rawName) ?: return
        val target = File(File(parentPath), safeName)
        runCatching {
            target.parentFile?.mkdirs()
            if (!target.exists()) {
                target.writeText(starterTemplateFor(safeName))
            }
            expandedFolders[parentPath] = true
            refreshTree()
            openFile(target.absolutePath, focus = true)
            statusMessage = "Created $safeName"
        }.onFailure {
            statusMessage = "Failed to create $safeName"
        }
        dialogState = EditorDialogState.None
    }

    fun createFolder(parentPath: String, rawName: String) {
        val safeName = sanitizeName(rawName) ?: return
        val target = File(File(parentPath), safeName)
        if (target.exists() || target.mkdirs()) {
            expandedFolders[parentPath] = true
            expandedFolders[target.absolutePath] = true
            refreshTree()
            statusMessage = "Created folder $safeName"
        } else {
            statusMessage = "Failed to create folder"
        }
        dialogState = EditorDialogState.None
    }

    fun renameNode(node: WorkspaceNode, rawNewName: String) {
        val safeName = sanitizeName(rawNewName) ?: return
        val oldFile = File(node.path)
        val newFile = File(oldFile.parentFile ?: workspaceRoot, safeName)
        if (newFile.exists()) {
            statusMessage = "$safeName already exists"
            dialogState = EditorDialogState.None
            return
        }
        if (oldFile.renameTo(newFile)) {
            val oldPrefix = oldFile.absolutePath
            val newPrefix = newFile.absolutePath
            for (i in openTabs.indices) {
                val tab = openTabs[i]
                if (tab.filePath == oldPrefix) {
                    openTabs[i] = tab.copy(filePath = newPrefix, fileName = newFile.name)
                    if (activeTabPath == oldPrefix) activeTabPath = newPrefix
                } else if (node.isDirectory && tab.filePath.startsWith("$oldPrefix/")) {
                    val updatedPath = newPrefix + tab.filePath.removePrefix(oldPrefix)
                    openTabs[i] = tab.copy(filePath = updatedPath)
                    if (activeTabPath == tab.filePath) activeTabPath = updatedPath
                }
            }
            refreshTree()
            statusMessage = "Renamed to $safeName"
        } else {
            statusMessage = "Rename failed"
        }
        dialogState = EditorDialogState.None
    }

    fun deleteNode(node: WorkspaceNode) {
        val target = File(node.path)
        val deleted = if (target.isDirectory) target.deleteRecursively() else target.delete()
        if (deleted) {
            val prefix = target.absolutePath
            val toClose = openTabs.filter {
                it.filePath == prefix || (node.isDirectory && it.filePath.startsWith("$prefix/"))
            }.map { it.filePath }
            toClose.forEach { closeTab(it) }
            refreshTree()
            statusMessage = "Deleted ${node.name}"
        } else {
            statusMessage = "Delete failed"
        }
        dialogState = EditorDialogState.None
    }

    fun buildPreviewHtmlForActiveTab(): String? {
        val tab = activeTab ?: return null
        return when (tab.language) {
            EditorLanguage.HTML -> inlineLocalAssets(tab.content, File(tab.filePath).parentFile ?: workspaceRoot)
            EditorLanguage.JAVASCRIPT -> wrapJsInRunnerHtml(tab.fileName, tab.content)
            else -> null
        }
    }

    fun runOrPreviewActiveFile() {
        val tab = activeTab ?: return
        saveActiveFile()
        consoleLines.clear()

        when (tab.language) {
            EditorLanguage.HTML, EditorLanguage.JAVASCRIPT -> {
                val html = buildPreviewHtmlForActiveTab().orEmpty()
                previewHtmlContent = html
                previewVersion++
                outputMode = EditorOutputMode.PREVIEW_WEB
                appendConsole(EditorLogLevel.INFO, "Live preview started for ${tab.fileName}")
            }
            EditorLanguage.JSON -> {
                outputMode = EditorOutputMode.CONSOLE
                val trimmed = tab.content.trim()
                val valid = (trimmed.startsWith("{") && trimmed.endsWith("}")) ||
                    (trimmed.startsWith("[") && trimmed.endsWith("]"))
                appendConsole(
                    if (valid) EditorLogLevel.LOG else EditorLogLevel.WARN,
                    if (valid) "JSON check passed (${tab.content.lines().size} lines)."
                    else "JSON warning: expected root object {...} or array [...].",
                )
            }
            EditorLanguage.PYTHON -> {
                outputMode = EditorOutputMode.CONSOLE
                appendConsole(EditorLogLevel.INFO, "File saved: ${tab.filePath}")
                appendConsole(EditorLogLevel.LOG, "Ready: ${tab.content.lines().size} lines of Python.")
                appendConsole(EditorLogLevel.INFO, "Tap 'Run in Linux Terminal' to execute or inspect via shell.")
            }
            EditorLanguage.KOTLIN, EditorLanguage.JAVA -> {
                outputMode = EditorOutputMode.CONSOLE
                appendConsole(EditorLogLevel.INFO, "File saved: ${tab.filePath}")
                appendConsole(EditorLogLevel.LOG, "Syntax check ready (${tab.content.lines().size} lines of ${tab.language.displayName}).")
                appendConsole(EditorLogLevel.INFO, "Tap 'Run in Linux Terminal' to pass this file to the Terminal.")
            }
            else -> {
                outputMode = EditorOutputMode.CONSOLE
                appendConsole(EditorLogLevel.INFO, "Saved ${tab.fileName} (${tab.content.length} bytes).")
            }
        }
    }

    fun appendConsole(level: EditorLogLevel, text: String) {
        if (consoleLines.size >= 150) {
            consoleLines.removeAt(0)
        }
        consoleLines.add(
            EditorConsoleLine(
                id = UUID.randomUUID().toString(),
                level = level,
                text = text,
            ),
        )
    }

    fun clearConsole() {
        consoleLines.clear()
    }

    private fun applyAutoIndentIfNeeded(
        oldText: String,
        newText: String,
        newSelection: TextRange,
    ): Pair<String, TextRange> {
        val diff = newText.length - oldText.length
        if (diff != 1) return newText to newSelection
        val cursor = newSelection.start
        if (cursor <= 0 || cursor > newText.length || newText[cursor - 1] != '\n') {
            return newText to newSelection
        }
        val prevLineStart = newText.lastIndexOf('\n', cursor - 2).let { if (it < 0) 0 else it + 1 }
        val prevLine = newText.substring(prevLineStart, cursor - 1)
        val baseIndent = prevLine.takeWhile { it == ' ' || it == '\t' }
        val trimmed = prevLine.trimEnd()
        val extraIndent = if (trimmed.endsWith("{") || trimmed.endsWith(":") || trimmed.endsWith("(")) {
            "    "
        } else {
            ""
        }
        val indent = baseIndent + extraIndent
        if (indent.isEmpty()) return newText to newSelection
        val updated = buildString {
            append(newText, 0, cursor)
            append(indent)
            append(newText, cursor, newText.length)
        }
        return updated to TextRange(cursor + indent.length)
    }

    private fun inlineLocalAssets(html: String, baseDir: File): String {
        var result = html
        // Inline local <script src="script.js"></script>
        val scriptRegex = Regex("<script\\s+src=[\"']([^\"']+)[\"']\\s*>\\s*</script>", RegexOption.IGNORE_CASE)
        result = scriptRegex.replace(result) { m ->
            val src = m.groupValues[1]
            if (src.startsWith("http://") || src.startsWith("https://")) {
                m.value
            } else {
                val local = File(baseDir, src)
                if (local.exists() && local.isFile) {
                    val content = openTabs.firstOrNull { it.filePath == local.absolutePath }?.content
                        ?: local.readText()
                    "<script>\n$content\n</script>"
                } else {
                    m.value
                }
            }
        }
        // Inline local <link rel="stylesheet" href="style.css">
        val cssRegex = Regex("<link[^>]*href=[\"']([^\"']+\\.css)[\"'][^>]*>", RegexOption.IGNORE_CASE)
        result = cssRegex.replace(result) { m ->
            val href = m.groupValues[1]
            if (href.startsWith("http://") || href.startsWith("https://")) {
                m.value
            } else {
                val local = File(baseDir, href)
                if (local.exists() && local.isFile) {
                    val content = openTabs.firstOrNull { it.filePath == local.absolutePath }?.content
                        ?: local.readText()
                    "<style>\n$content\n</style>"
                } else {
                    m.value
                }
            }
        }
        return result
    }

    private fun wrapJsInRunnerHtml(title: String, jsCode: String): String = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            body { background:#181B22; color:#ABB2BF; font-family:monospace; padding:16px; margin:0; }
            h3 { color:#61AFEF; margin:0 0 8px 0; font-size:14px; }
            #out { white-space:pre-wrap; font-size:13px; line-height:1.5; }
            .err { color:#E06C75; }
          </style>
        </head>
        <body>
          <h3>JS Runner — $title</h3>
          <div id="out"></div>
          <script>
            const out = document.getElementById('out');
            const origLog = console.log;
            console.log = (...args) => {
              origLog(...args);
              out.textContent += args.map(a => typeof a === 'object' ? JSON.stringify(a, null, 2) : String(a)).join(' ') + '\n';
            };
            try {
              $jsCode
            } catch (e) {
              console.error(e.toString());
              out.innerHTML += '<span class="err">' + e.toString() + '</span>\n';
            }
          </script>
        </body>
        </html>
    """.trimIndent()

    private fun sanitizeName(raw: String): String? {
        val cleaned = raw.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        return cleaned.ifEmpty { null }
    }

    private fun starterTemplateFor(fileName: String): String = when (EditorLanguage.fromFileName(fileName)) {
        EditorLanguage.HTML -> "<!DOCTYPE html>\n<html>\n<head>\n    <meta charset=\"utf-8\">\n    <title>$fileName</title>\n</head>\n<body>\n    <h1>Hello DevDesk</h1>\n</body>\n</html>\n"
        EditorLanguage.CSS -> "body {\n    background: #282C34;\n    color: #ABB2BF;\n}\n"
        EditorLanguage.JAVASCRIPT -> "console.log(\"Running $fileName\");\n"
        EditorLanguage.PYTHON -> "def main():\n    print(\"Hello from $fileName\")\n\nif __name__ == \"__main__\":\n    main()\n"
        EditorLanguage.KOTLIN -> "fun main() {\n    println(\"Hello from $fileName\")\n}\n"
        EditorLanguage.JSON -> "{\n    \"name\": \"devdesk-project\",\n    \"version\": \"1.0.0\"\n}\n"
        EditorLanguage.MARKDOWN -> "# $fileName\n\nWrite notes here.\n"
        else -> ""
    }

    private fun seedStarterFiles(root: File) {
        val indexHtml = File(root, "index.html")
        if (!indexHtml.exists()) {
            indexHtml.writeText(
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="utf-8" />
                    <title>DevDesk Live Preview</title>
                    <style>
                        body {
                            background: #181c24;
                            color: #e6edf3;
                            font-family: system-ui, -apple-system, sans-serif;
                            display: flex;
                            flex-direction: column;
                            align-items: center;
                            justify-content: center;
                            min-height: 85vh;
                            margin: 0;
                        }
                        .card {
                            background: #212630;
                            border: 1px solid #3a3f4b;
                            border-radius: 14px;
                            padding: 20px 28px;
                            text-align: center;
                        }
                        h2 { color: #61afef; margin: 0 0 8px 0; }
                        button {
                            margin-top: 12px;
                            background: #98c379;
                            color: #181c24;
                            border: none;
                            border-radius: 8px;
                            padding: 10px 18px;
                            font-weight: 600;
                            cursor: pointer;
                        }
                    </style>
                </head>
                <body>
                    <div class="card">
                        <h2>Hello DevDesk</h2>
                        <p id="status">Interactive HTML/JS preview ready.</p>
                        <button onclick="bump()">Clicks: <span id="count">0</span></button>
                    </div>
                    <script src="script.js"></script>
                </body>
                </html>
                """.trimIndent() + "\n",
            )
        }

        val scriptJs = File(root, "script.js")
        if (!scriptJs.exists()) {
            scriptJs.writeText(
                """
                let clicks = 0;

                function bump() {
                    clicks += 1;
                    const el = document.getElementById("count");
                    if (el) el.textContent = String(clicks);
                    console.log("Counter updated:", clicks);
                }

                console.log("DevDesk workspace script.js loaded.");
                """.trimIndent() + "\n",
            )
        }

        val mainPy = File(root, "main.py")
        if (!mainPy.exists()) {
            mainPy.writeText(
                """
                # Starter Python script inside DevDesk workspace
                def fibonacci(n):
                    a, b = 0, 1
                    result = []
                    for _ in range(n):
                        result.append(a)
                        a, b = b, a + b
                    return result

                if __name__ == "__main__":
                    seq = fibonacci(8)
                    print("Fibonacci:", seq)
                """.trimIndent() + "\n",
            )
        }

        val appKt = File(root, "App.kt")
        if (!appKt.exists()) {
            appKt.writeText(
                """
                package devdesk.sample

                // Starter Kotlin module
                data class Project(val name: String, val language: String)

                fun main() {
                    val project = Project(name = "DevDesk", language = "Kotlin")
                    println("Building ${'$'}{project.name} with ${'$'}{project.language}!")
                }
                """.trimIndent() + "\n",
            )
        }
    }
}

@Composable
fun rememberEditorStateHolder(): EditorStateHolder {
    val context = LocalContext.current
    return remember(context) { EditorStateHolder(context) }
}
