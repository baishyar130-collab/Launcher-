package com.example.browser

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.keyboard.KeyboardTarget
import com.example.keyboard.LocalFloatingKeyboard
import com.example.keyboard.applyKeyboardEventToTextField
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlateObsidian
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UbuntuAmber

@Composable
fun DesktopBrowserView(
    browserState: BrowserStateHolder,
    isFullscreenBarsHidden: Boolean = false,
    onToggleZenFullscreen: () -> Unit = {},
    excludedTabIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
) {
    val activeTab = browserState.activeTab
    LaunchedEffect(activeTab?.id) {
        activeTab?.id?.let { browserState.ensureWebView(it) }
    }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalFloatingKeyboard.current
    val softKeyboard = LocalSoftwareKeyboardController.current
    var showBookmarksBar by remember { mutableStateOf(false) }
    var dismissedGoogleBarUrl by remember { mutableStateOf<String?>(null) }
    var addressValue by remember(activeTab?.id, activeTab?.url) {
        val initial = activeTab?.url.orEmpty()
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    val latestAddress by rememberUpdatedState(addressValue)
    val urlTarget = remember(keyboard) {
        keyboard?.let { kb ->
            KeyboardTarget(
                id = "browser_url",
                label = "URL",
                onEvent = { ev ->
                    var submitted = false
                    val next = applyKeyboardEventToTextField(
                        current = latestAddress,
                        event = ev,
                        clipboardText = kb.readClipboard(),
                        onCopy = { kb.copyToClipboard(it) },
                        onSubmit = {
                            browserState.navigate(latestAddress.text)
                            focusManager.clearFocus()
                            submitted = true
                        },
                        multiline = false,
                    )
                    if (!submitted && next != latestAddress) addressValue = next
                    true
                },
            )
        }
    }
    DisposableEffect(urlTarget) {
        onDispose { keyboard?.clearTarget("browser_url") }
    }

    val activeTabLogs = remember(
        browserState.consoleLogs.size,
        activeTab?.id,
        browserState.consoleFilter,
    ) {
        browserState.consoleLogs.filter { entry ->
            entry.tabId == activeTab?.id &&
                (browserState.consoleFilter == null || entry.level == browserState.consoleFilter)
        }
    }
    val errorCount = remember(browserState.consoleLogs.size, activeTab?.id) {
        browserState.consoleLogs.count {
            it.tabId == activeTab?.id && it.level == ConsoleLogLevel.ERROR
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateCanvas),
    ) {
        // 1. Ultra-Slim Tab Strip (26dp) — hidden when Zen Fullscreen is active
        if (!isFullscreenBarsHidden) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(SlateObsidian)
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    browserState.tabs.forEach { tab ->
                        if (tab.id !in excludedTabIds) {
                            BrowserTabPill(
                                tab = tab,
                                isActive = tab.id == activeTab?.id,
                                onSelect = { browserState.selectTab(tab.id) },
                                onToggleFreeze = { browserState.toggleFreezeTab(tab.id) },
                                onClose = { browserState.closeTab(tab.id) },
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { browserState.createTab() }
                        .testTag("browser_new_tab_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New browser tab",
                        tint = ElectricSky,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // 2. Ultra-Slim URL Bar (30dp): Back, Reload, URL Input, Star (Bookmarks), Desktop Mode, Hide Bars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(SlatePanel)
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable(enabled = activeTab?.canGoBack == true) { browserState.goBack() }
                        .testTag("browser_back_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (activeTab?.canGoBack == true) TextPrimary else TextMuted,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { browserState.reloadOrStop() }
                        .testTag("browser_reload_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (activeTab?.isLoading == true) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = if (activeTab?.isLoading == true) "Stop" else "Reload",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }

                // Slim URL Input (24dp inner inside 30dp bar)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SlateCanvas)
                        .border(
                            width = 0.75.dp,
                            color = if (activeTab?.isFrozen == true) UbuntuAmber.copy(alpha = 0.65f) else SlateBorder.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp),
                        )
                        .padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (activeTab?.isFrozen == true) {
                            Icons.Rounded.AcUnit
                        } else if (activeTab?.url?.startsWith("https://") == true) {
                            Icons.Rounded.Lock
                        } else {
                            Icons.Rounded.Public
                        },
                        contentDescription = null,
                        tint = when {
                            activeTab?.isFrozen == true -> UbuntuAmber
                            activeTab?.url?.startsWith("https://") == true -> TerminalEmerald
                            else -> TextMuted
                        },
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    BasicTextField(
                        value = addressValue,
                        onValueChange = { addressValue = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = TextPrimary,
                        ),
                        cursorBrush = SolidColor(ElectricSky),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                browserState.navigate(addressValue.text)
                                focusManager.clearFocus()
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && urlTarget != null) {
                                    keyboard?.onTextFieldFocusGained(urlTarget)
                                    if (keyboard?.config?.suppressSystemIme == true) {
                                        softKeyboard?.hide()
                                    }
                                }
                            }
                            .testTag("browser_url_input"),
                    )
                    if (addressValue.text.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { addressValue = TextFieldValue("") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear URL",
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }

                // Star: Toggle Bookmarks Bar (hidden by default for maximum webpage space)
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { showBookmarksBar = !showBookmarksBar }
                        .testTag("browser_bookmarks_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (showBookmarksBar) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Toggle bookmarks bar",
                        tint = if (showBookmarksBar) UbuntuAmber else TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }

                // Desktop Mode Toggle
                val isDesktop = activeTab?.isDesktopMode != false
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { browserState.toggleDesktopMode() }
                        .testTag("browser_desktop_mode_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDesktop) Icons.Rounded.Computer else Icons.Rounded.Smartphone,
                        contentDescription = if (isDesktop) "Desktop mode enabled" else "Mobile mode enabled",
                        tint = if (isDesktop) ElectricSky else TextMuted,
                        modifier = Modifier.size(15.dp),
                    )
                }

                // Hide Bars / Fullscreen Zen Toggle
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable(onClick = onToggleZenFullscreen)
                        .testTag("browser_hide_bars_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Hide bars for fullscreen browsing",
                        tint = ElectricSky,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // 3. Bookmarks Bar (hidden by default; shown only via Star icon or blank New Tab page)
            val isNewTabPage = activeTab?.url.isNullOrBlank() || activeTab?.url == "about:blank"
            if (showBookmarksBar || isNewTabPage) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(SlatePanel.copy(alpha = 0.9f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DeveloperBookmarks.forEach { bm ->
                        Box(
                            modifier = Modifier
                                .height(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(SlateSurface.copy(alpha = 0.85f))
                                .clickable {
                                    addressValue = TextFieldValue(bm.url, TextRange(bm.url.length))
                                    browserState.navigate(bm.url)
                                    showBookmarksBar = false
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = bm.label,
                                fontSize = 10.sp,
                                color = ElectricSky,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .height(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (browserState.isConsoleExpanded) TerminalEmerald.copy(alpha = 0.2f) else SlateSurface.copy(alpha = 0.6f))
                            .clickable { browserState.isConsoleExpanded = !browserState.isConsoleExpanded }
                            .padding(horizontal = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (errorCount > 0) "JS ($errorCount)" else "JS Console",
                            fontSize = 10.sp,
                            color = if (errorCount > 0) DangerRose else TerminalEmerald,
                        )
                    }
                }
            }
        }

        // Progress Indicator
        if (activeTab?.isLoading == true && activeTab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { activeTab.progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = ElectricSky,
                trackColor = SlateObsidian,
            )
        } else {
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))
        }

        // One-tap Chrome Custom Tab fallback banner on Google Sign-In / google.com pages
        val activeUrl = activeTab?.url
        val isGoogleAuth = isGoogleAuthUrl(activeUrl)
        val showGoogleFallbackBar = !isFullscreenBarsHidden &&
            activeUrl != null &&
            (isGoogleAuth || isGoogleDomainUrl(activeUrl)) &&
            (isGoogleAuth || dismissedGoogleBarUrl != activeUrl)
        if (showGoogleFallbackBar && activeUrl != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(
                        if (isGoogleAuth) UbuntuAmber.copy(alpha = 0.16f)
                        else SlatePanel.copy(alpha = 0.94f),
                    )
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isGoogleAuth) UbuntuAmber else TerminalEmerald,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = if (isGoogleAuth) {
                        "Google Sign-In blocked? Authenticate with your device account:"
                    } else {
                        "Use your saved device Google account for sign-in:"
                    },
                    fontSize = 10.5.sp,
                    color = if (isGoogleAuth) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isGoogleAuth) UbuntuAmber else ElectricSky)
                        .clickable { browserState.openInChromeCustomTab(activeUrl) }
                        .testTag("browser_google_custom_tab_button")
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        tint = SlateObsidian,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "Sign in via Chrome Tab",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateObsidian,
                        maxLines = 1,
                    )
                }
                if (!isGoogleAuth) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable { dismissedGoogleBarUrl = activeUrl },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss Google sign-in bar",
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.45f))
        }

        // 4. Zero-Reload WebView Pool Viewport (View.VISIBLE vs View.GONE)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(SlateObsidian),
        ) {
            val activeId = activeTab?.id
            val activeFrozen = activeTab?.isFrozen == true
            val poolIdsSnapshot = browserState.webViewPool.keys.filterNot { it in excludedTabIds }

            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { container ->
                    // Remove only WebViews whose tabs were closed or moved to a borderless Web-App window
                    val toRemove = mutableListOf<View>()
                    for (i in 0 until container.childCount) {
                        val child = container.getChildAt(i)
                        if (poolIdsSnapshot.none { browserState.webViewPool[it] === child }) {
                            toRemove.add(child)
                        }
                    }
                    toRemove.forEach { container.removeView(it) }

                    // Attach live pooled WebViews and strictly toggle VISIBILITY (Zero Reload!)
                    browserState.webViewPool.forEach { (id, webView) ->
                        if (id in excludedTabIds) return@forEach
                        if (webView.parent !== container) {
                            (webView.parent as? ViewGroup)?.removeView(webView)
                            container.addView(
                                webView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                        val shouldShow = (id == activeId && !activeFrozen)
                        val desiredVis = if (shouldShow) View.VISIBLE else View.GONE
                        if (webView.visibility != desiredVis) {
                            webView.visibility = desiredVis
                        }
                    }
                },
                onRelease = { container ->
                    // Detach cleanly WITHOUT calling destroy() so tabs survive minimize/workspace switch!
                    container.removeAllViews()
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Frozen RAM-Saver Overlay when active tab is paused
            if (activeTab != null && activeTab.isFrozen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SlateObsidian.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SlatePanel,
                        border = BorderStroke(1.dp, UbuntuAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.padding(20.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = UbuntuAmber,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tab Frozen (RAM Saver)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${activeTab.title} is paused in memory.\nUnfreeze to resume at the exact scroll position with zero reload.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { browserState.toggleFreezeTab(activeTab.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricSky,
                                    contentColor = SlateObsidian,
                                ),
                                modifier = Modifier.testTag("browser_unfreeze_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unfreeze & Resume")
                            }
                        }
                    }
                }
            }
        }

        // 5. Collapsible Mini JavaScript Console
        AnimatedVisibility(visible = browserState.isConsoleExpanded) {
            BrowserJsConsolePanel(
                logs = activeTabLogs,
                selectedFilter = browserState.consoleFilter,
                onFilterChange = { browserState.consoleFilter = it },
                onClear = { browserState.clearConsoleForActiveTab() },
                onCollapse = { browserState.isConsoleExpanded = false },
                onEvalJs = { browserState.evaluateJavaScript(it) },
            )
        }
    }
}

@Composable
private fun BrowserTabPill(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onToggleFreeze: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(22.dp)
            .widthIn(min = 96.dp, max = 180.dp)
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
            .background(if (isActive) SlatePanel else SlateSurface.copy(alpha = 0.45f))
            .border(
                width = 0.75.dp,
                color = when {
                    isActive && tab.isFrozen -> UbuntuAmber.copy(alpha = 0.7f)
                    isActive -> ElectricSky.copy(alpha = 0.65f)
                    else -> SlateBorder.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
            )
            .clickable(onClick = onSelect)
            .testTag("browser_tab_${tab.id}")
            .padding(start = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            tab.isFrozen -> Icon(
                imageVector = Icons.Rounded.AcUnit,
                contentDescription = "Frozen tab",
                tint = UbuntuAmber,
                modifier = Modifier.size(14.dp),
            )
            tab.isLoading -> CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.dp,
                color = ElectricSky,
            )
            else -> Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = if (isActive) ElectricSky else TextMuted,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = tab.title.ifBlank { "New Tab" },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = when {
                tab.isFrozen -> UbuntuAmber
                isActive -> TextPrimary
                else -> TextSecondary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // Manual Freeze / Unfreeze RAM button per tab
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleFreeze)
                .testTag("browser_tab_freeze_${tab.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (tab.isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.AcUnit,
                contentDescription = if (tab.isFrozen) "Unfreeze tab" else "Freeze tab to save RAM",
                tint = if (tab.isFrozen) TerminalEmerald else TextMuted,
                modifier = Modifier.size(14.dp),
            )
        }
        // Close tab & destroy WebView button
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose)
                .testTag("browser_tab_close_${tab.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close tab",
                tint = TextMuted,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun BrowserJsConsolePanel(
    logs: List<ConsoleLogEntry>,
    selectedFilter: ConsoleLogLevel?,
    onFilterChange: (ConsoleLogLevel?) -> Unit,
    onClear: () -> Unit,
    onCollapse: () -> Unit,
    onEvalJs: (String) -> Unit,
) {
    var jsInput by remember { mutableStateOf(TextFieldValue("")) }
    val listState = rememberLazyListState()
    val keyboard = LocalFloatingKeyboard.current
    val softKeyboard = LocalSoftwareKeyboardController.current
    val latestJs by rememberUpdatedState(jsInput)
    val latestEval by rememberUpdatedState(onEvalJs)
    val jsTarget = remember(keyboard) {
        keyboard?.let { kb ->
            KeyboardTarget(
                id = "browser_js",
                label = "JS",
                onEvent = { ev ->
                    var submitted = false
                    val next = applyKeyboardEventToTextField(
                        current = latestJs,
                        event = ev,
                        clipboardText = kb.readClipboard(),
                        onCopy = { kb.copyToClipboard(it) },
                        onSubmit = {
                            if (latestJs.text.isNotBlank()) {
                                latestEval(latestJs.text)
                                jsInput = TextFieldValue("")
                                submitted = true
                            }
                        },
                        multiline = false,
                    )
                    if (!submitted && next != latestJs) jsInput = next
                    true
                },
            )
        }
    }
    DisposableEffect(jsTarget) {
        onDispose { keyboard?.clearTarget("browser_js") }
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 164.dp)
            .background(Color(0xFF070C15))
            .border(width = 1.dp, color = SlateBorder.copy(alpha = 0.7f)),
    ) {
        // Console Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(SlateObsidian)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "JS CONSOLE (${logs.size})",
                style = MaterialTheme.typography.labelSmall,
                color = TerminalEmerald,
            )
            Spacer(modifier = Modifier.width(6.dp))
            listOf<Pair<String, ConsoleLogLevel?>>(
                "All" to null,
                "Log" to ConsoleLogLevel.LOG,
                "Warn" to ConsoleLogLevel.WARNING,
                "Err" to ConsoleLogLevel.ERROR,
            ).forEach { (label, level) ->
                val active = selectedFilter == level
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) ElectricSky.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { onFilterChange(level) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) ElectricSky else TextMuted,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear console",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onCollapse) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Collapse console",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Console Log Lines
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (logs.isEmpty()) {
                item {
                    Text(
                        text = "No console messages yet. Capture active for current tab.",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            color = TextMuted,
                        ),
                    )
                }
            } else {
                items(logs, key = { it.id }) { entry ->
                    val levelColor = when (entry.level) {
                        ConsoleLogLevel.ERROR -> DangerRose
                        ConsoleLogLevel.WARNING -> UbuntuAmber
                        ConsoleLogLevel.INFO -> ElectricSky
                        ConsoleLogLevel.DEBUG -> TextMuted
                        ConsoleLogLevel.LOG -> TerminalEmerald
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "[${entry.level.label}] ",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = levelColor,
                            ),
                        )
                        Text(
                            text = entry.message,
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = TextPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))

        // Interactive JS eval bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color(0xFF0A101C))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "> ",
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = ElectricSky,
                ),
            )
            BasicTextField(
                value = jsInput,
                onValueChange = { jsInput = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = TextPrimary,
                ),
                cursorBrush = SolidColor(TerminalEmerald),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (jsInput.text.isNotBlank()) {
                            onEvalJs(jsInput.text)
                            jsInput = TextFieldValue("")
                        }
                    },
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && jsTarget != null) {
                            keyboard?.onTextFieldFocusGained(jsTarget)
                            if (keyboard?.config?.isVisible == true && keyboard.config.suppressSystemIme) {
                                softKeyboard?.hide()
                            }
                        }
                    },
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clickable {
                        if (jsInput.text.isNotBlank()) {
                            onEvalJs(jsInput.text)
                            jsInput = TextFieldValue("")
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Evaluate JavaScript",
                    tint = TerminalEmerald,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
