package com.example.files

import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.Locale

class FileManagerStateHolder(
    context: Context,
    private val onFilesChanged: () -> Unit = {},
) {
    val workspaceRoot: File = File(context.filesDir, "workspace").apply { mkdirs() }
    val projectsDir: File = File(workspaceRoot, "projects").apply { mkdirs() }
    val downloadsDir: File = File(workspaceRoot, "downloads").apply { mkdirs() }
    val desktopDir: File = File(workspaceRoot, "desktop").apply { mkdirs() }
    val trashDir: File = File(workspaceRoot, ".trash").apply { mkdirs() }

    val entries: SnapshotStateList<FileEntryItem> = mutableStateListOf()

    var currentDirPath: String by mutableStateOf(workspaceRoot.absolutePath)
        private set
    var activeBookmark: FileBookmark by mutableStateOf(FileBookmark.HOME_WORKSPACE)
        private set
    var viewMode: FileViewMode by mutableStateOf(FileViewMode.LIST)
    var searchQuery: String by mutableStateOf("")
    var clipboard: FileClipboard? by mutableStateOf(null)
        private set
    var dialogState: FileManagerDialog by mutableStateOf(FileManagerDialog.None)
    var contextMenuTarget: FileEntryItem? by mutableStateOf(null)
    var statusMessage: String? by mutableStateOf(null)

    val hasAllFilesAccess: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }

    val isInsideTrash: Boolean
        get() = currentDirPath == trashDir.absolutePath ||
            currentDirPath.startsWith("${trashDir.absolutePath}/")

    init {
        refresh()
    }

    fun refresh() {
        val dir = File(currentDirPath).takeIf { it.exists() && it.isDirectory } ?: workspaceRoot
        currentDirPath = dir.absolutePath
        val showHidden = dir.absolutePath == trashDir.absolutePath
        val list = dir.listFiles()
            ?.filter { showHidden || !it.name.startsWith(".") }
            ?.sortedWith(
                compareByDescending<File> { it.isDirectory }
                    .thenBy { it.name.lowercase(Locale.getDefault()) },
            )
            ?.map { f ->
                FileEntryItem(
                    name = f.name,
                    path = f.absolutePath,
                    isDirectory = f.isDirectory,
                    sizeBytes = if (f.isDirectory) 0L else f.length(),
                    lastModifiedMs = f.lastModified(),
                    extension = if (f.isDirectory) "" else f.extension.lowercase(Locale.ROOT),
                )
            }
            .orEmpty()
        entries.clear()
        entries.addAll(list)
    }

    fun navigateBookmark(bookmark: FileBookmark) {
        val target = when (bookmark) {
            FileBookmark.HOME_WORKSPACE -> workspaceRoot
            FileBookmark.PROJECTS -> projectsDir
            FileBookmark.DOWNLOADS -> downloadsDir
            FileBookmark.DESKTOP -> desktopDir
            FileBookmark.TRASH -> trashDir
            FileBookmark.EXTERNAL_STORAGE -> Environment.getExternalStorageDirectory()
        }
        activeBookmark = bookmark
        currentDirPath = target.absolutePath
        searchQuery = ""
        contextMenuTarget = null
        refresh()
    }

    fun navigateTo(path: String) {
        val target = File(path)
        if (!target.exists() || !target.isDirectory) return
        currentDirPath = target.absolutePath
        searchQuery = ""
        contextMenuTarget = null
        activeBookmark = when {
            target.absolutePath == trashDir.absolutePath -> FileBookmark.TRASH
            target.absolutePath == projectsDir.absolutePath -> FileBookmark.PROJECTS
            target.absolutePath == downloadsDir.absolutePath -> FileBookmark.DOWNLOADS
            target.absolutePath == desktopDir.absolutePath -> FileBookmark.DESKTOP
            target.absolutePath == workspaceRoot.absolutePath -> FileBookmark.HOME_WORKSPACE
            target.absolutePath.startsWith(Environment.getExternalStorageDirectory().absolutePath) ->
                FileBookmark.EXTERNAL_STORAGE
            else -> FileBookmark.HOME_WORKSPACE
        }
        refresh()
    }

    fun navigateUp() {
        val current = File(currentDirPath)
        val parent = current.parentFile ?: return
        val allowedRoots = listOfNotNull(
            workspaceRoot.absolutePath,
            if (hasAllFilesAccess) Environment.getExternalStorageDirectory().absolutePath else null,
        )
        if (allowedRoots.any { current.absolutePath == it }) return
        if (allowedRoots.any { parent.absolutePath.startsWith(it) || parent.absolutePath == it }) {
            navigateTo(parent.absolutePath)
        }
    }

    fun createFolder(rawName: String) {
        val name = sanitize(rawName) ?: return
        val target = File(File(currentDirPath), name)
        if (target.exists() || target.mkdirs()) {
            statusMessage = "Created folder $name"
            refresh()
            onFilesChanged()
        } else {
            statusMessage = "Could not create folder $name"
        }
        dialogState = FileManagerDialog.None
    }

    fun createFile(rawName: String) {
        val name = sanitize(rawName) ?: return
        val target = File(File(currentDirPath), name)
        runCatching {
            target.parentFile?.mkdirs()
            if (!target.exists()) target.createNewFile()
            statusMessage = "Created $name"
            refresh()
            onFilesChanged()
        }.onFailure {
            statusMessage = "Could not create $name"
        }
        dialogState = FileManagerDialog.None
    }

    fun renameItem(item: FileEntryItem, rawNewName: String) {
        val newName = sanitize(rawNewName) ?: return
        val oldFile = File(item.path)
        val newFile = File(oldFile.parentFile ?: workspaceRoot, newName)
        if (newFile.exists()) {
            statusMessage = "$newName already exists"
            dialogState = FileManagerDialog.None
            return
        }
        if (oldFile.renameTo(newFile)) {
            statusMessage = "Renamed to $newName"
            refresh()
            onFilesChanged()
        } else {
            statusMessage = "Rename failed"
        }
        dialogState = FileManagerDialog.None
    }

    fun copyToClipboard(item: FileEntryItem) {
        clipboard = FileClipboard(ClipboardOp.COPY, item.path, item.name)
        statusMessage = "Copied ${item.name}"
        contextMenuTarget = null
    }

    fun cutToClipboard(item: FileEntryItem) {
        clipboard = FileClipboard(ClipboardOp.CUT, item.path, item.name)
        statusMessage = "Cut ${item.name}"
        contextMenuTarget = null
    }

    fun pasteClipboard() {
        val cb = clipboard ?: return
        val src = File(cb.sourcePath)
        if (!src.exists()) {
            statusMessage = "Source no longer exists"
            clipboard = null
            return
        }
        val destDir = File(currentDirPath)
        var target = File(destDir, src.name)
        if (target.absolutePath == src.absolutePath && cb.op == ClipboardOp.COPY) {
            val base = src.nameWithoutExtension
            val ext = if (src.extension.isNotEmpty()) ".${src.extension}" else ""
            target = File(destDir, "${base}_copy$ext")
        }

        val ok = runCatching {
            if (src.isDirectory) {
                src.copyRecursively(target, overwrite = true)
                if (cb.op == ClipboardOp.CUT) src.deleteRecursively()
            } else {
                src.copyTo(target, overwrite = true)
                if (cb.op == ClipboardOp.CUT) src.delete()
            }
            true
        }.getOrDefault(false)

        if (ok) {
            statusMessage = "${if (cb.op == ClipboardOp.CUT) "Moved" else "Pasted"} ${target.name}"
            if (cb.op == ClipboardOp.CUT) clipboard = null
            refresh()
            onFilesChanged()
        } else {
            statusMessage = "Paste failed"
        }
    }

    fun deleteItem(item: FileEntryItem, permanent: Boolean) {
        val file = File(item.path)
        val ok = if (permanent || isInsideTrash) {
            if (file.isDirectory) file.deleteRecursively() else file.delete()
        } else {
            trashDir.mkdirs()
            val dest = File(trashDir, "${System.currentTimeMillis()}_${file.name}")
            file.renameTo(dest) || runCatching {
                if (file.isDirectory) {
                    file.copyRecursively(dest, overwrite = true)
                    file.deleteRecursively()
                } else {
                    file.copyTo(dest, overwrite = true)
                    file.delete()
                }
                true
            }.getOrDefault(false)
        }
        statusMessage = if (ok) {
            if (permanent || isInsideTrash) "Deleted ${item.name}" else "Moved ${item.name} to Trash"
        } else {
            "Delete failed"
        }
        dialogState = FileManagerDialog.None
        contextMenuTarget = null
        refresh()
        onFilesChanged()
    }

    fun emptyTrash() {
        trashDir.listFiles()?.forEach { f ->
            if (f.isDirectory) f.deleteRecursively() else f.delete()
        }
        statusMessage = "Trash emptied"
        refresh()
        onFilesChanged()
    }

    fun breadcrumbSegments(): List<Pair<String, String>> {
        val root = workspaceRoot.absolutePath
        if (currentDirPath.startsWith(root)) {
            val rel = currentDirPath.removePrefix(root).trim('/')
            val segs = mutableListOf("workspace" to root)
            if (rel.isNotEmpty()) {
                var acc = root
                for (part in rel.split('/')) {
                    acc = "$acc/$part"
                    segs.add(part to acc)
                }
            }
            return segs
        }
        val extRoot = Environment.getExternalStorageDirectory().absolutePath
        if (currentDirPath.startsWith(extRoot)) {
            val rel = currentDirPath.removePrefix(extRoot).trim('/')
            val segs = mutableListOf("storage" to extRoot)
            if (rel.isNotEmpty()) {
                var acc = extRoot
                for (part in rel.split('/')) {
                    acc = "$acc/$part"
                    segs.add(part to acc)
                }
            }
            return segs
        }
        return listOf(currentDirPath to currentDirPath)
    }

    private fun sanitize(raw: String): String? =
        raw.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_").ifEmpty { null }
}

@Composable
fun rememberFileManagerStateHolder(
    onFilesChanged: () -> Unit = {},
): FileManagerStateHolder {
    val context = LocalContext.current
    return remember(context) { FileManagerStateHolder(context, onFilesChanged) }
}
