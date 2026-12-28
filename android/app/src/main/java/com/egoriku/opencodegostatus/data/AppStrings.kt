package com.egoriku.opencodegostatus.data

import android.content.Context
import com.egoriku.opencodegostatus.R

/**
 * Resource-backed strings for non-Compose surfaces (Glance widget, notifications)
 * where string resources must be resolved against a custom-locale context.
 */
class AppStrings(private val context: Context) {
    val appName: String = context.getString(R.string.app_name)
    val cancelled: String = context.getString(R.string.widget_cancelled)
    val noKey: String = context.getString(R.string.widget_no_key)
    val openSettings: String = context.getString(R.string.action_open_settings)
    val refresh: String = context.getString(R.string.action_refresh)
    val console: String = context.getString(R.string.action_open_console)
    val settings: String = context.getString(R.string.action_settings)
    val stale: String = context.getString(R.string.widget_stale)
    val widgetRefreshed: String = context.getString(R.string.widget_refreshed)
    val widgetUpdateFailed: String = context.getString(R.string.widget_update_failed)

    fun windowTitle(id: String): String = when (id) {
        "fiveHour" -> context.getString(R.string.window_five_hour)
        "week" -> context.getString(R.string.window_week)
        "month" -> context.getString(R.string.window_month)
        else -> id
    }

    fun until(date: String): String = context.getString(R.string.widget_until, date)

    fun resets(date: String): String = context.getString(R.string.widget_resets, date)

    fun updated(time: String): String = context.getString(R.string.widget_updated, time)

    fun staleUpdated(time: String): String = context.getString(R.string.widget_stale_updated, time)

    fun error(kind: StoredErrorKind, detail: String?): String = when (kind) {
        StoredErrorKind.NOT_CONFIGURED -> context.getString(R.string.error_not_configured)
        StoredErrorKind.INVALID_KEY -> context.getString(R.string.error_invalid_key)
        StoredErrorKind.SESSION_EXPIRED -> context.getString(R.string.error_session_expired)
        StoredErrorKind.NO_GO_SUBSCRIPTION -> context.getString(R.string.error_no_go)
        StoredErrorKind.INVALID_RESPONSE -> context.getString(R.string.error_invalid_response)
        StoredErrorKind.NETWORK -> context.getString(R.string.error_network, detail.orEmpty())
        StoredErrorKind.SERVER -> context.getString(
            R.string.error_server,
            detail?.toIntOrNull() ?: 0,
        )
        StoredErrorKind.OTHER -> context.getString(R.string.error_other, detail.orEmpty())
    }
}
