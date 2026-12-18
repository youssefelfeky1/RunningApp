package com.elfeky.runningapp.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elfeky.runningapp.data.db.Run
import com.elfeky.runningapp.domain.usecases.DeleteRunUseCase
import com.elfeky.runningapp.domain.usecases.GetAllRunsSortedByAvgSpeedUseCase
import com.elfeky.runningapp.domain.usecases.GetAllRunsSortedByCaloriesBurnedUseCase
import com.elfeky.runningapp.domain.usecases.GetAllRunsSortedByDateUseCase
import com.elfeky.runningapp.domain.usecases.GetAllRunsSortedByDistanceUseCase
import com.elfeky.runningapp.domain.usecases.GetAllRunsSortedByTimeInMillisUseCase
import com.elfeky.runningapp.domain.usecases.GetUserDataUseCase
import com.elfeky.runningapp.other.Resource
import com.elfeky.runningapp.other.SortType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    getUserDataUseCase: GetUserDataUseCase,
    private val getAllRunsSortedByDateUseCase: GetAllRunsSortedByDateUseCase,
    private val getAllRunsSortedByDistanceUseCase: GetAllRunsSortedByDistanceUseCase,
    private val getAllRunsSortedByTimeInMillisUseCase: GetAllRunsSortedByTimeInMillisUseCase,
    private val getAllRunsSortedByAvgSpeedUseCase: GetAllRunsSortedByAvgSpeedUseCase,
    private val getAllRunsSortedByCaloriesBurnedUseCase: GetAllRunsSortedByCaloriesBurnedUseCase,
    private val deleteRunUseCase: DeleteRunUseCase,
) : ViewModel() {

    val isFirstTimeSetup = getUserDataUseCase().isFirstTime

    val sortType = MutableStateFlow(SortType.DATE)

    @OptIn(ExperimentalCoroutinesApi::class)
    val runsState: StateFlow<Resource<List<Run>>> = sortType.flatMapLatest { sort ->
        when (sort) {
            SortType.DATE -> getAllRunsSortedByDateUseCase()
            SortType.RUNNING_TIME -> getAllRunsSortedByTimeInMillisUseCase()
            SortType.AVG_SPEED -> getAllRunsSortedByAvgSpeedUseCase()
            SortType.DISTANCE -> getAllRunsSortedByDistanceUseCase()
            SortType.CALORIES_BURNED -> getAllRunsSortedByCaloriesBurnedUseCase()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Resource.Loading(),
    )

    fun sortRuns(sortType: SortType) {
        this.sortType.value = sortType
    }

    fun deleteRun(run: Run) {
        viewModelScope.launch {
            deleteRunUseCase(run).collect()
        }
    }
}
