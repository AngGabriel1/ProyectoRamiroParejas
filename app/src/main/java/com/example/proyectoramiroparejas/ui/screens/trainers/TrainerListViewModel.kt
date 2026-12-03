package com.example.proyectoramiroparejas.ui.screens.trainers
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto
import com.example.proyectoramiroparejas.data.repository.TrainerRepository
import com.example.proyectoramiroparejas.di.PokeTrainerApp
import com.example.proyectoramiroparejas.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainerListViewModel(private val repository: TrainerRepository) : ViewModel() {

    private val _rawState = MutableStateFlow<UiState<List<TrainerDto>>>(UiState.Loading)
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val uiState: StateFlow<UiState<List<TrainerDto>>> = combine(_rawState, _query) { state, q ->
        if (state is UiState.Success && q.isNotBlank()) {
            val filtered = state.data.filter {
                it.name.contains(q, ignoreCase = true) || it.region.contains(q, ignoreCase = true)
            }
            UiState.Success(filtered)
        } else {
            state
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    init {
        load()
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun load() {
        viewModelScope.launch {
            _rawState.value = UiState.Loading
            _rawState.value = when (val result = repository.getTrainers()) {
                is ApiResult.Success -> UiState.Success(result.data.data)
                is ApiResult.Error -> UiState.Error(result.message, result.code)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerListViewModel(app.container.trainerRepository)
            }
        }
    }
}