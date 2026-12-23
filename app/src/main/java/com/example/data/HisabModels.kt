package com.example.data

import org.json.JSONObject

enum class AppLang { HI, EN }
enum class UnitMode { RS, PTS }
enum class AppTab { HISAB, CHART, SLIP, CONTROL, HISTORY }
enum class ChartTab { ANK1, JODI, PANNA }
enum class ChartScope { SESSION, OPEN_CLOSE }
enum class PannaFilter { ALL, SP, DP, TP }
enum class SlipFormat { ALL, ANK1, ANK2, ANK3, COMPACT }
enum class SlipViewMode { MARKET, MSG }
enum class HistoryViewMode { DAILY, SLIPS, SAVED_CHARTS }
enum class ControlStatusFilter { ALL, TOTAL_OFF, LOAD_OFF, BOTH_OFF }

fun formatAmount(value: Int, unit: UnitMode): String =
    if (unit == UnitMode.RS) "₹$value" else "$value Pts"

data class ParsedResult(
    val map1: Map<String, Int> = emptyMap(),
    val map2: Map<String, Int> = emptyMap(),
    val map3: Map<String, Int> = emptyMap(),
    val skippedTokens: List<String> = emptyList(),
) {
    val s1: Int get() = map1.values.sum()
    val s2: Int get() = map2.values.sum()
    val s3: Int get() = map3.values.sum()
    val total: Int get() = s1 + s2 + s3
}

data class SlipRecord(
    val id: Long,
    val dateISO: String,
    val timeStr: String,
    val market: String,
    val session: String,
    val s1: Int,
    val s2: Int,
    val s3: Int,
    val total: Int,
    val map1: Map<String, Int>,
    val map2: Map<String, Int>,
    val map3: Map<String, Int>,
    val rawText: String,
    val inTotal: Boolean,
    val inLoading: Boolean,
    val cloudId: String = "",
    val authorId: String = "",
    val authorName: String = "",
)

data class DailyMarketGroup(
    val key: String,
    val dateISO: String,
    val market: String,
    val s1: Int,
    val s2: Int,
    val s3: Int,
    val total: Int,
    val lTot: Int,
    val openTotal: Int,
    val closeTotal: Int,
    val jodiFullTotal: Int,
    val totalCount: Int,
    val loadCount: Int,
    val map1: Map<String, Int>,
    val map2: Map<String, Int>,
    val map3: Map<String, Int>,
    val slips: List<SlipRecord>,
)

data class SavedChartRecord(
    val id: Long,
    val dateISO: String,
    val market: String,
    val sessionScope: String,
    val s1: Int,
    val s2: Int,
    val s3: Int,
    val total: Int,
    val lTot: Int,
    val openTotal: Int,
    val closeTotal: Int,
    val jodiFullTotal: Int,
    val map1: Map<String, Int>,
    val map2: Map<String, Int>,
    val map3: Map<String, Int>,
    val savedAtMillis: Long,
    val savedTimeLabel: String,
)

data class FullChartSnapshot(
    val title: String,
    val dateISO: String,
    val market: String,
    val sessionScope: String,
    val s1: Int,
    val s2: Int,
    val s3: Int,
    val total: Int,
    val lTot: Int,
    val openTotal: Int,
    val closeTotal: Int,
    val jodiFullTotal: Int,
    val map1: Map<String, Int>,
    val map2: Map<String, Int>,
    val map3: Map<String, Int>,
    val isSavedCopy: Boolean = false,
    val savedChartId: Long? = null,
    val savedTimeLabel: String = "",
)

data class SlipCardData(
    val id: String,
    val title: String,
    val subtitle: String,
    val text: String,
    val dateISO: String,
    val market: String,
    val session: String,
)

object MapJsonCodec {
    fun encode(map: Map<String, Int>): String {
        val obj = JSONObject()
        for ((k, v) in map) {
            if (v > 0) obj.put(k, v)
        }
        return obj.toString()
    }

    fun decode(json: String): Map<String, Int> {
        if (json.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val result = LinkedHashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optInt(k, 0)
                if (v > 0) result[k] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }
}

fun mergeInto(target: MutableMap<String, Int>, source: Map<String, Int>) {
    for ((k, v) in source) {
        if (v > 0) target[k] = (target[k] ?: 0) + v
    }
}
