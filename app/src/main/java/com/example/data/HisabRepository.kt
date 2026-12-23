package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HisabRepository(
    context: Context,
    private val dao: HisabDao = HisabDatabase.getInstance(context).hisabDao(),
) {
    private val prefs = context.getSharedPreferences("total_hisab_prefs", Context.MODE_PRIVATE)

    val allSlips: Flow<List<SlipRecord>> = dao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val allSavedCharts: Flow<List<SavedChartRecord>> = dao.observeAllSavedCharts().map { list ->
        list.map { it.toDomain() }
    }

    fun getLockedMarket(): String = prefs.getString(KEY_MARKET, "कल्याण") ?: "कल्याण"
    fun getLockedSession(): String = prefs.getString(KEY_SESSION, "ओपन") ?: "ओपन"
    fun getLanguage(): AppLang =
        if (prefs.getString(KEY_LANG, "hi") == "en") AppLang.EN else AppLang.HI

    fun getUnitMode(): UnitMode =
        if (prefs.getString(KEY_UNIT, "rs") == "pts") UnitMode.PTS else UnitMode.RS

    fun saveLockedSelection(market: String, session: String) {
        prefs.edit()
            .putString(KEY_MARKET, market)
            .putString(KEY_SESSION, session)
            .apply()
    }

    fun saveLanguage(lang: AppLang) {
        prefs.edit().putString(KEY_LANG, if (lang == AppLang.EN) "en" else "hi").apply()
    }

    fun saveUnitMode(unit: UnitMode) {
        prefs.edit().putString(KEY_UNIT, if (unit == UnitMode.PTS) "pts" else "rs").apply()
    }

    suspend fun saveSlip(
        dateISO: String,
        timeStr: String,
        market: String,
        session: String,
        parsed: ParsedResult,
        rawText: String,
    ) {
        dao.insert(
            HisabEntity(
                dateISO = dateISO,
                timeStr = timeStr,
                market = market,
                session = session,
                s1 = parsed.s1,
                s2 = parsed.s2,
                s3 = parsed.s3,
                total = parsed.total,
                map1Json = MapJsonCodec.encode(parsed.map1),
                map2Json = MapJsonCodec.encode(parsed.map2),
                map3Json = MapJsonCodec.encode(parsed.map3),
                rawText = rawText,
                inTotal = true,
                inLoading = true,
            ),
        )
    }

    suspend fun saveChartSnapshot(
        snapshot: FullChartSnapshot,
        savedTimeLabel: String,
    ): Long = dao.insertSavedChart(
        SavedChartEntity(
            dateISO = snapshot.dateISO,
            market = snapshot.market,
            sessionScope = snapshot.sessionScope,
            s1 = snapshot.s1,
            s2 = snapshot.s2,
            s3 = snapshot.s3,
            total = snapshot.total,
            lTot = snapshot.lTot,
            openTotal = snapshot.openTotal,
            closeTotal = snapshot.closeTotal,
            jodiFullTotal = snapshot.jodiFullTotal,
            map1Json = MapJsonCodec.encode(snapshot.map1),
            map2Json = MapJsonCodec.encode(snapshot.map2),
            map3Json = MapJsonCodec.encode(snapshot.map3),
            savedTimeLabel = savedTimeLabel,
        ),
    )

    suspend fun deleteSavedChart(id: Long) = dao.deleteSavedChartById(id)

    suspend fun toggleInTotal(slip: SlipRecord) = dao.updateInTotal(slip.id, !slip.inTotal)
    suspend fun toggleInLoading(slip: SlipRecord) = dao.updateInLoading(slip.id, !slip.inLoading)
    suspend fun setInTotalForIds(ids: List<Long>, value: Boolean) {
        if (ids.isNotEmpty()) dao.updateInTotalForIds(ids, value)
    }
    suspend fun setInLoadingForIds(ids: List<Long>, value: Boolean) {
        if (ids.isNotEmpty()) dao.updateInLoadingForIds(ids, value)
    }
    suspend fun deleteSlip(id: Long) = dao.deleteById(id)
    suspend fun deleteDay(dateISO: String, market: String) = dao.deleteDay(dateISO, market)
    suspend fun deleteMarketSession(dateISO: String, market: String, session: String) =
        dao.deleteMarketSession(dateISO, market, session)

    companion object {
        private const val KEY_MARKET = "locked_market"
        private const val KEY_SESSION = "locked_session"
        private const val KEY_LANG = "lang"
        private const val KEY_UNIT = "unit"
    }
}
