package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto
import com.example.proyectoramiroparejas.data.repository.PokemonChange
import com.example.proyectoramiroparejas.data.repository.PokemonRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.di.PokeTrainerApp
import com.example.proyectoramiroparejas.ui.UiState
import kotlinx.coroutines.flow.update

class PokemonListViewModel  ( private val repository: PokemonRepository) : ViewModel()
{
    private val _uiState = MutableStateFlow<UiState<List<PokemonDto>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<PokemonDto>>> = _uiState.asStateFlow()
    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
        viewModelScope.launch {
            repository.changes.collect { change ->
                when (change){
                    PokemonChange.Saved -> load()
                    is PokemonChange.Released -> removeLocal(change.id)
                }
            }
        }
    }
    fun load(){
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            _uiState.value = when (val result = repository.getMyPokemon()) {
                is ApiResult.Success -> UiState.Success(result.data.data)
                is ApiResult.Error -> UiState.Error(result.message, result.code)
            }
        }
    }

    fun release(pokemon: `PokemonDto`) {
        viewModelScope.launch {
            when (val result = repository.delete(pokemon.id)) {
                is ApiResult.Success -> _messages.emit("${pokemon.nombre} fue liberado")
                is ApiResult.Error -> _messages.emit(result.message)
            }
        }
    }

    private fun removeLocal(id: Int) = _uiState.update { state ->
        if (state is UiState.Success) UiState.Success(state.data.filterNot { it.id == id }) else state
    }
    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonListViewModel(app.container.pokemonRepository)
            }
        }
    }
}