package com.elfeky.runningapp.presentation.viewmodels

import androidx.lifecycle.ViewModel
import com.elfeky.runningapp.domain.usecases.GetUserDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    getUserDataUseCase: GetUserDataUseCase
) : ViewModel() {
    val isFirstTimeSetup = getUserDataUseCase().isFirstTime
}
