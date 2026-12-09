package com.yourco.commutecue.domain.repository

import com.yourco.commutecue.data.local.entity.CueReminder
import kotlinx.coroutines.flow.Flow

/**
 * The single source of truth for cue reminders, as seen by ViewModels, the geofence
 * receiver, and the boot receiver. Everything above this interface — UI, geofence sync —
 * depends on it, never on CueDao or AppDatabase directly.
 */
interface CueRepository {

    fun observeAllReminders(): Flow<List<CueReminder>>

    fun observeActiveReminders(): Flow<List<CueReminder>>

    fun observeReminder(id: Long): Flow<CueReminder?>

    /** One-shot snapshot — use this from the geofence/boot receivers, not the Flow above. */
    suspend fun getActiveRemindersOnce(): List<CueReminder>

    suspend fun getReminder(id: Long): CueReminder?

    /** Inserts a new reminder or replaces one with the same id. Returns the row id. */
    suspend fun saveReminder(reminder: CueReminder): Long

    suspend fun toggleReminderActive(id: Long)

    suspend fun setReminderActive(id: Long, isActive: Boolean)

    suspend fun deleteReminder(reminder: CueReminder)

    suspend fun deleteReminderById(id: Long)
}
