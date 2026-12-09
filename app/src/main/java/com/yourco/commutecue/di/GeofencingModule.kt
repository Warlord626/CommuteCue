package com.yourco.commutecue.di

import android.content.Context
import com.yourco.commutecue.geofencing.GeofenceManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Use this file ONLY if you're on Hilt. If you went with ServiceLocator.kt, delete this. */
@Module
@InstallIn(SingletonComponent::class)
object GeofencingModule {

    @Provides
    @Singleton
    fun provideGeofenceManager(@ApplicationContext context: Context): GeofenceManager =
        GeofenceManager(context)
}
