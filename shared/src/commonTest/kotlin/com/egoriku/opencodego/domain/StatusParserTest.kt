package com.egoriku.opencodego.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatusParserTest {
    private val parser = StatusParser()

    private val sample = """
        {
          "product": "opencode-go",
          "cancelAtPeriodEnd": false,
          "useBalance": true,
          "access": {
            "startsAt": "2026-12-01T00:00:00Z",
            "endsAt": "2026-12-31T23:59:59Z",
            "cancelAtPeriodEnd": true,
            "meters": {
              "fiveHour": {
                "resetsAt": "2026-12-23T15:30:00.123Z",
                "limitMicroCents": "1000000000",
                "usedMicroCents": "250000000"
              },
              "week": {
                "resetsAt": "2026-12-23T18:00:00Z",
                "limitMicroCents": "5000000000",
                "usedMicroCents": "3600000000"
              },
              "month": {
                "resetsAt": "2026-12-28T00:00:00Z",
                "limitMicroCents": "10000000000",
                "usedMicroCents": "9100000000"
              }
            }
          }
        }
    """.trimIndent()

    @Test
    fun parsesFullSnapshot() {
        val result = parser.parse(sample)

        assertTrue(result.isSuccess)
        assertNull(result.errorMessage)
        val snapshot = assertNotNull(result.snapshot)

        assertEquals("opencode-go", snapshot.product)
        assertTrue(snapshot.cancelAtPeriodEnd)
        assertTrue(snapshot.extraUsage)
        assertEquals(1798761599000L, snapshot.endsAtEpochMillis)

        assertEquals(listOf("fiveHour", "week", "month"), snapshot.windows.map { it.id })

        val fiveHour = snapshot.windows[0]
        assertEquals(1_000_000_000L, fiveHour.limitMicroCents)
        assertEquals(250_000_000L, fiveHour.usedMicroCents)
        assertEquals(1798039800123L, fiveHour.resetsAtEpochMillis)
        assertEquals(0.25, fiveHour.pct)
        assertEquals(25, fiveHour.percent)
        assertEquals(UsageLevel.NORMAL, fiveHour.level)
        assertEquals("$2.50", fiveHour.usedFormatted)
        assertEquals("$10", fiveHour.limitFormatted)

        val week = snapshot.windows[1]
        assertEquals(0.72, week.pct)
        assertEquals(72, week.percent)
        assertEquals(UsageLevel.WARNING, week.level)

        val month = snapshot.windows[2]
        assertEquals(0.91, month.pct)
        assertEquals(91, month.percent)
        assertEquals(UsageLevel.CRITICAL, month.level)
        assertEquals("$91", month.usedFormatted)
        assertEquals("$100", month.limitFormatted)
    }

    @Test
    fun exposesMonthlyPercent() {
        val snapshot = assertNotNull(parser.parse(sample).snapshot)

        assertEquals(91, snapshot.monthlyPercent)
        assertEquals(WINDOW_ID_MONTH, snapshot.monthWindow?.id)
    }

    @Test
    fun skipsUnknownAndMissingMeters() {
        val json = """
            {
              "access": {
                "meters": {
                  "week": {
                    "resetsAt": "2026-12-23T18:00:00Z",
                    "limitMicroCents": 5000000000,
                    "usedMicroCents": 1000000000
                  },
                  "unknown": {
                    "resetsAt": "2026-12-23T18:00:00Z",
                    "limitMicroCents": 1,
                    "usedMicroCents": 1
                  }
                }
              }
            }
        """.trimIndent()

        val snapshot = assertNotNull(parser.parse(json).snapshot)

        assertEquals(listOf("week"), snapshot.windows.map { it.id })
        assertEquals(0.2, snapshot.windows.single().pct)
    }

    @Test
    fun appliesDefaultsForOptionalFields() {
        val json = """
            {
              "cancelAtPeriodEnd": true,
              "access": {
                "meters": {
                  "month": {
                    "resetsAt": "2026-12-28T00:00:00Z",
                    "limitMicroCents": "100",
                    "usedMicroCents": "0"
                  }
                }
              }
            }
        """.trimIndent()

        val snapshot = assertNotNull(parser.parse(json).snapshot)

        assertEquals("", snapshot.product)
        assertTrue(snapshot.cancelAtPeriodEnd)
        assertFalse(snapshot.extraUsage)
        assertNull(snapshot.endsAtEpochMillis)
        assertEquals(0, snapshot.monthlyPercent)
    }

    @Test
    fun rejectsMalformedJson() {
        val result = parser.parse("{not json")

        assertNull(result.snapshot)
        assertNotNull(result.errorMessage)
        assertFalse(result.isSuccess)
    }

    @Test
    fun rejectsResponseWithoutAccess() {
        val result = parser.parse("""{"product":"opencode-go"}""")

        assertNull(result.snapshot)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun rejectsResponseWithoutKnownMeters() {
        val result = parser.parse("""{"access":{"meters":{}}}""")

        assertNull(result.snapshot)
        assertEquals("Response contains no usage meters", result.errorMessage)
    }

    @Test
    fun rejectsInvalidAmount() {
        val json = """
            {
              "access": {
                "meters": {
                  "month": {
                    "resetsAt": "2026-12-28T00:00:00Z",
                    "limitMicroCents": "abc",
                    "usedMicroCents": "0"
                  }
                }
              }
            }
        """.trimIndent()

        val result = parser.parse(json)

        assertNull(result.snapshot)
        assertEquals("Invalid amount 'limitMicroCents'", result.errorMessage)
    }

    @Test
    fun rejectsInvalidTimestamp() {
        val json = """
            {
              "access": {
                "meters": {
                  "month": {
                    "resetsAt": "tomorrow",
                    "limitMicroCents": "1",
                    "usedMicroCents": "0"
                  }
                }
              }
            }
        """.trimIndent()

        val result = parser.parse(json)

        assertNull(result.snapshot)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun skipsRollingWindowWhenResetTimestampIsNull() {
        val json = """
            {
              "product": "go",
              "useBalance": false,
              "access": {
                "endsAt": "2027-01-27T13:51:15Z",
                "cancelAtPeriodEnd": false,
                "meters": {
                  "fiveHour": {
                    "resetsAt": null,
                    "limitMicroCents": "12000000000",
                    "usedMicroCents": "8000000"
                  },
                  "week": {
                    "resetsAt": "2027-01-04T00:00:00Z",
                    "limitMicroCents": "30000000000",
                    "usedMicroCents": "370000000"
                  },
                  "month": {
                    "resetsAt": "2027-01-27T13:51:15Z",
                    "limitMicroCents": "60000000000",
                    "usedMicroCents": "880000000"
                  }
                }
              }
            }
        """.trimIndent()

        val result = parser.parse(json)

        assertTrue(result.isSuccess)
        val snapshot = assertNotNull(result.snapshot)
        assertEquals(listOf("week", "month"), snapshot.windows.map { it.id })
        assertEquals(1, snapshot.windows[0].percent)
        assertTrue(snapshot.windows.all { it.amountsAvailable })
        assertTrue(snapshot.extraUsageAvailable)
    }

    @Test
    fun fallsBackToPeriodEndForMissingMonthReset() {
        val json = """
            {
              "access": {
                "endsAt": "2027-01-27T13:51:15Z",
                "meters": {
                  "month": {
                    "resetsAt": null,
                    "limitMicroCents": "60000000000",
                    "usedMicroCents": "6000000000"
                  }
                }
              }
            }
        """.trimIndent()

        val result = parser.parse(json)

        val snapshot = assertNotNull(result.snapshot)
        assertEquals(listOf("month"), snapshot.windows.map { it.id })
        assertEquals(1801057875000L, snapshot.windows.single().resetsAtEpochMillis)
    }

    @Test
    fun reportsEndedSubscriptionWhenAccessIsNull() {
        val result = parser.parse("""{"product":"go","access":null}""")

        assertNull(result.snapshot)
        assertEquals(ParseErrorKind.NO_SUBSCRIPTION, result.errorKind)
    }

    @Test
    fun parsesApiKeyUsageEndpoint() {
        val json = """
            {
              "usage": {
                "rolling": {
                  "status": "ok",
                  "percent": 0,
                  "resetsAt": "2026-12-29T10:39:13.038Z"
                },
                "weekly": {
                  "status": "ok",
                  "percent": 1,
                  "resetsAt": "2027-01-04T00:00:00.000Z"
                },
                "monthly": {
                  "status": "ok",
                  "percent": 1,
                  "resetsAt": "2027-01-27T13:51:15.000Z"
                }
              }
            }
        """.trimIndent()

        val result = parser.parse(json)

        assertTrue(result.isSuccess)
        val snapshot = assertNotNull(result.snapshot)
        assertEquals(listOf("fiveHour", "week", "month"), snapshot.windows.map { it.id })
        assertEquals(listOf(0, 1, 1), snapshot.windows.map { it.percent })
        assertTrue(snapshot.windows.none { it.amountsAvailable })
        assertFalse(snapshot.extraUsageAvailable)
        assertNull(snapshot.endsAtEpochMillis)
    }
}
