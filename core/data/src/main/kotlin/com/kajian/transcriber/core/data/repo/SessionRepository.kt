package com.kajian.transcriber.core.data.repo

import com.kajian.transcriber.core.data.db.SegmentDao
import com.kajian.transcriber.core.data.db.SegmentEntity
import com.kajian.transcriber.core.data.db.SessionDao
import com.kajian.transcriber.core.data.db.SessionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val segmentDao: SegmentDao,
) {
    fun observeSessions(): Flow<List<SessionEntity>> = sessionDao.observeAll()

    fun observeSegments(sessionId: Long): Flow<List<SegmentEntity>> =
        segmentDao.observeForSession(sessionId)

    suspend fun getSession(id: Long): SessionEntity? = sessionDao.getById(id)

    suspend fun listSegments(sessionId: Long): List<SegmentEntity> =
        segmentDao.listForSession(sessionId)

    suspend fun createSession(title: String, createdAtMs: Long): Long =
        sessionDao.insert(SessionEntity(title = title, createdAtMs = createdAtMs, durationMs = 0))

    suspend fun renameSession(id: Long, title: String) {
        val s = sessionDao.getById(id) ?: return
        sessionDao.update(s.copy(title = title))
    }

    suspend fun finalizeSession(id: Long, durationMs: Long) {
        val s = sessionDao.getById(id) ?: return
        sessionDao.update(s.copy(durationMs = durationMs))
    }

    suspend fun delete(id: Long) = sessionDao.delete(id)

    suspend fun insertSegment(segment: SegmentEntity): Long = segmentDao.insert(segment)

    suspend fun updateSegment(segment: SegmentEntity) = segmentDao.update(segment)

    suspend fun search(query: String): List<SegmentEntity> =
        if (query.isBlank()) emptyList() else segmentDao.search(query.trim())
}
