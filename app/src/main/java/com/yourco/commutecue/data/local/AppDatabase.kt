package com.yourco.commutecue.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.yourco.commutecue.data.local.dao.CueDao
import com.yourco.commutecue.data.local.entity.CueReminder

@Database(
    entities = [CueReminder::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cueDao(): CueDao

    companion object {
        const val DATABASE_NAME = "commutecue.db"
    }
}
