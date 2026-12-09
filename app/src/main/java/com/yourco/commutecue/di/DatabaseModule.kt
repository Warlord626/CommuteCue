package com.yourco.commutecue.di

import android.content.Context
import androidx.room.Room
import com.yourco.commutecue.data.local.AppDatabase
import com.yourco.commutecue.data.local.dao.CueDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Use this file ONLY if you're on Hilt. If you went with ServiceLocator.kt, delete this. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            // No real migrations exist yet at version 1 — this just means a future
            // version bump without a Migration object recreates the table instead
            // of crashing. Replace with real Migrations before you ship a v2 schema.
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()

    @Provides
    fun provideCueDao(database: AppDatabase): CueDao = database.cueDao()
}
