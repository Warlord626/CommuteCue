package com.yourco.commutecue.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.yourco.commutecue.data.local.entity.CueReminder
import kotlinx.coroutines.flow.Flow

@Dao
interface CueDao {

    // --- Flow-based reads (for UI collection) -----------------------------

    @Query("SELECT * FROM cue_reminders ORDER BY created_at DESC")
    fun observeAll(): Flow<List<CueReminder>>

    @Query("SELECT * FROM cue_reminders WHERE is_active = 1 ORDER BY created_at DESC")
    fun observeActive(): Flow<List<CueReminder>>

    @Query("SELECT * FROM cue_reminders WHERE id = :id")
    fun observeById(id: Long): Flow<CueReminder?>

    // --- One-shot reads (for the geofence receiver / boot re-registration,
    //     where you want a single snapshot, not a live subscription) --------

    @Query("SELECT * FROM cue_reminders WHERE is_active = 1")
    suspend fun getActiveOnce(): List<CueReminder>

    @Query("SELECT * FROM cue_reminders WHERE id = :id")
    suspend fun getByIdOnce(id: Long): CueReminder?

    // --- Writes -------------------------------------------------------------

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: CueReminder): Long

    @Update
    suspend fun update(reminder: CueReminder)

    /** Flips the current value — `NOT is_active` works because SQLite stores booleans as 0/1. */
    @Query("UPDATE cue_reminders SET is_active = NOT is_active WHERE id = :id")
    suspend fun toggleActive(id: Long)

    @Query("UPDATE cue_reminders SET is_active = :isActive WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean)

    @Delete
    suspend fun delete(reminder: CueReminder)

    @Query("DELETE FROM cue_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
