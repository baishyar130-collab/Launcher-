package com.example.terminal

import androidx.compose.runtime.Immutable

enum class TerminalLineKind {
    PROMPT,
    STDOUT,
    STDERR,
    ASCII_ART,
    INFO,
}

@Immutable
data class TerminalOutputLine(
    val id: String,
    val kind: TerminalLineKind,
    val text: String,
    val promptDir: String? = null,
    val commandText: String? = null,
)

@Immutable
data class TerminalSession(
    val id: String,
    val title: String,
    val cwdPath: String,
    val lines: List<TerminalOutputLine> = emptyList(),
    val history: List<String> = emptyList(),
    val historyIndex: Int = -1,
    val isRunning: Boolean = false,
)

data class TerminalResult(
    val lines: List<TerminalOutputLine> = emptyList(),
    val newCwdPath: String? = null,
    val clearBuffer: Boolean = false,
    val launchTermuxFile: String? = null,
)
