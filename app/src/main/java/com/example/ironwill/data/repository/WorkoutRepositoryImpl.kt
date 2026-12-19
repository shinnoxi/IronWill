package com.example.ironwill.data.repository

import androidx.room.withTransaction
import com.example.ironwill.data.local.AppDatabase
import com.example.ironwill.data.local.WorkoutDao
import com.example.ironwill.data.mapper.toDomain
import com.example.ironwill.data.mapper.toEntities
import com.example.ironwill.domain.model.WorkoutSession
import com.example.ironwill.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutRepositoryImpl(
    private val database: AppDatabase,
    private val dao: WorkoutDao
) : WorkoutRepository {

    override fun observeAllSessions(): Flow<List<WorkoutSession>> {
        return dao.observeAllSessions().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getSessionById(id: String): WorkoutSession? {
        return dao.getSessionById(id)?.toDomain()
    }

    override suspend fun insertSession(session: WorkoutSession) {
        val (sessionEntity, setEntities) = session.toEntities()
        database.withTransaction {
            dao.insertSession(sessionEntity)
            if (setEntities.isNotEmpty()) {
                dao.insertSets(setEntities)
            }
        }
    }

    override suspend fun deleteSession(id: String) {
        dao.deleteSession(id)
    }
}
