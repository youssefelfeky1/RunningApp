package com.elfeky.runningapp.domain.usecases

import com.elfeky.runningapp.domain.model.UserData
import com.elfeky.runningapp.domain.repositories.MainRepository
import javax.inject.Inject



class GetUserDataUseCase @Inject constructor(
    private val mainRepository: MainRepository
) {
    operator fun invoke(): UserData {
        return UserData(
            name = mainRepository.getUserName(),
            weight = mainRepository.getUserWeight(),
            isFirstTime = mainRepository.isFirstTimeToggle()
        )
    }
}
