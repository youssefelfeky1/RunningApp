package com.elfeky.runningapp.domain.usecases

import com.elfeky.runningapp.domain.repositories.MainRepository
import com.elfeky.runningapp.other.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetTotalDistanceUseCase @Inject constructor(
    private val mainRepository: MainRepository
) {
    operator fun invoke(): Flow<Resource<Int?>> = flow {
        emit(Resource.Loading())
        try {
            mainRepository.getTotalDistance().collect { totalDistance ->
                emit(Resource.Success(totalDistance))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unexpected error occurred"))
        }
    }
}
