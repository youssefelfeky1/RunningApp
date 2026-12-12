package com.elfeky.runningapp.presentation.di

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import com.elfeky.runningapp.data.db.RunDAO
import com.elfeky.runningapp.data.db.RunningDatabase
import com.elfeky.runningapp.data.repositories.MainRepositoryImpl
import com.elfeky.runningapp.domain.repositories.MainRepository as MainRepositoryInterface

import com.elfeky.runningapp.other.Constants.RUNNING_DATABASE_NAME
import com.elfeky.runningapp.other.Constants.SHARED_PREFERENCES_NAME
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideRunningDatabase(
        @ApplicationContext app: Context
    ) = Room.databaseBuilder(
        app,
        RunningDatabase::class.java,
        RUNNING_DATABASE_NAME
    ).build()

    @Provides
    @Singleton
    fun provideRunDao(db: RunningDatabase) = db.getRunDao()

    @Provides
    @Singleton
    fun provideSharedPreferences(
        @ApplicationContext app: Context
    ): SharedPreferences = app.getSharedPreferences(SHARED_PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Provides
    @Singleton
    fun provideMainRepository(
        runDao: RunDAO,
        sharedPreferences: SharedPreferences
    ): MainRepositoryInterface = MainRepositoryImpl(runDao, sharedPreferences)
}
