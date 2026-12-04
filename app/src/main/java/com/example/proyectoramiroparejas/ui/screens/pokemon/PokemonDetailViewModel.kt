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

/**
 * Detalle de Pokémon: GET pokemons/{id} y DELETE pokemons/{id}.
 * El id llega por la clave de navegación (PokemonDetail(id)) a través del factory.
 */
class PokemonDetailViewModel(
    private val id: Int,
    private val repository: PokemonRepository,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<PokemonDto>>(UiState.Loading)
    val uiState: StateFlow<UiState<PokemonDto>> = _uiState.asStateFlow()

    /** true si el Pokémon es del entrenador con sesión (muestra Editar y Liberar). */
    val isOwner: StateFlow<Boolean> =
        combine(_uiState, tokenManager.trainerId) { state, trainerId ->
            state is UiState.Success && trainerId != null && state.data.userId == trainerId
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _isReleasing = MutableStateFlow(false)
    val isReleasing: StateFlow<Boolean> = _isReleasing.asStateFlow()

    // Eventos de una sola vez (no viven en el estado).
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _released = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val released: SharedFlow<Unit> = _released.asSharedFlow()

    init {
        fetch(showLoading = true)
        // Este ViewModel sigue vivo mientras el detalle esté en el back stack:
        // si se edita el Pokémon, el repositorio avisa y aquí se recarga.
        viewModelScope.launch {
            repository.changes.collect { change ->
                if (change is PokemonChange.Saved) {
                    fetch(showLoading = false)
                    _messages.tryEmit("Cambios guardados")
                }
            }
        }
    }

    /** Carga inicial / Reintentar. */
    fun load() = fetch(showLoading = true)

    private fun fetch(showLoading: Boolean) {
        viewModelScope.launch {
            if (showLoading) _uiState.value = UiState.Loading
            when (val result = repository.getPokemon(id)) {
                is ApiResult.Success -> _uiState.value = UiState.Success(result.data)
                is ApiResult.Error -> {
                    if (result.code == 401) tokenManager.clear()   // la navegación regresa a Login
                    if (!showLoading && _uiState.value is UiState.Success) {
                        _messages.tryEmit(result.message)          // recarga silenciosa fallida
                    } else {
                        _uiState.value = UiState.Error(result.message, result.code)
                    }
                }
            }
        }
    }

    /** Libera al Pokémon. Tras el 200, la pantalla regresa y la lista se actualiza sola (Released). */
    fun release() {
        if (_isReleasing.value || _uiState.value !is UiState.Success) return
        viewModelScope.launch {
            _isReleasing.value = true
            when (val result = repository.delete(id)) {
                is ApiResult.Success -> _released.tryEmit(Unit)
                is ApiResult.Error -> {
                    if (result.code == 401) tokenManager.clear()
                    _isReleasing.value = false
                    _messages.tryEmit(result.message)   // 403: "No tienes permiso para esta acción"
                }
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
