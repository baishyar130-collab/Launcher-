package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Persistent state holder managing a Zero-Reload Android WebView pool.
 *
 * All open tabs remain alive in [webViewPool] so switching tabs toggles only
 * View.VISIBLE / View.GONE without recreating or reloading any WebView.
 */
class BrowserStateHolder(private val context: Context) {

    val tabs: SnapshotStateList<BrowserTab> = mutableStateListOf()
    val webViewPool: SnapshotStateMap<String, WebView> = mutableStateMapOf()
    val consoleLogs: SnapshotStateList<ConsoleLogEntry> = mutableStateListOf()

    var activeTabId: String by mutableStateOf("")
        private set

    var isConsoleExpanded: Boolean by mutableStateOf(false)
    var consoleFilter: ConsoleLogLevel? by mutableStateOf(null)

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var defaultMobileUserAgent: String? = null
    private val openerTabMap = mutableMapOf<String, String>()

    init {
        // Defer WebView instantiation until the Browser window is actually opened
        val initialTab = BrowserTab(
            id = "tab_initial",
            title = "New Tab",
            url = HOME_URL,
            isLoading = false,
            isDesktopMode = true,
        )
        tabs.add(initialTab)
        activeTabId = initialTab.id
    }

    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    fun ensureWebView(tabId: String): WebView? {
        webViewPool[tabId]?.let { return it }
        val tab = tabs.firstOrNull { it.id == tabId } ?: return null
        if (tab.isFrozen) return null
        val wv = createConfiguredWebView(tabId, tab.isDesktopMode)
        webViewPool[tabId] = wv
        updateTab(tabId) { it.copy(isLoading = true) }
        wv.loadUrl(tab.url)
        return wv
    }

    fun createTab(
        initialUrl: String = HOME_URL,
        select: Boolean = true,
        desktopMode: Boolean = true,
    ): String {
        val resolved = resolveSmartUrl(initialUrl)
        val tabId = "tab_${UUID.randomUUID().toString().take(8)}"
        val tab = BrowserTab(
            id = tabId,
            title = if (resolved == HOME_URL) "New Tab" else resolved.substringAfter("://").substringBefore("/"),
            url = resolved,
            isLoading = true,
            isDesktopMode = desktopMode,
        )
        tabs.add(tab)
        val webView = createConfiguredWebView(tabId, desktopMode)
        webViewPool[tabId] = webView
        webView.loadUrl(resolved)
        if (select) {
            activeTabId = tabId
        }
        return tabId
    }

    fun openHtmlPreviewTab(title: String, html: String): String {
        val tabId = "tab_${UUID.randomUUID().toString().take(8)}"
        val tab = BrowserTab(
            id = tabId,
            title = "Preview: $title",
            url = "http://localhost:3000/$title",
            isLoading = false,
            progress = 100,
            isDesktopMode = true,
        )
        tabs.add(tab)
        val webView = createConfiguredWebView(tabId, desktopMode = true)
        webViewPool[tabId] = webView
        webView.loadDataWithBaseURL("http://localhost:3000/", html, "text/html", "UTF-8", null)
        activeTabId = tabId
        return tabId
    }

    fun selectTab(tabId: String) {
        if (tabs.any { it.id == tabId }) {
            activeTabId = tabId
        }
    }

    fun closeTab(tabId: String) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return

        val wv = webViewPool.remove(tabId)
        if (wv != null) {
            destroyWebViewSafely(wv)
        }
        tabs.removeAt(idx)
        consoleLogs.removeAll { it.tabId == tabId }
        val parentTabId = openerTabMap.remove(tabId)
        openerTabMap.entries.removeAll { it.value == tabId }

        if (tabs.isEmpty()) {
            createTab(initialUrl = HOME_URL, select = true)
        } else if (activeTabId == tabId) {
            if (parentTabId != null && tabs.any { it.id == parentTabId }) {
                activeTabId = parentTabId
            } else {
                val nextIdx = (idx - 1).coerceAtLeast(0).coerceAtMost(tabs.lastIndex)
                activeTabId = tabs[nextIdx].id
            }
        }
    }

    fun toggleFreezeTab(tabId: String) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val tab = tabs[idx]
        val wv = webViewPool[tabId]
        val nextFrozen = !tab.isFrozen

        if (wv != null) {
            if (nextFrozen) {
                wv.onPause()
                wv.visibility = View.GONE
                appendLog(
                    tabId = tabId,
                    level = ConsoleLogLevel.INFO,
                    message = "Tab frozen to conserve RAM. Session and scroll position preserved.",
                    source = "devdesk://browser",
                    line = 0,
                )
            } else {
                wv.onResume()
                if (tabId == activeTabId) {
                    wv.visibility = View.VISIBLE
                }
                appendLog(
                    tabId = tabId,
                    level = ConsoleLogLevel.INFO,
                    message = "Tab unfrozen — resumed without reloading.",
                    source = "devdesk://browser",
                    line = 0,
                )
            }
        }
        tabs[idx] = tab.copy(isFrozen = nextFrozen)
    }

    fun navigate(input: String, tabId: String = activeTabId) {
        val resolved = resolveSmartUrl(input)
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val tab = tabs[idx]
        val wv = webViewPool[tabId] ?: ensureWebView(tabId) ?: return
        if (tab.isFrozen) {
            wv.onResume()
        }
        tabs[idx] = tab.copy(url = resolved, isLoading = true, isFrozen = false)
        wv.loadUrl(resolved)
    }

    fun goBack() {
        val wv = webViewPool[activeTabId] ?: return
        if (wv.canGoBack()) {
            wv.goBack()
        }
    }

    fun goForward() {
        val wv = webViewPool[activeTabId] ?: return
        if (wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun reloadOrStop() {
        val tab = activeTab ?: return
        val wv = webViewPool[tab.id] ?: ensureWebView(tab.id) ?: return
        if (tab.isFrozen) {
            toggleFreezeTab(tab.id)
            return
        }
        if (tab.isLoading) {
            wv.stopLoading()
            updateTab(tab.id) { it.copy(isLoading = false) }
        } else {
            wv.reload()
        }
    }

    fun goHome() {
        navigate(HOME_URL)
    }

    fun toggleDesktopMode() {
        val tab = activeTab ?: return
        val wv = webViewPool[tab.id] ?: return
        val nextDesktop = !tab.isDesktopMode
        applyViewportSettings(wv.settings, nextDesktop)
        updateTab(tab.id) { it.copy(isDesktopMode = nextDesktop, isLoading = true) }
        wv.reload()
    }

    fun evaluateJavaScript(expression: String) {
        val expr = expression.trim()
        if (expr.isEmpty()) return
        val tab = activeTab ?: return
        val wv = webViewPool[tab.id] ?: return
        appendLog(tab.id, ConsoleLogLevel.LOG, "> $expr", "console", 0)
        wv.evaluateJavascript(expr) { result ->
            appendLog(tab.id, ConsoleLogLevel.INFO, "< $result", "console", 0)
        }
    }

    fun clearConsoleForActiveTab() {
        val id = activeTabId
        consoleLogs.removeAll { it.tabId == id }
    }

    fun openInChromeCustomTab(url: String) {
        val targetUrl = resolveSmartUrl(url)
        val uri = runCatching { Uri.parse(targetUrl) }.getOrNull() ?: return
        val launched = runCatching {
            val darkColors = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(Color.parseColor("#0F172A"))
                .setNavigationBarColor(Color.parseColor("#0B1120"))
                .build()
            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(darkColors)
                .setShowTitle(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .build()
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, uri)
            true
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        }
    }

    fun releaseAll() {
        runCatching { CookieManager.getInstance().flush() }
        webViewPool.values.forEach { destroyWebViewSafely(it) }
        webViewPool.clear()
        openerTabMap.clear()
        tabs.clear()
        consoleLogs.clear()
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx >= 0) {
            tabs[idx] = transform(tabs[idx])
        }
    }

    private fun appendLog(
        tabId: String,
        level: ConsoleLogLevel,
        message: String,
        source: String,
        line: Int,
    ) {
        if (consoleLogs.size >= 200) {
            consoleLogs.removeAt(0)
        }
        consoleLogs.add(
            ConsoleLogEntry(
                id = UUID.randomUUID().toString(),
                tabId = tabId,
                level = level,
                message = message,
                source = source.substringAfterLast("/").ifBlank { "page" },
                lineNumber = line,
                timestamp = timeFormat.format(Date()),
            ),
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(tabId: String, desktopMode: Boolean): WebView {
        return WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(0xFF0F172A.toInt())
            visibility = if (tabId == activeTabId) View.VISIBLE else View.GONE

            if (defaultMobileUserAgent == null) {
                defaultMobileUserAgent = sanitizeWebViewUserAgent(settings.userAgentString)
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                @Suppress("DEPRECATION")
                databaseEnabled = true
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(true)
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                allowFileAccess = false
                allowContentAccess = true
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
            }
            applyViewportSettings(settings, desktopMode)

            runCatching {
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                cm.setAcceptThirdPartyCookies(this, true)
                cm.flush()
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase(Locale.ROOT)
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    updateTab(tabId) {
                        it.copy(
                            url = url ?: it.url,
                            isLoading = true,
                            progress = 10,
                            canGoBack = view?.canGoBack() ?: false,
                            canGoForward = view?.canGoForward() ?: false,
                        )
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    runCatching { CookieManager.getInstance().flush() }
                    updateTab(tabId) {
                        it.copy(
                            url = url ?: it.url,
                            title = view?.title?.takeIf { t -> t.isNotBlank() } ?: it.title,
                            isLoading = false,
                            progress = 100,
                            canGoBack = view?.canGoBack() ?: false,
                            canGoForward = view?.canGoForward() ?: false,
                        )
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    updateTab(tabId) {
                        it.copy(
                            progress = newProgress,
                            isLoading = newProgress in 1..99,
                            canGoBack = view?.canGoBack() ?: it.canGoBack,
                            canGoForward = view?.canGoForward() ?: it.canGoForward,
                        )
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        updateTab(tabId) { it.copy(title = title) }
                    }
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    val openerDesktop = tabs.firstOrNull { it.id == tabId }?.isDesktopMode ?: true
                    val popupTabId = "tab_${UUID.randomUUID().toString().take(8)}"
                    val popupTab = BrowserTab(
                        id = popupTabId,
                        title = "Sign In…",
                        url = HOME_URL,
                        isLoading = true,
                        isDesktopMode = openerDesktop,
                    )
                    tabs.add(popupTab)
                    openerTabMap[popupTabId] = tabId
                    val popupWebView = createConfiguredWebView(popupTabId, desktopMode = openerDesktop)
                    webViewPool[popupTabId] = popupWebView
                    activeTabId = popupTabId
                    transport.webView = popupWebView
                    resultMsg.sendToTarget()
                    return true
                }

                override fun onCloseWindow(window: WebView?) {
                    val targetId = webViewPool.entries.firstOrNull { it.value === window }?.key ?: return
                    runCatching { CookieManager.getInstance().flush() }
                    closeTab(targetId)
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        val level = when (consoleMessage.messageLevel()) {
                            ConsoleMessage.MessageLevel.ERROR -> ConsoleLogLevel.ERROR
                            ConsoleMessage.MessageLevel.WARNING -> ConsoleLogLevel.WARNING
                            ConsoleMessage.MessageLevel.TIP -> ConsoleLogLevel.INFO
                            ConsoleMessage.MessageLevel.DEBUG -> ConsoleLogLevel.DEBUG
                            else -> ConsoleLogLevel.LOG
                        }
                        appendLog(
                            tabId = tabId,
                            level = level,
                            message = consoleMessage.message().orEmpty(),
                            source = consoleMessage.sourceId().orEmpty(),
                            line = consoleMessage.lineNumber(),
                        )
                    }
                    return true
                }
            }
        }
    }

    private fun applyViewportSettings(settings: WebSettings, desktopMode: Boolean) {
        if (desktopMode) {
            settings.userAgentString = DESKTOP_CHROME_USER_AGENT
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
        } else {
            val cleaned = defaultMobileUserAgent ?: sanitizeWebViewUserAgent(settings.userAgentString)
            settings.userAgentString = cleaned
            settings.useWideViewPort = false
            settings.loadWithOverviewMode = false
        }
    }

    private fun destroyWebViewSafely(webView: WebView) {
        runCatching {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.onPause()
            webView.clearHistory()
            webView.removeAllViews()
            webView.destroy()
        }
    }
}

@Composable
fun rememberBrowserStateHolder(): BrowserStateHolder {
    val context = LocalContext.current
    val holder = remember(context) { BrowserStateHolder(context) }
    DisposableEffect(holder) {
        onDispose {
            holder.releaseAll()
        }
    }
    return holder
}
