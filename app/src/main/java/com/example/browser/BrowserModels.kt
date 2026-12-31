package com.example.browser

import androidx.compose.runtime.Immutable
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

const val DESKTOP_CHROME_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

const val HOME_URL = "https://www.google.com"

@Immutable
data class BrowserTab(
    val id: String,
    val title: String = "New Tab",
    val url: String = HOME_URL,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isFrozen: Boolean = false,
    val isDesktopMode: Boolean = true,
)

enum class ConsoleLogLevel(val label: String) {
    LOG("LOG"),
    INFO("INFO"),
    WARNING("WARN"),
    ERROR("ERR"),
    DEBUG("DBG"),
}

@Immutable
data class ConsoleLogEntry(
    val id: String,
    val tabId: String,
    val level: ConsoleLogLevel,
    val message: String,
    val source: String,
    val lineNumber: Int,
    val timestamp: String,
)

@Immutable
data class BookmarkItem(
    val label: String,
    val url: String,
)

val DeveloperBookmarks: List<BookmarkItem> = listOf(
    BookmarkItem("Google AI Studio", "https://aistudio.google.com"),
    BookmarkItem("GitHub", "https://github.com"),
    BookmarkItem("Gmail", "https://mail.google.com"),
    BookmarkItem("YouTube", "https://www.youtube.com"),
    BookmarkItem("Localhost:3000", "http://localhost:3000"),
    BookmarkItem("MDN Docs", "https://developer.mozilla.org"),
)

fun resolveSmartUrl(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return HOME_URL
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        return trimmed
    }
    if (trimmed.startsWith("localhost", ignoreCase = true) ||
        trimmed.startsWith("127.0.0.1") ||
        Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$").matches(trimmed)
    ) {
        return "http://$trimmed"
    }
    if (!trimmed.contains(" ") && trimmed.contains(".")) {
        return "https://$trimmed"
    }
    val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString())
    return "https://www.google.com/search?q=$encoded"
}

/**
 * Removes Android WebView marker tokens (`; wv` and `Version/X.X`) so Google OAuth
 * does not reject requests with `403: disallowed_useragent`.
 */
fun sanitizeWebViewUserAgent(rawUa: String): String {
    return rawUa
        .replace("; wv", "", ignoreCase = true)
        .replace(Regex("\\bwv\\b\\s*"), "")
        .replace(Regex("\\bVersion/\\d+(?:\\.\\d+)*\\s*"), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()
}

fun isGoogleDomainUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.lowercase()
    return lower.contains("google.com") ||
        lower.contains("googleapis.com") ||
        lower.contains("googleusercontent.com")
}

fun isGoogleAuthUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.lowercase()
    return lower.contains("accounts.google.com") ||
        lower.contains("disallowed_useragent") ||
        lower.contains("/servicelogin") ||
        lower.contains("/o/oauth2") ||
        (lower.contains("google.com") && lower.contains("/signin"))
}
