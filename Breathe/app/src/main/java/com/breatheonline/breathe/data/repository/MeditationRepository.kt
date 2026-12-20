package com.breatheonline.breathe.data.repository

import com.breatheonline.breathe.data.local.dao.DayTotal
import com.breatheonline.breathe.data.local.dao.MeditationDao
import com.breatheonline.breathe.data.models.MeditationSession
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MeditationRepository @Inject constructor(
    private val dao: MeditationDao
) {
    fun getAllSessions(): Flow<List<MeditationSession>> = dao.getAllSessions()

    fun getTotalsByDay(): Flow<List<DayTotal>> = dao.getTotalsByDay()

    suspend fun getSessionsOnce(): List<MeditationSession> = dao.getSessionsOnce()

    suspend fun insertSession(session: MeditationSession): Long = dao.insertSession(session)

    suspend fun linkToServer(id: Int, remoteId: String) = dao.linkToServer(id, remoteId)

    suspend fun applyServerState(
        link: Map<Int, String>,
        insert: List<MeditationSession>,
        delete: List<Int>,
    ) = dao.applyServerState(link, insert, delete)

    suspend fun deleteSessions(ids: List<Int>) = dao.deleteByIds(ids)

    /** Sign-out: removes what is safely on the server, keeps sessions not uploaded yet. */
    suspend fun deleteSynced() = dao.deleteSynced()

    suspend fun deleteAll() = dao.deleteAll()
}
