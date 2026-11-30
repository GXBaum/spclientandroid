package de.rafaelbeckmann.hvkclient.features.vp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rafaelbeckmann.hvkclient.core.domain.DataError
import de.rafaelbeckmann.hvkclient.core.domain.EmptyResult
import de.rafaelbeckmann.hvkclient.core.domain.Result
import de.rafaelbeckmann.hvkclient.core.presentation.toUiText
import de.rafaelbeckmann.hvkclient.features.vp.domain.SelectedCourse
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
class VpViewModel(
    private val vpRepository: VpRepository
) : ViewModel() {
    private val _vpScreenState = MutableStateFlow(VpScreenState())
    val vpScreenState: StateFlow<VpScreenState> = _vpScreenState.asStateFlow()

    init {
        _vpScreenState.update { it.copy(isLoading = true, error = null) }

        refreshAsync()

        vpRepository.observeSelectedCourses()
            .distinctUntilChanged()
            .onEach {
                viewModelScope.launch {
                    updateRefreshError(fetchSubstitutions(it))
                }
            }
            .flatMapLatest { courses ->
                vpRepository.observeSubstitutions(courses.map { it.name })
                    .onEach { days ->
                        _vpScreenState.update {
                            it.copy(
                                schedules = buildCourseSchedules(
                                    days = days,
                                    courses = courses
                                )
                            )
                        }
                    }
            }
            .launchIn(viewModelScope)
    }

    private suspend fun fetchSubstitutions(courseNames: List<SelectedCourse>): EmptyResult<DataError> {
        return vpRepository.refreshSubstitutions(courseNames.map { it.name })
    }

    private fun updateRefreshError(
        substitutionResult: EmptyResult<DataError>,
        enrollmentResult: EmptyResult<DataError>? = null
    ) {
        val enrollmentError = (enrollmentResult as? Result.Error)?.error
        val substitutionError = (substitutionResult as? Result.Error)?.error

        val error = enrollmentError ?: substitutionError
        _vpScreenState.update { it.copy(error = error?.toUiText()) }
    }

    suspend fun refresh() {
        _vpScreenState.update { it.copy(isLoading = true, error = null) }

        try {
            val enrollmentResult = vpRepository.refreshSelectedCourses()
            val courses = vpRepository.observeSelectedCourses().first()
            val substitutionResult = fetchSubstitutions(courses)
            updateRefreshError(substitutionResult, enrollmentResult)
        } finally {
            _vpScreenState.update { it.copy(isLoading = false) }
        }
    }

    fun refreshAsync() {
        viewModelScope.launch { refresh() }
    }
}
