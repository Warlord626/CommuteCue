package com.yourco.commutecue.di

import android.content.Context
import com.yourco.commutecue.location.CurrentLocationProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Use this file ONLY if you're on Hilt. If you went with ServiceLocator.kt, delete this. */
@Module
@InstallIn(SingletonComponent::class)
object LocationModule {

    @Provides
    @Singleton
    fun provideCurrentLocationProvider(@ApplicationContext context: Context): CurrentLocationProvider =
        CurrentLocationProvider(context)
}
