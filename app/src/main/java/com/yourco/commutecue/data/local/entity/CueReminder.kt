package com.yourco.commutecue.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single saved location the user wants to be reminded about when they enter its radius.
 *
 * This doubles as both the Room entity and the model passed around the rest of the app.
 * Nothing here is Android- or Room-specific enough (beyond the annotations, which are
 * compile-time only) to justify a separate domain model and a mapping layer. Add one later
 * if that changes — the repository interface below is the seam where it would go.
 */
@Entity(tableName = "cue_reminders")
data class CueReminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val title: String,

    val note: String,

    val latitude: Double,

    val longitude: Double,

    @ColumnInfo(name = "radius_meters")
    val radiusMeters: Float,

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
