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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Mi equipo (sección 7.2 del documento).
 * Incluye la liberación: release(pokemon) -> repository.delete(id) -> la tarjeta sale de la lista
 * sin recargar todo y se avisa con un Snackbar "X fue liberado".
 */
class PokemonListViewModel(
    private val repository: PokemonRepository,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<PokemonDto>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<PokemonDto>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Ids que se están liberando ahora mismo (evita doble toque y permite atenuar la tarjeta). */
    private val _releasingIds = MutableStateFlow<Set<Int>>(emptySet())
    val releasingIds: StateFlow<Set<Int>> = _releasingIds.asStateFlow()

    // Eventos de una sola vez (Snackbar): no viven en el estado.
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
        // Navigation 3 conserva este ViewModel mientras MyPokemon siga en el back stack:
        // en lugar de "devolver resultados" entre pantallas se escuchan los cambios del repositorio.
        viewModelScope.launch {
            repository.changes.collect { change ->
                when (change) {
                    is PokemonChange.Saved -> fetch(showLoading = false)
                    is PokemonChange.Released -> removeLocal(change.id)
                }
            }
        }
    }

    /** Carga inicial / Reintentar. */
    fun load() = fetch(showLoading = true)

    /** Pull to refresh: conserva la lista visible mientras recarga. */
    fun refresh() = fetch(showLoading = false)

    private fun fetch(showLoading: Boolean) {
        viewModelScope.launch {
            if (showLoading) _uiState.value = UiState.Loading else _isRefreshing.value = true
            when (val result = repository.getMyPokemon()) {
                is ApiResult.Success -> _uiState.value = UiState.Success(result.data.data)
                is ApiResult.Error -> {
                    if (result.code == 401) tokenManager.clear()   // la navegación regresa a Login
                    if (!showLoading && _uiState.value is UiState.Success) {
                        _messages.tryEmit(result.message)
                    } else {
                        _uiState.value = UiState.Error(result.message, result.code)
                    }
                }
            }
            _isRefreshing.value = false
        }
    }

    /**
     * Libera un Pokémon (DELETE pokemons/{id}). Lo llama la UI SOLO después de que el usuario
     * confirmó en ReleasePokemonDialog.
     */
    fun release(pokemon: PokemonDto) {
        if (pokemon.id in _releasingIds.value) return
        viewModelScope.launch {
            _releasingIds.update { it + pokemon.id }
            when (val result = repository.delete(pokemon.id)) {
                is ApiResult.Success -> {
                    removeLocal(pokemon.id)   // idempotente: el repositorio también publica Released
                    _messages.tryEmit(pokemon.nombre + " fue liberado")
                }
                is ApiResult.Error -> {
                    if (result.code == 401) tokenManager.clear()
                    if (result.code == 404) removeLocal(pokemon.id)   // ya no existía: salir de la lista
                    _messages.tryEmit(result.message)                 // 403 / 404 / sin conexión
                }
            }
            _releasingIds.update { it - pokemon.id }
        }
    }

    private fun removeLocal(id: Int) = _uiState.update { state ->
        if (state is UiState.Success) UiState.Success(state.data.filterNot { it.id == id }) else state
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonListViewModel(app.container.pokemonRepository, app.container.tokenManager)
            }
        }
    }
}
