package com.egoriku.opencodego.domain

import kotlin.math.roundToLong
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Parses the raw JSON body of the OpenCode Go status endpoint into domain models.
 *
 * The network call itself stays platform-native; clients only hand over the response body.
 */
class StatusParser {
    private class NoSubscriptionException : Exception("No active OpenCode Go subscription")

    fun parse(json: String): ParseResult = try {
        val root = Json.parseToJsonElement(json).jsonObject
        val snapshot = if (root["usage"] is JsonObject) {
            parseUsageApi(root)
        } else {
            parseSnapshot(root)
        }
        ParseResult(snapshot = snapshot, errorMessage = null)
    } catch (e: NoSubscriptionException) {
        ParseResult(
            snapshot = null,
            errorMessage = e.message,
            errorKind = ParseErrorKind.NO_SUBSCRIPTION,
        )
    } catch (e: Exception) {
        ParseResult(
            snapshot = null,
            errorMessage = e.message ?: "Invalid response",
            errorKind = ParseErrorKind.INVALID_RESPONSE,
        )
    }

    private fun parseSnapshot(root: JsonObject): StatusSnapshot {
        val accessElement = root["access"]
        if (accessElement == null || accessElement is JsonNull) {
            throw NoSubscriptionException()
        }
        val access = accessElement as? JsonObject
            ?: throw IllegalArgumentException("Invalid object 'access'")
        val meters = access.requiredObject("meters")
        val endsAtMillis = access.optionalString("endsAt")?.let(::parseIsoMillis)

        val windows = METER_KEYS.mapNotNull { (meterKey, windowId) ->
            val meter = meters[meterKey] as? JsonObject ?: return@mapNotNull null
            val limit = meter.requiredMicroCents("limitMicroCents")
            val used = meter.requiredMicroCents("usedMicroCents")
            // The Console schema marks fiveHour.resetsAt nullable when no rolling window is active.
            // Month can omit its reset and fall back to the billing period end.
            val fallbackReset = if (windowId == WINDOW_ID_MONTH) endsAtMillis else null
            val resetsAt = meter.optionalString("resetsAt")?.let(::parseIsoMillis)
                ?: fallbackReset
                ?: return@mapNotNull null
            UsageWindow(
                id = windowId,
                limitMicroCents = limit,
                usedMicroCents = used,
                resetsAtEpochMillis = resetsAt,
            )
        }

        if (windows.isEmpty()) {
            throw IllegalArgumentException("Response contains no usage meters")
        }

        return StatusSnapshot(
            product = root.optionalString("product") ?: "",
            cancelAtPeriodEnd = access.optionalBoolean("cancelAtPeriodEnd")
                ?: root.optionalBoolean("cancelAtPeriodEnd")
                ?: false,
            extraUsage = root.optionalBoolean("useBalance") ?: false,
            endsAtEpochMillis = endsAtMillis,
            windows = windows,
        )
    }

    private fun parseUsageApi(root: JsonObject): StatusSnapshot {
        val usage = root.requiredObject("usage")
        val windows = USAGE_METER_KEYS.mapNotNull { (meterKey, windowId) ->
            val meter = usage[meterKey] as? JsonObject ?: return@mapNotNull null
            val percent = meter.optionalDouble("percent") ?: return@mapNotNull null
            val resetsAt = meter.optionalString("resetsAt")?.let(::parseIsoMillis)
                ?: return@mapNotNull null
            val scale = 100_000_000L
            UsageWindow(
                id = windowId,
                limitMicroCents = scale,
                usedMicroCents = (percent.coerceIn(0.0, 100.0) * 1_000_000.0).roundToLong(),
                resetsAtEpochMillis = resetsAt,
                amountsAvailable = false,
            )
        }

        if (windows.isEmpty()) {
            throw IllegalArgumentException("Response contains no usage meters")
        }

        return StatusSnapshot(
            product = "",
            cancelAtPeriodEnd = false,
            extraUsage = false,
            endsAtEpochMillis = null,
            windows = windows,
            extraUsageAvailable = false,
        )
    }

    private fun JsonObject.requiredObject(key: String): JsonObject =
        this[key] as? JsonObject ?: throw IllegalArgumentException("Missing object '$key'")

    private fun JsonObject.optionalString(key: String): String? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        return primitive.takeIf { it.isString }?.content
    }

    private fun JsonObject.requiredString(key: String): String =
        optionalString(key) ?: throw IllegalArgumentException("Missing string '$key'")

    private fun JsonObject.optionalBoolean(key: String): Boolean? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        return primitive.booleanOrNull
    }

    private fun JsonObject.optionalDouble(key: String): Double? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        return primitive.content.toDoubleOrNull()
    }

    private fun JsonObject.requiredMicroCents(key: String): Long {
        val primitive = this[key] as? JsonPrimitive
            ?: throw IllegalArgumentException("Missing amount '$key'")
        return primitive.content.toLongOrNull()
            ?: throw IllegalArgumentException("Invalid amount '$key'")
    }

    private fun parseIsoMillis(value: String): Long = try {
        Instant.parse(value).toEpochMilliseconds()
    } catch (e: Exception) {
        throw IllegalArgumentException("Invalid timestamp '$value'", e)
    }

    private companion object {
        val METER_KEYS: List<Pair<String, String>> = listOf(
            WINDOW_ID_FIVE_HOUR to WINDOW_ID_FIVE_HOUR,
            WINDOW_ID_WEEK to WINDOW_ID_WEEK,
            WINDOW_ID_MONTH to WINDOW_ID_MONTH,
        )
        val USAGE_METER_KEYS: List<Pair<String, String>> = listOf(
            "rolling" to WINDOW_ID_FIVE_HOUR,
            "weekly" to WINDOW_ID_WEEK,
            "monthly" to WINDOW_ID_MONTH,
        )
    }
}
