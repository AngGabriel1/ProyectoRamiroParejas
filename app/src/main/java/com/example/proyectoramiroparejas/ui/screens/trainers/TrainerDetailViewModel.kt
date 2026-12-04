package com.example.proyectoramiroparejas.ui.screens.trainers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.local.TokenManager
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

class TrainerDetailViewModel(
    private val id: Int,
    private val repository: TrainerRepository,
    tokenManager: TokenManager,
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<TrainerDto>>(UiState.Loading)
    val uiState: StateFlow<UiState<TrainerDto>> = _uiState.asStateFlow()

    val isCurrentUser: StateFlow<Boolean> = combine(_uiState, tokenManager.trainerId) { state, myId ->
        state is UiState.Success && myId != null && state.data.id == myId
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            _uiState.value = when (val result = repository.getTrainer(id)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Error -> UiState.Error(result.message, result.code)
            }
        }
    }

    companion object {
        fun factory(id: Int) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerDetailViewModel(id, app.container.trainerRepository, app.container.tokenManager)
            }
        }
    }
}