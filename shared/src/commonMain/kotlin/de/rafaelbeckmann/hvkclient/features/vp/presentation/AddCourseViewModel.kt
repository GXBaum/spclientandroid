package de.rafaelbeckmann.hvkclient.features.vp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.rafaelbeckmann.hvkclient.core.domain.onError
import de.rafaelbeckmann.hvkclient.core.domain.onSuccess
import de.rafaelbeckmann.hvkclient.core.presentation.toUiText
import de.rafaelbeckmann.hvkclient.features.vp.domain.VpRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

data class AddCourseUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val suggestions: List<String> = emptyList(),
    val saveState: CourseSaveState = CourseSaveState.Idle
)

sealed class CourseSaveState {
    object Idle : CourseSaveState()
    object Loading : CourseSaveState()
    object Success : CourseSaveState()
    data class Error(val message: String) : CourseSaveState()
}

@KoinViewModel
class AddCourseViewModel(
    private val vpRepository: VpRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddCourseUiState())
    val uiState: StateFlow<AddCourseUiState> = _uiState.asStateFlow()

    // TODO: maybe don't search for every letter and cache?
    fun searchCourses(query: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            vpRepository.searchCourses(query)
                .onError { error ->
                    _uiState.update {
                        it.copy(error = error.toUiText())
                    }
                }
                .onSuccess { courses ->
                    _uiState.update {
                        it.copy(
                            error = null,
                            suggestions = courses
                        )
                    }
                }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun addCourse(courseName: String) {
        if (courseName.isBlank()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    saveState = CourseSaveState.Loading
                )
            }

            vpRepository.addSelectedCourse(courseName)
                .onError { error ->
                    _uiState.update {
                        it.copy(
                            error = error.toUiText(),
                            saveState = CourseSaveState.Error(error.toUiText())
                        )
                    }
                }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            error = null,
                            saveState = CourseSaveState.Success
                        )
                    }
                }

            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
