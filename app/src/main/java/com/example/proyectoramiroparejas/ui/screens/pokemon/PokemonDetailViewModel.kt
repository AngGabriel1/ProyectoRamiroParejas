package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.local.TokenManager
import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto
import com.example.proyectoramiroparejas.data.repository.PokemonChange
import com.example.proyectoramiroparejas.data.repository.PokemonRepository
import com.example.proyectoramiroparejas.di.PokeTrainerApp
import com.example.proyectoramiroparejas.ui.UiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PokemonDetailViewModel(
    private val id: Int,
    private val repository: PokemonRepository,
    tokenManager: TokenManager,
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState<PokemonDto>>(UiState.Loading)
    val uiState: StateFlow<UiState<PokemonDto>> = _uiState.asStateFlow()
    val isOwner: StateFlow<Boolean> = combine(_uiState, tokenManager.trainerId) { state, myId ->
        state is UiState.Success && myId != null && state.data.userId == myId
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            repository.changes.collect { change ->
                if (change is PokemonChange.Saved) {
                    load()
                    _messages.emit("Cambios guardados")
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            _uiState.value = when (val result = repository.getPokemon(id)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Error -> UiState.Error(result.message, result.code)
            }
        }
    }
    fun release() {
        viewModelScope.launch {
            when (val result = repository.delete(id)) {
                is ApiResult.Success -> _deleted.value = true
                is ApiResult.Error -> _messages.emit(result.message)
            }
        }
    }
    companion object {
        fun factory(id: Int) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonDetailViewModel(id, app.container.pokemonRepository, app.container.tokenManager)
            }
        }
    }
}