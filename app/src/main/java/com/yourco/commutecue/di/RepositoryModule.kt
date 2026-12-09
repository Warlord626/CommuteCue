package com.yourco.commutecue.di

import com.yourco.commutecue.data.local.dao.CueDao
import com.yourco.commutecue.data.repository.CueRepositoryImpl
import com.yourco.commutecue.domain.repository.CueRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Use this file ONLY if you're on Hilt. If you went with ServiceLocator.kt, delete this. */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideCueRepository(cueDao: CueDao): CueRepository =
        CueRepositoryImpl(cueDao)
}
