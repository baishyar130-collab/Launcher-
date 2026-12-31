package com.example.browser

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SlateCanvas
import com.example.ui.theme.SlatePanel
import com.example.ui.theme.TerminalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Borderless Desktop Web-App window backed directly by the persistent Zero-Reload
 * [BrowserStateHolder.webViewPool] configured with a Desktop Chrome User-Agent.
 */
@Composable
fun DesktopWebAppView(
    browserState: BrowserStateHolder,
    tabId: String,
    title: String,
    onPopOutToBrowser: () -> Unit,
    onToggleZen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tab = browserState.tabs.firstOrNull { it.id == tabId }
    LaunchedEffect(tabId) {
        browserState.ensureWebView(tabId)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlateCanvas),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { container ->
                val webView = browserState.webViewPool[tabId] ?: return@AndroidView
                if (webView.parent !== container) {
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    container.removeAllViews()
                    container.addView(
                        webView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ),
                    )
                }
                webView.visibility = View.VISIBLE
            },
            onRelease = { container ->
                // Detach cleanly without destroying so pop-out/re-attach keeps page state intact
                container.removeAllViews()
            },
        )

        if (tab?.isLoading == true && tab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { tab.progress / 100f },
                color = ElectricSky,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .align(Alignment.TopCenter),
            )
        }

        val webAppUrl = tab?.url
        if (webAppUrl != null && isGoogleAuthUrl(webAppUrl)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = com.example.ui.theme.UbuntuAmber,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clickable { browserState.openInChromeCustomTab(webAppUrl) }
                    .testTag("webapp_google_custom_tab_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        tint = SlateCanvas,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "Sign in via Chrome Tab",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateCanvas,
                        maxLines = 1,
                    )
                }
            }
        }

        // Ultra-compact floating pill controls (top-right corner) so ~98% of the window is desktop web UI
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SlatePanel.copy(alpha = 0.78f),
            border = BorderStroke(0.75.dp, ElectricSky.copy(alpha = 0.45f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(enabled = tab?.canGoBack == true) {
                            browserState.webViewPool[tabId]?.goBack()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (tab?.canGoBack == true) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { browserState.webViewPool[tabId]?.reload() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload",
                        tint = TextSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = title.substringBefore(" ·"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = TerminalEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onPopOutToBrowser)
                        .testTag("webapp_pop_browser"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = "Open in full browser",
                        tint = ElectricSky,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onToggleZen)
                        .testTag("webapp_fullscreen"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Toggle fullscreen",
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onClose)
                        .testTag("webapp_close"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close web app",
                        tint = DangerRose,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
