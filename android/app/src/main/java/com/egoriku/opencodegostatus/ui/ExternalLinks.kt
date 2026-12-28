package com.egoriku.opencodegostatus.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

/** Opens external pages, preferring in-app Custom Tabs when a browser supports them. */
object ExternalLinks {
    fun openAuthPage(context: Context, url: String) {
        try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .build()
                .launchUrl(context, Uri.parse(url))
            return
        } catch (_: Exception) {
            // No Custom Tabs-capable browser; fall back to the system browser below.
        }
        openInBrowser(context, url)
    }

    fun openInBrowser(context: Context, url: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
            // No browser installed; the URL is still shown on screen.
        }
    }
}
