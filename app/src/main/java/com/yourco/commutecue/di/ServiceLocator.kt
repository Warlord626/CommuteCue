package com.yourco.commutecue.di

import android.content.Context
import androidx.room.Room
import com.yourco.commutecue.data.local.AppDatabase
import com.yourco.commutecue.data.repository.CueRepositoryImpl
import com.yourco.commutecue.domain.repository.CueRepository
import com.yourco.commutecue.geofencing.GeofenceManager
import com.yourco.commutecue.location.CurrentLocationProvider

/**
 * Manual DI alternative to DatabaseModule.kt + RepositoryModule.kt — use ONE approach,
 * not both. Delete the two Hilt module files (and the Hilt Gradle plugin/dependencies)
 * if you use this instead.
 *
 * Wire it up in your Application class:
 *
 *     class CommuteCueApp : Application() {
 *         lateinit var serviceLocator: ServiceLocator
 *             private set
 *
 *         override fun onCreate() {
 *             super.onCreate()
 *             serviceLocator = ServiceLocator(this)
 *         }
 *     }
 *
 * and read it from an Activity or ViewModel factory with:
 *
 *     val repository = (application as CommuteCueApp).serviceLocator.cueRepository
 */
class ServiceLocator(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()
    }

    val cueRepository: CueRepository by lazy {
        CueRepositoryImpl(database.cueDao())
    }

    val geofenceManager: GeofenceManager by lazy {
        GeofenceManager(appContext)
    }

    val currentLocationProvider: CurrentLocationProvider by lazy {
        CurrentLocationProvider(appContext)
    }
}
