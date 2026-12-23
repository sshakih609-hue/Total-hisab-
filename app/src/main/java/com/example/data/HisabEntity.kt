package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "slips")
data class HisabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateISO: String,
    val timeStr: String,
    val market: String,
    val session: String,
    val s1: Int,
    val s2: Int,
    val s3: Int,
    val total: Int,
    val map1Json: String,
    val map2Json: String,
    val map3Json: String,
    val rawText: String,
    val inTotal: Boolean = true,
    val inLoading: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

fun HisabEntity.toDomain(): SlipRecord = SlipRecord(
    id = id,
    dateISO = dateISO,
    timeStr = timeStr,
    market = market,
    session = session,
    s1 = s1,
    s2 = s2,
    s3 = s3,
    total = total,
    map1 = MapJsonCodec.decode(map1Json),
    map2 = MapJsonCodec.decode(map2Json),
    map3 = MapJsonCodec.decode(map3Json),
    rawText = rawText,
    inTotal = inTotal,
    inLoading = inLoading,
)

@Entity(tableName = "saved_charts")
data class SavedChartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
    val map1Json: String,
    val map2Json: String,
    val map3Json: String,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val savedTimeLabel: String = "",
)

fun SavedChartEntity.toDomain(): SavedChartRecord = SavedChartRecord(
    id = id,
    dateISO = dateISO,
    market = market,
    sessionScope = sessionScope,
    s1 = s1,
    s2 = s2,
    s3 = s3,
    total = total,
    lTot = lTot,
    openTotal = openTotal,
    closeTotal = closeTotal,
    jodiFullTotal = jodiFullTotal,
    map1 = MapJsonCodec.decode(map1Json),
    map2 = MapJsonCodec.decode(map2Json),
    map3 = MapJsonCodec.decode(map3Json),
    savedAtMillis = savedAtMillis,
    savedTimeLabel = savedTimeLabel,
)
