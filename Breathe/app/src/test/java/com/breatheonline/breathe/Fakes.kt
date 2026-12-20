package com.breatheonline.breathe

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.breatheonline.breathe.data.local.dao.DayTotal
import com.breatheonline.breathe.data.local.dao.MeditationDao
import com.breatheonline.breathe.data.models.MeditationSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files

/** Implements any interface with one lambda: (method name, arguments) -> result. */
internal inline fun <reified T> fake(crossinline handler: (String, Array<Any?>) -> Any?): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
        handler(method.name, args ?: emptyArray())
    } as T

/** The Android Keystore does not exist on the JVM, so TokenManager falls back to these plain prefs. */
internal class FakeContext(var token: String? = null) : ContextWrapper(null) {
    private val files = Files.createTempDirectory("breathe-test").toFile()

    override fun getApplicationContext(): Context = this
    override fun getFilesDir(): File = files
    override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
        fake { method, _ -> if (method == "getString") token else error("Unexpected prefs call: $method") }
}

internal class FakeMeditationDao(initial: List<MeditationSession> = emptyList()) : MeditationDao {
    val rows = MutableStateFlow(initial)

    override fun getAllSessions(): Flow<List<MeditationSession>> = rows
    override suspend fun getSessionsOnce() = rows.value
    override fun getTotalsByDay(): Flow<List<DayTotal>> = error("not used")

    override suspend fun insertSession(session: MeditationSession): Long {
        val id = if (session.id != 0) session.id else (rows.value.maxOfOrNull { it.id } ?: 0) + 1
        rows.value += session.copy(id = id)
        return id.toLong()
    }

    override suspend fun insertAll(sessions: List<MeditationSession>) = sessions.forEach { insertSession(it) }

    override suspend fun linkToServer(id: Int, remoteId: String) {
        rows.value = rows.value.map { if (it.id == id) it.copy(isSynced = true, remoteId = remoteId) else it }
    }

    override suspend fun deleteByIds(ids: List<Int>) { rows.value = rows.value.filter { it.id !in ids } }
    override suspend fun deleteSynced() { rows.value = rows.value.filterNot { it.isSynced } }
    override suspend fun deleteAll() { rows.value = emptyList() }
}
