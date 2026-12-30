package com.example.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange

enum class EditorLanguage(val badge: String, val displayName: String) {
    HTML("HTML", "HTML"),
    CSS("CSS", "CSS"),
    JAVASCRIPT("JS", "JavaScript"),
    PYTHON("PY", "Python"),
    KOTLIN("KT", "Kotlin"),
    JAVA("JAVA", "Java"),
    JSON("JSON", "JSON"),
    MARKDOWN("MD", "Markdown"),
    PLAIN("TXT", "Plain Text");

    val isWebPreviewable: Boolean
        get() = this == HTML || this == JAVASCRIPT

    companion object {
        fun fromFileName(fileName: String): EditorLanguage {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "html", "htm" -> HTML
                "css" -> CSS
                "js", "mjs", "cjs", "ts" -> JAVASCRIPT
                "py" -> PYTHON
                "kt", "kts" -> KOTLIN
                "java" -> JAVA
                "json" -> JSON
                "md", "markdown" -> MARKDOWN
                else -> PLAIN
            }
        }
    }
}

@Immutable
data class WorkspaceNode(
    val name: String,
    val path: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val depth: Int,
    val sizeBytes: Long,
    val isExpanded: Boolean = false,
)

@Immutable
data class OpenEditorTab(
    val filePath: String,
    val fileName: String,
    val content: String,
    val savedContent: String,
    val selection: TextRange = TextRange.Zero,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
) {
    val isDirty: Boolean get() = content != savedContent
    val language: EditorLanguage get() = EditorLanguage.fromFileName(fileName)
}

enum class EditorLogLevel {
    INFO,
    LOG,
    WARN,
    ERROR,
}

@Immutable
data class EditorConsoleLine(
    val id: String,
    val level: EditorLogLevel,
    val text: String,
)

enum class EditorOutputMode {
    HIDDEN,
    PREVIEW_WEB,
    CONSOLE,
}

sealed interface EditorDialogState {
    data object None : EditorDialogState
    data class NewFile(val parentPath: String) : EditorDialogState
    data class NewFolder(val parentPath: String) : EditorDialogState
    data class Rename(val node: WorkspaceNode) : EditorDialogState
    data class DeleteConfirm(val node: WorkspaceNode) : EditorDialogState
}
