package com.breatheonline.breathe.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.breatheonline.breathe.data.models.MeditationSession
import kotlinx.coroutines.flow.Flow

data class DayTotal(val date: String, val totalDuration: Int)

@Dao
interface MeditationDao {
    @Query("SELECT * FROM meditation_sessions ORDER BY date DESC")
    fun getAllSessions(): Flow<List<MeditationSession>>

    @Query("SELECT * FROM meditation_sessions ORDER BY date DESC")
    suspend fun getSessionsOnce(): List<MeditationSession>

    @Query("""
        SELECT date(date/1000, 'unixepoch', 'localtime') as date, SUM(duration) as totalDuration 
        FROM meditation_sessions 
        GROUP BY date
    """)
    fun getTotalsByDay(): Flow<List<DayTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: MeditationSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<MeditationSession>)

    @Query("UPDATE meditation_sessions SET isSynced = 1, remoteId = :remoteId WHERE id = :id")
    suspend fun linkToServer(id: Int, remoteId: String)

    @Query("DELETE FROM meditation_sessions WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Int>)

    @Query("DELETE FROM meditation_sessions WHERE isSynced = 1")
    suspend fun deleteSynced()

    @Query("DELETE FROM meditation_sessions")
    suspend fun deleteAll()

    /** One transaction, so screens never see a half-applied sync. */
    @Transaction
    suspend fun applyServerState(
        link: Map<Int, String>,
        insert: List<MeditationSession>,
        delete: List<Int>,
    ) {
        link.forEach { (id, remoteId) -> linkToServer(id, remoteId) }
        if (insert.isNotEmpty()) insertAll(insert)
        // SQLite limits the number of bound arguments per statement
        delete.chunked(500).forEach { deleteByIds(it) }
    }
}
