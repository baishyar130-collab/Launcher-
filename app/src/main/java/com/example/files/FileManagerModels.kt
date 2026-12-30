package com.example.files

import androidx.compose.runtime.Immutable

enum class FileBookmark(val label: String) {
    HOME_WORKSPACE("Home"),
    PROJECTS("Projects"),
    DOWNLOADS("Downloads"),
    DESKTOP("Desktop"),
    TRASH("Trash"),
    EXTERNAL_STORAGE("Storage"),
}

enum class FileViewMode {
    GRID,
    LIST,
}

enum class ClipboardOp {
    COPY,
    CUT,
}

@Immutable
data class FileClipboard(
    val op: ClipboardOp,
    val sourcePath: String,
    val sourceName: String,
)

@Immutable
data class FileEntryItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val extension: String,
)

sealed interface FileManagerDialog {
    data object None : FileManagerDialog
    data object NewFolder : FileManagerDialog
    data object NewFile : FileManagerDialog
    data class Rename(val item: FileEntryItem) : FileManagerDialog
    data class DeleteConfirm(val item: FileEntryItem, val isPermanent: Boolean) : FileManagerDialog
    data class Properties(val item: FileEntryItem) : FileManagerDialog
}
