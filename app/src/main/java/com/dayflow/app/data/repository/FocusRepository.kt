package com.dayflow.app.data.repository

import com.dayflow.app.data.local.dao.FocusSessionDao
import com.dayflow.app.data.local.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusRepository @Inject constructor(
    private val focusSessionDao: FocusSessionDao
) {
    fun observeAllSessions(): Flow<List<FocusSessionEntity>> = focusSessionDao.observeAllSessions()

    fun observeTodaySessions(): Flow<List<FocusSessionEntity>> {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val end = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return focusSessionDao.observeSessionsInRange(start, end)
    }

    suspend fun recordSession(session: FocusSessionEntity): Long = focusSessionDao.insertSession(session)
}
