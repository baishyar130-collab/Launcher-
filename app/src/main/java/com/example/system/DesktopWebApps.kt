package com.example.system

import java.util.Locale

enum class AppLaunchMode(val label: String, val subtitle: String) {
    SMART_HYBRID(
        label = "Smart Hybrid",
        subtitle = "Desktop Web-App if matched, else Freeform + Landscape Lock",
    ),
    FREEFORM(
        label = "Freeform Window",
        subtitle = "Launch native Android app in floating desktop bounds",
    ),
    LANDSCAPE_LOCK(
        label = "Landscape Lock",
        subtitle = "Launch full native app locked horizontally with Return pill",
    ),
    WEB_APP(
        label = "Desktop Web-App",
        subtitle = "Open supported apps inside borderless desktop browser",
    ),
}

data class DesktopWebAppSpec(
    val id: String,
    val label: String,
    val url: String,
    val packageHints: Set<String> = emptySet(),
    val keywordHints: List<String> = emptyList(),
)

object DesktopWebAppCatalog {
    val featuredApps: List<DesktopWebAppSpec> = listOf(
        DesktopWebAppSpec(
            id = "youtube",
            label = "YouTube",
            url = "https://youtube.com",
            packageHints = setOf(
                "com.google.android.youtube",
                "com.google.android.youtube.tv",
                "app.revanced.android.youtube",
            ),
            keywordHints = listOf("youtube"),
        ),
        DesktopWebAppSpec(
            id = "vscode",
            label = "VS Code",
            url = "https://vscode.dev",
            packageHints = setOf(
                "com.vscode.mobile",
                "com.microsoft.vscode",
            ),
            keywordHints = listOf("vscode", "vs code", "visual studio code"),
        ),
        DesktopWebAppSpec(
            id = "github",
            label = "GitHub",
            url = "https://github.com",
            packageHints = setOf(
                "com.github.android",
            ),
            keywordHints = listOf("github"),
        ),
        DesktopWebAppSpec(
            id = "gmail",
            label = "Gmail",
            url = "https://mail.google.com",
            packageHints = setOf(
                "com.google.android.gm",
            ),
            keywordHints = listOf("gmail"),
        ),
    )

    fun match(packageName: String?, label: String? = null): DesktopWebAppSpec? {
        val pkgLower = packageName?.lowercase(Locale.ROOT).orEmpty()
        val labelLower = label?.lowercase(Locale.ROOT).orEmpty()
        return featuredApps.firstOrNull { spec ->
            (pkgLower.isNotEmpty() && pkgLower in spec.packageHints) ||
                spec.keywordHints.any { hint ->
                    (pkgLower.isNotEmpty() && pkgLower.contains(hint)) ||
                        (labelLower.isNotEmpty() && labelLower.contains(hint))
                }
        }
    }
}
