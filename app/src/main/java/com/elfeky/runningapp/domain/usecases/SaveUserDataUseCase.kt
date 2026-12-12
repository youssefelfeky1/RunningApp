package com.elfeky.runningapp.domain.usecases

import com.elfeky.runningapp.domain.repositories.MainRepository
import javax.inject.Inject

class SaveUserDataUseCase @Inject constructor(
    private val mainRepository: MainRepository
) {
    suspend operator fun invoke(name: String, weight: Float) {
        mainRepository.saveUserData(name, weight)
    }
}
