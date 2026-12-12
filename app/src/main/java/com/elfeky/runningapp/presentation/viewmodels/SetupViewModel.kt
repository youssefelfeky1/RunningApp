package com.elfeky.runningapp.presentation.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elfeky.runningapp.domain.usecases.SaveUserDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val saveUserDataUseCase: SaveUserDataUseCase
) : ViewModel() {

    var name by mutableStateOf("")
        private set

    var weight by mutableStateOf("")
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun onNameChange(newName: String) {
        name = newName
        errorMessage = null
    }

    fun onWeightChange(newWeight: String) {
        weight = newWeight
        errorMessage = null
    }

    fun saveUserData(onSuccess: () -> Unit) {
        val weightFloat = weight.toFloatOrNull()
        if (name.isBlank()) {
            errorMessage = "Please enter your name"
            return
        }
        if (weightFloat == null || weightFloat <= 0f) {
            errorMessage = "Please enter a valid weight"
            return
        }

        viewModelScope.launch {
            saveUserDataUseCase(name.trim(), weightFloat)
            onSuccess()
        }
    }
}
