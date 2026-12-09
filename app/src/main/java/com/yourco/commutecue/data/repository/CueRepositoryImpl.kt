package com.yourco.commutecue.data.repository

import com.yourco.commutecue.data.local.dao.CueDao
import com.yourco.commutecue.data.local.entity.CueReminder
import com.yourco.commutecue.domain.repository.CueRepository
import kotlinx.coroutines.flow.Flow

/**
 * Deliberately has no DI-framework annotations on it (no @Inject, no @Singleton) so this
 * same class can be wired up either through Hilt (see di/RepositoryModule.kt) or through
 * the manual ServiceLocator (see di/ServiceLocator.kt) without pulling in javax.inject
 * just for a constructor annotation. Pick one wiring approach — not both.
 */
class CueRepositoryImpl(
    private val cueDao: CueDao
) : CueRepository {

    override fun observeAllReminders(): Flow<List<CueReminder>> =
        cueDao.observeAll()

    override fun observeActiveReminders(): Flow<List<CueReminder>> =
        cueDao.observeActive()

    override fun observeReminder(id: Long): Flow<CueReminder?> =
        cueDao.observeById(id)

    override suspend fun getActiveRemindersOnce(): List<CueReminder> =
        cueDao.getActiveOnce()

    override suspend fun getReminder(id: Long): CueReminder? =
        cueDao.getByIdOnce(id)

    override suspend fun saveReminder(reminder: CueReminder): Long =
        cueDao.insert(reminder)

    override suspend fun toggleReminderActive(id: Long) {
        cueDao.toggleActive(id)
    }

    override suspend fun setReminderActive(id: Long, isActive: Boolean) {
        cueDao.setActive(id, isActive)
    }

    override suspend fun deleteReminder(reminder: CueReminder) {
        cueDao.delete(reminder)
    }

    override suspend fun deleteReminderById(id: Long) {
        cueDao.deleteById(id)
    }
}
