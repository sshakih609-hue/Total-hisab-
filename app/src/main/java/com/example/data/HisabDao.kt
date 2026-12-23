package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HisabDao {
    @Query("SELECT * FROM slips ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<HisabEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HisabEntity): Long

    @Query("UPDATE slips SET inTotal = :inTotal WHERE id = :id")
    suspend fun updateInTotal(id: Long, inTotal: Boolean)

    @Query("UPDATE slips SET inLoading = :inLoading WHERE id = :id")
    suspend fun updateInLoading(id: Long, inLoading: Boolean)

    @Query("UPDATE slips SET inTotal = :inTotal WHERE id IN (:ids)")
    suspend fun updateInTotalForIds(ids: List<Long>, inTotal: Boolean)

    @Query("UPDATE slips SET inLoading = :inLoading WHERE id IN (:ids)")
    suspend fun updateInLoadingForIds(ids: List<Long>, inLoading: Boolean)

    @Query("DELETE FROM slips WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM slips WHERE dateISO = :dateISO AND market = :market")
    suspend fun deleteDay(dateISO: String, market: String)

    @Query("DELETE FROM slips WHERE dateISO = :dateISO AND market = :market AND session = :session")
    suspend fun deleteMarketSession(dateISO: String, market: String, session: String)

    @Query("SELECT * FROM saved_charts ORDER BY savedAtMillis DESC, id DESC")
    fun observeAllSavedCharts(): Flow<List<SavedChartEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedChart(entity: SavedChartEntity): Long

    @Query("DELETE FROM saved_charts WHERE id = :id")
    suspend fun deleteSavedChartById(id: Long)
}
