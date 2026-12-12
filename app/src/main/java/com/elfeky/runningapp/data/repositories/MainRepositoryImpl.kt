package com.elfeky.runningapp.data.repositories

import android.content.SharedPreferences
import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.data.db.RunDAO
import com.elfeky.runningapp.other.Constants.KEY_FIRST_TIME_TOGGLE
import com.elfeky.runningapp.other.Constants.KEY_NAME
import com.elfeky.runningapp.other.Constants.KEY_WEIGHT
import com.elfeky.runningapp.domain.repositories.MainRepository as MainRepositoryInterface
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import androidx.core.content.edit

class MainRepositoryImpl @Inject constructor(
    private val runDao: RunDAO,
    private val sharedPreferences: SharedPreferences
) : MainRepositoryInterface {

    override suspend fun insertRun(run: Run) = runDao.insertRun(run)

    override suspend fun deleteRun(run: Run) = runDao.deleteRun(run)

    override fun getAllRunsSortedByDate(): Flow<List<Run>> = runDao.getAllRunsSortedByDate()

    override fun getAllRunsSortedByDistance(): Flow<List<Run>> = runDao.getAllRunsSortedByDistance()

    override fun getAllRunsSortedByTimeInMillis(): Flow<List<Run>> = runDao.getAllRunsSortedByTimeInMillis()

    override fun getAllRunsSortedByAvgSpeed(): Flow<List<Run>> = runDao.getAllRunsSortedByAvgSpeed()

    override fun getAllRunsSortedByCaloriesBurned(): Flow<List<Run>> = runDao.getAllRunsSortedByCaloriesBurned()

    override fun getTotalAvgSpeed(): Flow<Float?> = runDao.getTotalAvgSpeed()

    override fun getTotalDistance(): Flow<Int?> = runDao.getTotalDistance()

    override fun getTotalCaloriesBurned(): Flow<Int?> = runDao.getTotalCaloriesBurned()

    override fun getTotalTimeInMillis(): Flow<Long?> = runDao.getTotalTimeInMillis()

    override suspend fun saveUserData(name: String, weight: Float) {
        sharedPreferences.edit {
            putString(KEY_NAME, name)
                .putFloat(KEY_WEIGHT, weight)
                .putBoolean(KEY_FIRST_TIME_TOGGLE, false)
        }
    }

    override fun getUserName(): String {
        return sharedPreferences.getString(KEY_NAME, "") ?: ""
    }

    override fun getUserWeight(): Float {
        return sharedPreferences.getFloat(KEY_WEIGHT, 80f)
    }

    override fun isFirstTimeToggle(): Boolean {
        return sharedPreferences.getBoolean(KEY_FIRST_TIME_TOGGLE, true)
    }
}
