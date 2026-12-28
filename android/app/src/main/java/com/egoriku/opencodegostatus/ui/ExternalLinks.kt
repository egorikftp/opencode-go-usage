package com.egoriku.opencodegostatus.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

/** Opens external pages, preferring in-app Custom Tabs when a browser supports them. */
object ExternalLinks {
    fun openAuthPage(context: Context, url: String) {
        val uri = webUriOrNull(url) ?: return
        try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .build()
                .launchUrl(context, uri)
            return
        } catch (_: Exception) {
            // No Custom Tabs-capable browser; fall back to the system browser below.
        }
        openUriInBrowser(context, uri)
    }

    fun openInBrowser(context: Context, url: String) {
        webUriOrNull(url)?.let { openUriInBrowser(context, it) }
    }

    private fun openUriInBrowser(context: Context, uri: Uri) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
            // No browser installed; the URL is still shown on screen.
        }
    }

    private fun webUriOrNull(url: String): Uri? = Uri.parse(url)
        .takeIf { it.scheme.equals("https", ignoreCase = true) || it.scheme.equals("http", ignoreCase = true) }
}
