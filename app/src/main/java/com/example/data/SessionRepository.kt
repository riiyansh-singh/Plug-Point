package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val dao = database.chargingSessionDao()
    val preferencesManager = PreferencesManager(context)

    val allSessions: Flow<List<ChargingSession>> = dao.getAllSessions()

    suspend fun insertSession(session: ChargingSession): Long {
        return dao.insertSession(session)
    }

    suspend fun getSessionById(id: Int): ChargingSession? {
        return dao.getSessionById(id)
    }

    suspend fun deleteSession(session: ChargingSession) {
        dao.deleteSession(session)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
