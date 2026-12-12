package com.elfeky.runningapp.presentation.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elfeky.runningapp.domain.usecases.GetUserDataUseCase
import com.elfeky.runningapp.domain.usecases.SaveUserDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    getUserDataUseCase: GetUserDataUseCase,
    private val saveUserDataUseCase: SaveUserDataUseCase
) : ViewModel() {

    private val userData = getUserDataUseCase()

    var name by mutableStateOf(userData.name)
        private set

    var weight by mutableStateOf(if (userData.weight > 0f) userData.weight.toString() else "")
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var successMessage by mutableStateOf<String?>(null)
        private set

    fun onNameChange(newName: String) {
        name = newName
        errorMessage = null
        successMessage = null
    }

    fun onWeightChange(newWeight: String) {
        weight = newWeight
        errorMessage = null
        successMessage = null
    }

    fun saveChanges() {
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
            successMessage = "Settings saved successfully"
        }
    }
}
