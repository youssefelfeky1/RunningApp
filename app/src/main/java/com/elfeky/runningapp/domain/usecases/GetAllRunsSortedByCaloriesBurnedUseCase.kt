package com.elfeky.runningapp.domain.usecases

import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.domain.repositories.MainRepository
import com.elfeky.runningapp.other.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetAllRunsSortedByCaloriesBurnedUseCase @Inject constructor(
    private val mainRepository: MainRepository
) {
    operator fun invoke(): Flow<Resource<List<Run>>> = flow {
        emit(Resource.Loading())
        try {
            mainRepository.getAllRunsSortedByCaloriesBurned().collect { runs ->
                emit(Resource.Success(runs))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unexpected error occurred"))
        }
    }
}
