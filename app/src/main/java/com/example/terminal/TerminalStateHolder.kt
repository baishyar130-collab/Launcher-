package com.example.terminal

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

class TerminalStateHolder(
    context: Context,
    private val onWorkspaceChanged: () -> Unit = {},
) {
    private val engine = TerminalEngine(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val sessions: SnapshotStateList<TerminalSession> = mutableStateListOf()
    var activeSessionId: String by mutableStateOf("")
        private set

    init {
        createSession(title = "Tab 1", initialDir = engine.workspaceRoot.absolutePath, printBanner = true)
    }

    val activeSession: TerminalSession?
        get() = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.firstOrNull()

    fun displayPath(cwdPath: String): String = engine.formatDisplayPath(cwdPath)

    fun createSession(
        title: String? = null,
        initialDir: String = engine.workspaceRoot.absolutePath,
        printBanner: Boolean = false,
    ): String {
        val id = "term_${UUID.randomUUID().toString().take(6)}"
        val tabTitle = title ?: "Tab ${sessions.size + 1}"
        val initialLines = if (printBanner) {
            listOf(
                TerminalOutputLine(
                    id = UUID.randomUUID().toString(),
                    kind = TerminalLineKind.INFO,
                    text = "DevDesk Linux Shell — type 'help' or 'neofetch'.",
                ),
            )
        } else {
            emptyList()
        }
        sessions.add(
            TerminalSession(
                id = id,
                title = tabTitle,
                cwdPath = initialDir,
                lines = initialLines,
            ),
        )
        activeSessionId = id
        return id
    }

    fun selectSession(id: String) {
        if (sessions.any { it.id == id }) {
            activeSessionId = id
        }
    }

    fun closeSession(id: String) {
        val idx = sessions.indexOfFirst { it.id == id }
        if (idx < 0) return
        sessions.removeAt(idx)
        if (sessions.isEmpty()) {
            createSession(title = "Tab 1")
        } else if (activeSessionId == id) {
            activeSessionId = sessions[(idx - 1).coerceAtLeast(0)].id
        }
    }

    fun openInDirectoryAndRun(dirPath: String, command: String? = null) {
        val active = activeSession ?: return
        updateSession(active.id) { it.copy(cwdPath = dirPath) }
        if (!command.isNullOrBlank()) {
            executeCommand(command, active.id)
        }
    }

    fun executeCommand(rawCommand: String, sessionId: String = activeSessionId) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return
        val session = sessions.firstOrNull { it.id == sessionId } ?: return
        val promptDir = engine.formatDisplayPath(session.cwdPath)

        val promptLine = TerminalOutputLine(
            id = UUID.randomUUID().toString(),
            kind = TerminalLineKind.PROMPT,
            text = cmd,
            promptDir = promptDir,
            commandText = cmd,
        )

        val updatedHistory = (session.history + cmd).takeLast(50)
        updateSession(sessionId) {
            it.copy(
                lines = (it.lines + promptLine).takeLast(300),
                history = updatedHistory,
                historyIndex = -1,
                isRunning = true,
            )
        }

        scope.launch {
            val result = engine.execute(
                rawCommand = cmd,
                cwdPath = session.cwdPath,
                history = updatedHistory,
                onStreamLine = { streamed ->
                    updateSession(sessionId) { cur ->
                        cur.copy(lines = (cur.lines + streamed).takeLast(300))
                    }
                },
            )
            updateSession(sessionId) { cur ->
                val nextLines = if (result.clearBuffer) {
                    emptyList()
                } else {
                    (cur.lines + result.lines).takeLast(300)
                }
                cur.copy(
                    lines = nextLines,
                    cwdPath = result.newCwdPath ?: cur.cwdPath,
                    isRunning = false,
                )
            }
            val verb = cmd.substringBefore(" ")
            if (verb in setOf("mkdir", "touch", "rm", "cp", "mv", "echo")) {
                onWorkspaceChanged()
            }
        }
    }

    fun cancelRunning(sessionId: String = activeSessionId) {
        engine.cancelActiveProcess()
        updateSession(sessionId) {
            it.copy(
                isRunning = false,
                lines = (it.lines + TerminalOutputLine(
                    id = UUID.randomUUID().toString(),
                    kind = TerminalLineKind.STDERR,
                    text = "^C",
                )).takeLast(300),
            )
        }
    }

    fun clearSession(sessionId: String = activeSessionId) {
        updateSession(sessionId) { it.copy(lines = emptyList()) }
    }

    fun navigateHistory(sessionId: String, up: Boolean): String? {
        val session = sessions.firstOrNull { it.id == sessionId } ?: return null
        if (session.history.isEmpty()) return null
        val nextIdx = if (up) {
            if (session.historyIndex < 0) session.history.lastIndex
            else (session.historyIndex - 1).coerceAtLeast(0)
        } else {
            if (session.historyIndex < 0) -1
            else if (session.historyIndex >= session.history.lastIndex) -1
            else session.historyIndex + 1
        }
        updateSession(sessionId) { it.copy(historyIndex = nextIdx) }
        return if (nextIdx < 0) "" else session.history[nextIdx]
    }

    fun autocomplete(sessionId: String, currentInput: String): String {
        val session = sessions.firstOrNull { it.id == sessionId } ?: return currentInput
        return engine.autocomplete(session.cwdPath, currentInput)
    }

    private fun updateSession(id: String, transform: (TerminalSession) -> TerminalSession) {
        val idx = sessions.indexOfFirst { it.id == id }
        if (idx >= 0) {
            sessions[idx] = transform(sessions[idx])
        }
    }

    fun dispose() {
        engine.cancelActiveProcess()
        scope.cancel()
    }
}

@Composable
fun rememberTerminalStateHolder(
    onWorkspaceChanged: () -> Unit = {},
): TerminalStateHolder {
    val context = LocalContext.current
    val holder = remember(context) { TerminalStateHolder(context, onWorkspaceChanged) }
    DisposableEffect(holder) {
        onDispose { holder.dispose() }
    }
    return holder
}
