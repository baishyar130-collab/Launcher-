package com.example.browser

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.view.ViewGroup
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
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Persistent state holder managing a Zero-Reload Mozilla GeckoView pool.
 *
 * Each open tab keeps its own [GeckoSession] and [GeckoView] alive in memory
 * so switching tabs toggles only View.VISIBLE / View.GONE without recreating
 * or reloading any page, while running the genuine Firefox Gecko engine for
 * direct Google Sign-In, Gmail, YouTube, and Google AI Studio sessions.
 */
class BrowserStateHolder(private val context: Context) {

    val tabs: SnapshotStateList<BrowserTab> = mutableStateListOf()
    val geckoViewPool: SnapshotStateMap<String, GeckoView> = mutableStateMapOf()
    val sessionPool: SnapshotStateMap<String, GeckoSession> = mutableStateMapOf()
    val consoleLogs: SnapshotStateList<ConsoleLogEntry> = mutableStateListOf()

    var activeTabId: String by mutableStateOf("")
        private set

    var isConsoleExpanded: Boolean by mutableStateOf(false)
    var consoleFilter: ConsoleLogLevel? by mutableStateOf(null)

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val openerTabMap = mutableMapOf<String, String>()

    init {
        // Defer GeckoRuntime/GeckoSession creation until the Browser window is actually opened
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

    fun ensureSession(tabId: String): GeckoView? {
        geckoViewPool[tabId]?.let { return it }
        val tab = tabs.firstOrNull { it.id == tabId } ?: return null
        if (tab.isFrozen) return null

        val session = createConfiguredSession(tabId, tab.isDesktopMode)
        val runtime = GeckoRuntimeProvider.getOrCreate(context)
        session.open(runtime)
        session.setActive(tabId == activeTabId)

        val view = createGeckoView(tabId, session)
        sessionPool[tabId] = session
        geckoViewPool[tabId] = view

        updateTab(tabId) { it.copy(isLoading = true) }
        session.loadUri(tab.url)
        return view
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

        val session = createConfiguredSession(tabId, desktopMode)
        val runtime = GeckoRuntimeProvider.getOrCreate(context)
        session.open(runtime)
        session.setActive(select)

        val view = createGeckoView(tabId, session)
        sessionPool[tabId] = session
        geckoViewPool[tabId] = view
        session.loadUri(resolved)

        if (select) {
            selectTab(tabId)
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

        val session = createConfiguredSession(tabId, desktopMode = true)
        val runtime = GeckoRuntimeProvider.getOrCreate(context)
        session.open(runtime)
        session.setActive(true)

        val view = createGeckoView(tabId, session)
        sessionPool[tabId] = session
        geckoViewPool[tabId] = view
        session.load(
            GeckoSession.Loader()
                .data(html, "text/html"),
        )
        selectTab(tabId)
        return tabId
    }

    fun selectTab(tabId: String) {
        if (tabs.none { it.id == tabId }) return
        activeTabId = tabId
        sessionPool.forEach { (id, session) ->
            val tab = tabs.firstOrNull { it.id == id }
            val active = (id == tabId && tab?.isFrozen != true)
            runCatching { session.setActive(active) }
        }
    }

    fun closeTab(tabId: String) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return

        val view = geckoViewPool.remove(tabId)
        val session = sessionPool.remove(tabId)
        destroyTabResourcesSafely(view, session)

        tabs.removeAt(idx)
        consoleLogs.removeAll { it.tabId == tabId }
        val parentTabId = openerTabMap.remove(tabId)
        openerTabMap.entries.removeAll { it.value == tabId }

        if (tabs.isEmpty()) {
            createTab(initialUrl = HOME_URL, select = true)
        } else if (activeTabId == tabId) {
            val targetId = if (parentTabId != null && tabs.any { it.id == parentTabId }) {
                parentTabId
            } else {
                val nextIdx = (idx - 1).coerceAtLeast(0).coerceAtMost(tabs.lastIndex)
                tabs[nextIdx].id
            }
            selectTab(targetId)
        }
    }

    fun toggleFreezeTab(tabId: String) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val tab = tabs[idx]
        val view = geckoViewPool[tabId]
        val session = sessionPool[tabId]
        val nextFrozen = !tab.isFrozen

        if (nextFrozen) {
            runCatching { session?.setActive(false) }
            view?.visibility = View.GONE
            appendLog(
                tabId = tabId,
                level = ConsoleLogLevel.INFO,
                message = "Tab frozen to conserve RAM. GeckoSession state preserved.",
                source = "devdesk://geckoview",
                line = 0,
            )
        } else {
            runCatching { session?.setActive(tabId == activeTabId) }
            if (tabId == activeTabId) {
                view?.visibility = View.VISIBLE
            }
            appendLog(
                tabId = tabId,
                level = ConsoleLogLevel.INFO,
                message = "Tab unfrozen — resumed without reloading.",
                source = "devdesk://geckoview",
                line = 0,
            )
        }
        tabs[idx] = tab.copy(isFrozen = nextFrozen)
    }

    fun navigate(input: String, tabId: String = activeTabId) {
        val resolved = resolveSmartUrl(input)
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val tab = tabs[idx]
        if (sessionPool[tabId] == null) {
            ensureSession(tabId)
        }
        val session = sessionPool[tabId] ?: return
        if (tab.isFrozen) {
            runCatching { session.setActive(true) }
        }
        tabs[idx] = tab.copy(url = resolved, isLoading = true, isFrozen = false)
        session.loadUri(resolved)
    }

    fun goBack(tabId: String = activeTabId) {
        sessionPool[tabId]?.goBack()
    }

    fun goForward(tabId: String = activeTabId) {
        sessionPool[tabId]?.goForward()
    }

    fun reload(tabId: String = activeTabId) {
        sessionPool[tabId]?.reload()
    }

    fun reloadOrStop() {
        val tab = activeTab ?: return
        if (sessionPool[tab.id] == null) {
            ensureSession(tab.id)
            return
        }
        val session = sessionPool[tab.id] ?: return
        if (tab.isFrozen) {
            toggleFreezeTab(tab.id)
            return
        }
        if (tab.isLoading) {
            session.stop()
            updateTab(tab.id) { it.copy(isLoading = false) }
        } else {
            session.reload()
        }
    }

    fun goHome() {
        navigate(HOME_URL)
    }

    fun toggleDesktopMode() {
        val tab = activeTab ?: return
        val session = sessionPool[tab.id] ?: return
        val nextDesktop = !tab.isDesktopMode
        session.settings.apply {
            userAgentMode = if (nextDesktop) {
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            }
            viewportMode = if (nextDesktop) {
                GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            }
        }
        updateTab(tab.id) { it.copy(isDesktopMode = nextDesktop, isLoading = true) }
        session.reload()
    }

    fun evaluateJavaScript(expression: String) {
        val expr = expression.trim()
        if (expr.isEmpty()) return
        val tab = activeTab ?: return
        appendLog(tab.id, ConsoleLogLevel.LOG, "> $expr", "console", 0)
        appendLog(
            tabId = tab.id,
            level = ConsoleLogLevel.INFO,
            message = "Direct JS eval is not exposed on GeckoSession. Use the Linux Terminal 'node <file.js>' command to execute scripts.",
            source = "devdesk://geckoview",
            line = 0,
        )
    }

    fun clearConsoleForActiveTab() {
        val id = activeTabId
        consoleLogs.removeAll { it.tabId == id }
    }

    fun openInExternalBrowser(url: String) {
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
        val ids = (geckoViewPool.keys + sessionPool.keys).toSet()
        ids.forEach { id ->
            destroyTabResourcesSafely(geckoViewPool.remove(id), sessionPool.remove(id))
        }
        geckoViewPool.clear()
        sessionPool.clear()
        openerTabMap.clear()
        tabs.clear()
        consoleLogs.clear()
    }

    private fun createGeckoView(tabId: String, session: GeckoSession): GeckoView {
        return GeckoView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(0xFF0F172A.toInt())
            visibility = if (tabId == activeTabId) View.VISIBLE else View.GONE
            setSession(session)
        }
    }

    private fun createConfiguredSession(tabId: String, desktopMode: Boolean): GeckoSession {
        val settings = GeckoSessionSettings.Builder()
            .userAgentMode(
                if (desktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE,
            )
            .viewportMode(
                if (desktopMode) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
                else GeckoSessionSettings.VIEWPORT_MODE_MOBILE,
            )
            .allowJavascript(true)
            .usePrivateMode(false)
            .build()

        return GeckoSession(settings).apply {
            contentDelegate = object : GeckoSession.ContentDelegate {
                override fun onTitleChange(session: GeckoSession, title: String?) {
                    if (!title.isNullOrBlank()) {
                        updateTab(tabId) { it.copy(title = title) }
                    }
                }

                override fun onCloseRequest(session: GeckoSession) {
                    closeTab(tabId)
                }
            }

            progressDelegate = object : GeckoSession.ProgressDelegate {
                override fun onPageStart(session: GeckoSession, url: String) {
                    updateTab(tabId) {
                        it.copy(
                            url = url.ifBlank { it.url },
                            isLoading = true,
                            progress = 10,
                        )
                    }
                }

                override fun onPageStop(session: GeckoSession, success: Boolean) {
                    updateTab(tabId) {
                        it.copy(
                            isLoading = false,
                            progress = if (success) 100 else it.progress,
                        )
                    }
                }

                override fun onProgressChange(session: GeckoSession, progress: Int) {
                    updateTab(tabId) {
                        it.copy(
                            progress = progress.coerceIn(0, 100),
                            isLoading = progress in 1..99,
                        )
                    }
                }
            }

            navigationDelegate = object : GeckoSession.NavigationDelegate {
                override fun onLoadRequest(
                    session: GeckoSession,
                    request: GeckoSession.NavigationDelegate.LoadRequest,
                ): GeckoResult<AllowOrDeny> {
                    val uri = runCatching { Uri.parse(request.uri) }.getOrNull()
                    val scheme = uri?.scheme?.lowercase(Locale.ROOT)
                    val allowed = scheme == null ||
                        scheme == "http" ||
                        scheme == "https" ||
                        scheme == "about" ||
                        scheme == "data" ||
                        scheme == "blob"
                    return GeckoResult.fromValue(if (allowed) AllowOrDeny.ALLOW else AllowOrDeny.DENY)
                }

                override fun onNewSession(
                    session: GeckoSession,
                    uri: String,
                ): GeckoResult<GeckoSession> {
                    val openerDesktop = tabs.firstOrNull { it.id == tabId }?.isDesktopMode ?: true
                    val popupTabId = "tab_${UUID.randomUUID().toString().take(8)}"
                    val resolvedUrl = uri.ifBlank { HOME_URL }
                    val popupTab = BrowserTab(
                        id = popupTabId,
                        title = "Sign In…",
                        url = resolvedUrl,
                        isLoading = true,
                        isDesktopMode = openerDesktop,
                    )
                    tabs.add(popupTab)
                    openerTabMap[popupTabId] = tabId

                    // IMPORTANT: Do NOT call open(runtime) on a session returned by onNewSession;
                    // GeckoView opens it automatically for the popup/OAuth window.
                    val popupSession = createConfiguredSession(popupTabId, desktopMode = openerDesktop)
                    val popupView = createGeckoView(popupTabId, popupSession)
                    sessionPool[popupTabId] = popupSession
                    geckoViewPool[popupTabId] = popupView
                    selectTab(popupTabId)
                    return GeckoResult.fromValue(popupSession)
                }

                override fun onLocationChange(
                    session: GeckoSession,
                    url: String?,
                    perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                    hasUserGesture: Boolean,
                ) {
                    if (!url.isNullOrBlank()) {
                        updateTab(tabId) { it.copy(url = url) }
                    }
                }

                override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                    updateTab(tabId) { it.copy(canGoBack = canGoBack) }
                }

                override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                    updateTab(tabId) { it.copy(canGoForward = canGoForward) }
                }
            }
        }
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

    private fun destroyTabResourcesSafely(view: GeckoView?, session: GeckoSession?) {
        runCatching {
            (view?.parent as? ViewGroup)?.removeView(view)
            view?.releaseSession()
        }
        runCatching {
            session?.stop()
            session?.close()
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
