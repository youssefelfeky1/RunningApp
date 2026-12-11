package com.elfeky.runningapp.data.repositories

import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.data.db.RunDAO
import com.elfeky.runningapp.domain.repositories.MainRepository as MainRepositoryInterface
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MainRepositoryImpl @Inject constructor(
    private val runDao: RunDAO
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
}
