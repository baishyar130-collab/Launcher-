package com.example.terminal

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class TerminalEngine(private val context: Context) {

    val workspaceRoot: File = File(context.filesDir, "workspace").apply {
        if (!exists()) mkdirs()
    }

    private val builtInNames = listOf(
        "ls", "cd", "pwd", "mkdir", "touch", "rm", "cp", "mv",
        "cat", "echo", "clear", "whoami", "uname", "neofetch",
        "help", "history", "python", "python3", "node", "run",
        "ping", "ps", "df", "getprop", "ip",
    )

    private var activeProcess: Process? = null
    private val dateFormat = SimpleDateFormat("MMM dd HH:mm", Locale.getDefault())

    fun formatDisplayPath(cwdPath: String): String {
        val root = workspaceRoot.absolutePath
        return when {
            cwdPath == root -> "~/workspace"
            cwdPath.startsWith("$root/") -> "~/workspace/${cwdPath.removePrefix("$root/")}"
            cwdPath.startsWith(context.filesDir.absolutePath) ->
                "~${cwdPath.removePrefix(context.filesDir.absolutePath)}"
            else -> cwdPath
        }
    }

    fun cancelActiveProcess() {
        runCatching {
            activeProcess?.destroyForcibly()
            activeProcess = null
        }
    }

    fun autocomplete(cwdPath: String, input: String): String {
        if (input.isBlank()) return input
        val parts = input.split(" ")
        if (parts.size == 1 && !input.contains("/")) {
            val prefix = parts[0]
            val match = builtInNames.firstOrNull { it.startsWith(prefix, ignoreCase = true) }
            if (match != null) return match
        }

        val lastToken = parts.last()
        val cwd = File(cwdPath).takeIf { it.exists() && it.isDirectory } ?: workspaceRoot
        val dirPrefix = if (lastToken.contains("/")) lastToken.substringBeforeLast("/") else ""
        val namePrefix = if (lastToken.contains("/")) lastToken.substringAfterLast("/") else lastToken
        val searchDir = if (dirPrefix.isEmpty()) cwd else resolveFile(cwd, dirPrefix)
        if (!searchDir.exists() || !searchDir.isDirectory) return input

        val matched = searchDir.listFiles()
            ?.firstOrNull { it.name.startsWith(namePrefix, ignoreCase = true) }
            ?: return input

        val completedToken = if (dirPrefix.isEmpty()) matched.name else "$dirPrefix/${matched.name}"
        val suffix = if (matched.isDirectory) "/" else ""
        return parts.dropLast(1).joinToString(" ").let { head ->
            if (head.isEmpty()) "$completedToken$suffix" else "$head $completedToken$suffix"
        }
    }

    suspend fun execute(
        rawCommand: String,
        cwdPath: String,
        history: List<String>,
        onStreamLine: ((TerminalOutputLine) -> Unit)? = null,
    ): TerminalResult {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return TerminalResult()

        val cwd = File(cwdPath).takeIf { it.exists() && it.isDirectory } ?: workspaceRoot
        val tokens = tokenize(cmd)
        if (tokens.isEmpty()) return TerminalResult()

        val name = tokens[0]
        val args = tokens.drop(1)

        return when (name) {
            "clear" -> TerminalResult(clearBuffer = true)
            "pwd" -> TerminalResult(lines = listOf(out(cwd.absolutePath)))
            "whoami" -> TerminalResult(lines = listOf(out("dev (android-uid:${android.os.Process.myUid()})")))
            "history" -> TerminalResult(
                lines = history.mapIndexed { idx, h -> out("  ${(idx + 1).toString().padStart(3)}  $h") },
            )
            "help" -> TerminalResult(lines = helpLines())
            "uname" -> TerminalResult(lines = listOf(unameLine(args.contains("-a") || args.contains("-all"))))
            "neofetch" -> TerminalResult(lines = neofetchLines())
            "ls" -> TerminalResult(lines = runLs(cwd, args))
            "cd" -> runCd(cwd, args)
            "mkdir" -> TerminalResult(lines = runMkdir(cwd, args))
            "touch" -> TerminalResult(lines = runTouch(cwd, args))
            "rm" -> TerminalResult(lines = runRm(cwd, args))
            "cp" -> TerminalResult(lines = runCp(cwd, args))
            "mv" -> TerminalResult(lines = runMv(cwd, args))
            "cat" -> TerminalResult(lines = runCat(cwd, args))
            "echo" -> TerminalResult(lines = runEcho(cwd, cmd, args))
            "node", "js" -> runJavaScriptFile(cwd, args)
            "python", "python3" -> runPythonFile(cwd, args)
            "run" -> runSmartFile(cwd, args)
            else -> runSystemShell(cwd, cmd, onStreamLine)
        }
    }

    private fun runLs(cwd: File, args: List<String>): List<TerminalOutputLine> {
        var showAll = false
        var longFormat = false
        val pathArgs = mutableListOf<String>()
        for (a in args) {
            if (a.startsWith("-") && a.length > 1) {
                if ('a' in a) showAll = true
                if ('l' in a) longFormat = true
            } else {
                pathArgs.add(a)
            }
        }
        val target = if (pathArgs.isEmpty()) cwd else resolveFile(cwd, pathArgs[0])
        if (!target.exists()) return listOf(err("ls: cannot access '${target.name}': No such file or directory"))
        if (target.isFile) {
            return listOf(out(formatFileEntry(target, longFormat)))
        }
        val files = target.listFiles()
            ?.filter { showAll || !it.name.startsWith(".") }
            ?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
            .orEmpty()

        if (files.isEmpty()) return listOf(info("(empty directory)"))
        return if (longFormat) {
            val header = info("total ${files.size}")
            listOf(header) + files.map { out(formatFileEntry(it, true)) }
        } else {
            listOf(out(files.joinToString("  ") { f -> if (f.isDirectory) "${f.name}/" else f.name }))
        }
    }

    private fun formatFileEntry(file: File, longFormat: Boolean): String {
        if (!longFormat) return if (file.isDirectory) "${file.name}/" else file.name
        val type = if (file.isDirectory) "d" else "-"
        val r = if (file.canRead()) "r" else "-"
        val w = if (file.canWrite()) "w" else "-"
        val x = if (file.canExecute()) "x" else "-"
        val sizeStr = if (file.isDirectory) "4.0K" else formatSize(file.length())
        val date = dateFormat.format(Date(file.lastModified()))
        val name = if (file.isDirectory) "${file.name}/" else file.name
        return "${type}${r}${w}${x}r--r--  ${sizeStr.padStart(7)}  $date  $name"
    }

    private fun runCd(cwd: File, args: List<String>): TerminalResult {
        val raw = args.firstOrNull() ?: "~"
        val target = when (raw) {
            "~", "~/workspace" -> workspaceRoot
            ".." -> cwd.parentFile ?: cwd
            else -> resolveFile(cwd, raw)
        }
        return if (target.exists() && target.isDirectory) {
            TerminalResult(newCwdPath = target.canonicalPath)
        } else {
            TerminalResult(lines = listOf(err("cd: $raw: No such directory")))
        }
    }

    private fun runMkdir(cwd: File, args: List<String>): List<TerminalOutputLine> {
        val parents = args.contains("-p")
        val names = args.filterNot { it.startsWith("-") }
        if (names.isEmpty()) return listOf(err("mkdir: missing operand"))
        val outLines = mutableListOf<TerminalOutputLine>()
        for (n in names) {
            val target = resolveFile(cwd, n)
            val ok = if (parents) target.mkdirs() else target.mkdir()
            if (!ok && !target.exists()) outLines.add(err("mkdir: cannot create directory '$n'"))
        }
        return outLines
    }

    private fun runTouch(cwd: File, args: List<String>): List<TerminalOutputLine> {
        if (args.isEmpty()) return listOf(err("touch: missing file operand"))
        val outLines = mutableListOf<TerminalOutputLine>()
        for (n in args) {
            val target = resolveFile(cwd, n)
            runCatching {
                target.parentFile?.mkdirs()
                if (target.exists()) target.setLastModified(System.currentTimeMillis())
                else target.createNewFile()
            }.onFailure {
                outLines.add(err("touch: cannot touch '$n': ${it.message}"))
            }
        }
        return outLines
    }

    private fun runRm(cwd: File, args: List<String>): List<TerminalOutputLine> {
        val flags = args.filter { it.startsWith("-") }.joinToString("")
        val recursive = 'r' in flags || 'R' in flags
        val force = 'f' in flags
        val targets = args.filterNot { it.startsWith("-") }
        if (targets.isEmpty()) return if (force) emptyList() else listOf(err("rm: missing operand"))

        val outLines = mutableListOf<TerminalOutputLine>()
        for (t in targets) {
            val file = resolveFile(cwd, t)
            if (!file.exists()) {
                if (!force) outLines.add(err("rm: cannot remove '$t': No such file or directory"))
                continue
            }
            if (file.canonicalPath == workspaceRoot.canonicalPath) {
                outLines.add(err("rm: refusing to remove workspace root"))
                continue
            }
            if (file.isDirectory && !recursive) {
                outLines.add(err("rm: cannot remove '$t': Is a directory (use -rf)"))
                continue
            }
            val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
            if (!ok && !force) outLines.add(err("rm: failed to remove '$t'"))
        }
        return outLines
    }

    private fun runCp(cwd: File, args: List<String>): List<TerminalOutputLine> {
        val recursive = args.any { it.startsWith("-") && ('r' in it || 'R' in it) }
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return listOf(err("cp: usage: cp [-r] <source> <dest>"))
        val src = resolveFile(cwd, paths[0])
        val dst = resolveFile(cwd, paths[1])
        if (!src.exists()) return listOf(err("cp: '${paths[0]}': No such file or directory"))
        if (src.isDirectory && !recursive) return listOf(err("cp: -r not specified; omitting directory '${paths[0]}'"))
        val finalDst = if (dst.exists() && dst.isDirectory) File(dst, src.name) else dst
        return runCatching {
            if (src.isDirectory) src.copyRecursively(finalDst, overwrite = true)
            else src.copyTo(finalDst, overwrite = true)
            emptyList<TerminalOutputLine>()
        }.getOrElse {
            listOf(err("cp: failed: ${it.message}"))
        }
    }

    private fun runMv(cwd: File, args: List<String>): List<TerminalOutputLine> {
        val paths = args.filterNot { it.startsWith("-") }
        if (paths.size < 2) return listOf(err("mv: usage: mv <source> <dest>"))
        val src = resolveFile(cwd, paths[0])
        val dst = resolveFile(cwd, paths[1])
        if (!src.exists()) return listOf(err("mv: '${paths[0]}': No such file or directory"))
        val finalDst = if (dst.exists() && dst.isDirectory) File(dst, src.name) else dst
        return if (src.renameTo(finalDst)) {
            emptyList()
        } else {
            runCatching {
                if (src.isDirectory) {
                    src.copyRecursively(finalDst, overwrite = true)
                    src.deleteRecursively()
                } else {
                    src.copyTo(finalDst, overwrite = true)
                    src.delete()
                }
                emptyList<TerminalOutputLine>()
            }.getOrElse {
                listOf(err("mv: failed: ${it.message}"))
            }
        }
    }

    private fun runCat(cwd: File, args: List<String>): List<TerminalOutputLine> {
        if (args.isEmpty()) return listOf(err("cat: missing file operand"))
        val outLines = mutableListOf<TerminalOutputLine>()
        for (a in args) {
            val f = resolveFile(cwd, a)
            when {
                !f.exists() -> outLines.add(err("cat: $a: No such file or directory"))
                f.isDirectory -> outLines.add(err("cat: $a: Is a directory"))
                else -> {
                    val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
                    if (lines.isEmpty()) outLines.add(info("(empty file)"))
                    else {
                        lines.take(80).forEach { outLines.add(out(it)) }
                        if (lines.size > 80) outLines.add(info("... (${lines.size - 80} more lines truncated)"))
                    }
                }
            }
        }
        return outLines
    }

    private fun runEcho(cwd: File, rawCmd: String, args: List<String>): List<TerminalOutputLine> {
        val afterEcho = rawCmd.removePrefix("echo").trimStart()
        val appendIdx = afterEcho.indexOf(">>")
        val writeIdx = if (appendIdx >= 0) -1 else afterEcho.indexOf(">")

        if (appendIdx >= 0 || writeIdx >= 0) {
            val op = if (appendIdx >= 0) ">>" else ">"
            val textPart = afterEcho.substringBefore(op).trim().removeSurrounding("\"").removeSurrounding("'")
            val filePart = afterEcho.substringAfter(op).trim()
            if (filePart.isEmpty()) return listOf(err("bash: syntax error near unexpected token 'newline'"))
            val target = resolveFile(cwd, filePart)
            return runCatching {
                target.parentFile?.mkdirs()
                if (appendIdx >= 0) target.appendText("$textPart\n")
                else target.writeText("$textPart\n")
                emptyList<TerminalOutputLine>()
            }.getOrElse { listOf(err("echo: ${it.message}")) }
        }
        val text = args.joinToString(" ").removeSurrounding("\"").removeSurrounding("'")
        return listOf(out(text))
    }

    private suspend fun runJavaScriptFile(cwd: File, args: List<String>): TerminalResult {
        val targetArg = args.firstOrNull() ?: return TerminalResult(
            lines = listOf(err("node: usage: node <file.js>")),
        )
        val file = resolveFile(cwd, targetArg)
        if (!file.exists() || !file.isFile) {
            return TerminalResult(lines = listOf(err("node: cannot find module '$targetArg'")))
        }
        val code = runCatching { file.readText() }.getOrElse {
            return TerminalResult(lines = listOf(err("node: read error: ${it.message}")))
        }

        val logs = java.util.Collections.synchronizedList(mutableListOf<TerminalOutputLine>())
        val done = CompletableDeferred<String?>()
        val evaluated = AtomicBoolean(false)
        var webViewRef: WebView? = null

        val wrapped = """
            (function() {
                try {
                    $code
                } catch (e) {
                    console.error(e.toString());
                }
            })();
        """.trimIndent()

        withContext(Dispatchers.Main) {
            val webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                        if (cm != null) {
                            val kind = when (cm.messageLevel()) {
                                ConsoleMessage.MessageLevel.ERROR -> TerminalLineKind.STDERR
                                ConsoleMessage.MessageLevel.WARNING -> TerminalLineKind.INFO
                                else -> TerminalLineKind.STDOUT
                            }
                            logs.add(line(kind, cm.message().orEmpty()))
                        }
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (evaluated.compareAndSet(false, true)) {
                            view?.evaluateJavascript(wrapped) { result ->
                                done.complete(result)
                            }
                        }
                    }
                }
            }
            webViewRef = webView
            webView.loadDataWithBaseURL("about:blank", "", "text/html", "UTF-8", null)
        }

        val returnVal = try {
            withTimeoutOrNull(4_000L) { done.await() }
        } finally {
            withContext(Dispatchers.Main) {
                runCatching { webViewRef?.stopLoading() }
                runCatching { webViewRef?.destroy() }
                webViewRef = null
            }
        }
        val resultLines = mutableListOf<TerminalOutputLine>()
        resultLines.add(info("[node] Executed ${file.name} via embedded JS engine"))
        synchronized(logs) { resultLines.addAll(logs) }
        if (returnVal == null && !done.isCompleted) {
            resultLines.add(err("[node] Execution timed out after 4s"))
        } else if (!returnVal.isNullOrBlank() && returnVal != "null") {
            resultLines.add(out("=> $returnVal"))
        }
        return TerminalResult(lines = resultLines)
    }

    private fun runPythonFile(cwd: File, args: List<String>): TerminalResult {
        val targetArg = args.firstOrNull() ?: return TerminalResult(
            lines = listOf(err("python: usage: python <file.py>")),
        )
        val file = resolveFile(cwd, targetArg)
        if (!file.exists() || !file.isFile) {
            return TerminalResult(lines = listOf(err("python: can't open file '$targetArg': No such file")))
        }
        val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
        val termuxInstalled = isPackageInstalled("com.termux")

        val output = mutableListOf<TerminalOutputLine>()
        output.add(info("[python] ${file.name} (${lines.size} lines, ${formatSize(file.length())})"))
        if (termuxInstalled) {
            output.add(out("Termux detected! Handing off execution intent for: ${file.absolutePath}"))
            runCatching {
                context.packageManager.getLaunchIntentForPackage("com.termux")?.let { intent ->
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }
        } else {
            output.add(info("Android does not bundle CPython. Install Termux for native python3 execution."))
            val printMatches = Regex("print\\((.+)\\)").findAll(lines.joinToString("\n"))
                .map { it.groupValues[1].trim() }
                .take(6)
                .toList()
            if (printMatches.isNotEmpty()) {
                output.add(out("Detected print() calls:"))
                printMatches.forEach { output.add(out("  -> print($it)")) }
            }
        }
        return TerminalResult(lines = output, launchTermuxFile = if (termuxInstalled) file.absolutePath else null)
    }

    private suspend fun runSmartFile(cwd: File, args: List<String>): TerminalResult {
        val arg = args.firstOrNull() ?: return TerminalResult(lines = listOf(err("run: usage: run <file>")))
        val ext = arg.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "js", "mjs" -> runJavaScriptFile(cwd, listOf(arg))
            "py" -> runPythonFile(cwd, listOf(arg))
            "sh" -> runSystemShell(cwd, "sh $arg", null)
            else -> TerminalResult(
                lines = listOf(
                    info("Use the Code Editor Preview button for .$ext files, or 'cat $arg' to inspect."),
                ),
            )
        }
    }

    private suspend fun runSystemShell(
        cwd: File,
        rawCmd: String,
        onStreamLine: ((TerminalOutputLine) -> Unit)?,
    ): TerminalResult = withContext(Dispatchers.IO) {
        // Prevent bare `ping host` from blocking indefinitely
        val adjustedCmd = if (rawCmd.startsWith("ping ") && !rawCmd.contains(" -c ")) {
            rawCmd.replaceFirst("ping ", "ping -c 4 ")
        } else {
            rawCmd
        }

        val collected = mutableListOf<TerminalOutputLine>()
        runCatching {
            val pb = ProcessBuilder("/system/bin/sh", "-c", adjustedCmd)
                .directory(cwd)
                .redirectErrorStream(true)
            val proc = pb.start()
            activeProcess = proc

            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            var lineCount = 0
            while (true) {
                val text = reader.readLine() ?: break
                val item = out(text)
                if (lineCount < 150) {
                    collected.add(item)
                    onStreamLine?.invoke(item)
                }
                lineCount++
                if (lineCount >= 150) {
                    proc.destroyForcibly()
                    val trunc = info("... output truncated at 150 lines")
                    collected.add(trunc)
                    onStreamLine?.invoke(trunc)
                    break
                }
            }
            val finished = proc.waitFor(8, TimeUnit.SECONDS)
            if (!finished) {
                proc.destroyForcibly()
                val timeoutLine = err("Process timed out after 8s (terminated).")
                collected.add(timeoutLine)
                onStreamLine?.invoke(timeoutLine)
            }
            activeProcess = null
        }.onFailure { ex ->
            activeProcess = null
            val e = err("sh: ${ex.message ?: "command failed"}")
            collected.add(e)
            onStreamLine?.invoke(e)
        }

        TerminalResult(lines = if (onStreamLine != null) emptyList() else collected)
    }

    private fun neofetchLines(): List<TerminalOutputLine> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mem)
        val totalMb = (mem.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val usedMb = ((mem.totalMem - mem.availMem) / (1024L * 1024L)).coerceAtLeast(0L)

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = stat.totalBytes / (1024L * 1024L * 1024L)
        val freeGb = stat.availableBytes / (1024L * 1024L * 1024L)
        val uptimeMin = SystemClock.elapsedRealtime() / 60_000L

        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        val cores = Runtime.getRuntime().availableProcessors()

        return listOf(
            ascii("        .--.         dev@android-linux"),
            ascii("       |o_o |        -----------------"),
            ascii("       |:_/ |        OS: DevDesk Linux (Android ${Build.VERSION.RELEASE} / SDK ${Build.VERSION.SDK_INT})"),
            ascii("      //   \\ \\       Host: ${Build.MANUFACTURER} ${Build.MODEL}"),
            ascii("     (|     | )      Kernel: Linux $abi"),
            ascii("    /'\\_   _/`\\      Uptime: ${uptimeMin / 60}h ${uptimeMin % 60}m"),
            ascii("    \\___)=(___/      CPU: $cores cores ($abi)"),
            ascii("                     Memory: ${usedMb}MiB / ${totalMb}MiB"),
            ascii("                     Disk: ${totalGb - freeGb}G / ${totalGb}G free: ${freeGb}G"),
            ascii("                     Battery: $pct%"),
        )
    }

    private fun unameLine(all: Boolean): TerminalOutputLine {
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        return if (all) {
            out("Linux android-devdesk ${Build.VERSION.RELEASE} #1 SMP PREEMPT ${Build.DISPLAY} $abi GNU/Linux")
        } else {
            out("Linux")
        }
    }

    private fun helpLines(): List<TerminalOutputLine> = listOf(
        info("Built-in Kotlin commands:"),
        out("  ls [-la] [dir]   List directory contents"),
        out("  cd <dir>         Change working directory (~, .., path)"),
        out("  pwd              Print current directory"),
        out("  mkdir [-p] <d>   Create directory"),
        out("  touch <file>     Create empty file or update timestamp"),
        out("  rm [-rf] <path>  Delete file or folder"),
        out("  cp [-r] <s> <d>  Copy file or directory"),
        out("  mv <s> <d>       Move or rename file/directory"),
        out("  cat <file>       Display file contents"),
        out("  echo <txt> [>f]  Print text or write/append to file"),
        out("  neofetch         Android/Linux ASCII system summary"),
        out("  uname -a         System kernel & architecture info"),
        out("  node <file.js>   Run JavaScript via embedded WebView engine"),
        out("  python <file.py> Inspect script or hand off to Termux"),
        out("  run <file>       Smart run by extension (.js, .py, .sh)"),
        out("  clear / history  Clear buffer / show command history"),
        info("Native shell (/system/bin/sh): ping, ps, df -h, getprop, ip addr, ..."),
    )

    private fun resolveFile(cwd: File, rawPath: String): File {
        return when {
            rawPath == "~" || rawPath == "~/workspace" -> workspaceRoot
            rawPath.startsWith("~/workspace/") -> File(workspaceRoot, rawPath.removePrefix("~/workspace/"))
            rawPath.startsWith("/") -> File(rawPath)
            else -> File(cwd, rawPath)
        }
    }

    private fun tokenize(cmd: String): List<String> {
        val list = mutableListOf<String>()
        val sb = StringBuilder()
        var inSingle = false
        var inDouble = false
        for (ch in cmd) {
            when {
                ch == '\'' && !inDouble -> inSingle = !inSingle
                ch == '"' && !inSingle -> inDouble = !inDouble
                ch.isWhitespace() && !inSingle && !inDouble -> {
                    if (sb.isNotEmpty()) {
                        list.add(sb.toString())
                        sb.clear()
                    }
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) list.add(sb.toString())
        return list
    }

    private fun isPackageInstalled(pkg: String): Boolean = runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    private fun formatSize(bytes: Long): String = when {
        bytes < 1024 -> "${bytes}B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1fK", bytes / 1024f)
        else -> String.format(Locale.US, "%.1fM", bytes / (1024f * 1024f))
    }

    private fun line(kind: TerminalLineKind, text: String) =
        TerminalOutputLine(id = UUID.randomUUID().toString(), kind = kind, text = text)

    private fun out(text: String) = line(TerminalLineKind.STDOUT, text)
    private fun err(text: String) = line(TerminalLineKind.STDERR, text)
    private fun info(text: String) = line(TerminalLineKind.INFO, text)
    private fun ascii(text: String) = line(TerminalLineKind.ASCII_ART, text)
}
