package com.example.browser

import android.content.Context
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

/**
 * Process-wide singleton provider for [GeckoRuntime].
 *
 * GeckoView strictly permits only one [GeckoRuntime] instance per Android process,
 * so reusing it across configuration changes and Activity recreations prevents
 * `IllegalStateException` crashes while keeping the persistent profile (cookies,
 * Google Sign-In sessions, localStorage, IndexedDB) alive across restarts.
 */
object GeckoRuntimeProvider {

    @Volatile
    private var runtime: GeckoRuntime? = null

    fun getOrCreate(context: Context): GeckoRuntime {
        runtime?.let { return it }
        synchronized(this) {
            runtime?.let { return it }
            val appContext = context.applicationContext
            val settings = GeckoRuntimeSettings.Builder()
                .aboutConfigEnabled(true)
                .javaScriptEnabled(true)
                .consoleOutput(false)
                .remoteDebuggingEnabled(false)
                .build()
            val created = GeckoRuntime.create(appContext, settings)
            runtime = created
            return created
        }
    }
}
