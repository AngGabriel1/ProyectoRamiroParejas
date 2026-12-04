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
import kotlinx.coroutines.Job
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
 * Pantalla Entrenadores: GET trainers?page=N (15 por página).
 * - Lista filtrable localmente por nombre o región (combine de lista + búsqueda).
 * - Pull to refresh y paginación al llegar al final.
 */
class TrainerListViewModel(
    private val trainerRepository: TrainerRepository,
    private val tokenManager: TokenManager,
) : ViewModel() {

    // Lista completa cargada (sin filtrar).
    private val _state = MutableStateFlow<UiState<List<TrainerDto>>>(UiState.Loading)
    private val _query = MutableStateFlow("")
    private val _isRefreshing = MutableStateFlow(false)
    private val _isLoadingMore = MutableStateFlow(false)

    /** Lo que ve la UI: la lista ya filtrada por la búsqueda. */
    val uiState: StateFlow<UiState<List<TrainerDto>>> =
        combine(_state, _query) { state, query ->
            val result: UiState<List<TrainerDto>> =
                if (state is UiState.Success && query.isNotBlank()) {
                    val q = query.trim()
                    UiState.Success(
                        state.data.filter {
                            it.name.contains(q, ignoreCase = true) ||
                                    it.region.contains(q, ignoreCase = true)
                        },
                    )
                } else {
                    state
                }
            result
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    val query: StateFlow<String> = _query.asStateFlow()
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    /** Id del entrenador con sesión, para la etiqueta "Tú". */
    val myId: StateFlow<Int?> =
        tokenManager.trainerId.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Mensajes de una sola vez (Snackbar).
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var currentPage = 1
    private var lastPage = 1
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /** Carga inicial / Reintentar: muestra la pantalla de carga. */
    fun load() = fetchFirstPage(showLoading = true)

    /** Pull to refresh: conserva la lista visible mientras recarga. */
    fun refresh() = fetchFirstPage(showLoading = false)

    private fun fetchFirstPage(showLoading: Boolean) {
        if (loadJob?.isActive == true || _isLoadingMore.value) return
        loadJob = viewModelScope.launch {
            if (showLoading) _state.value = UiState.Loading else _isRefreshing.value = true
            when (val result = trainerRepository.getTrainers(1)) {
                is ApiResult.Success -> {
                    currentPage = result.data.meta.currentPage
                    lastPage = result.data.meta.lastPage
                    _state.value = UiState.Success(result.data.data)
                }
                is ApiResult.Error -> {
                    if (result.code == 401) tokenManager.clear()   // la navegación regresa a Login
                    if (!showLoading && _state.value is UiState.Success) {
                        _messages.tryEmit(result.message)
                    } else {
                        _state.value = UiState.Error(result.message, result.code)
                    }
                }
            }
            _isRefreshing.value = false
        }
    }

    /** Paginación: al llegar al final de la lista, agrega la siguiente página. */
    fun loadNextPage() {
        if (_state.value !is UiState.Success) return
        if (_isLoadingMore.value || _isRefreshing.value || loadJob?.isActive == true) return
        if (currentPage >= lastPage) return
        viewModelScope.launch {
            _isLoadingMore.value = true
            when (val result = trainerRepository.getTrainers(currentPage + 1)) {
                is ApiResult.Success -> {
                    val latest = _state.value
                    val current = if (latest is UiState.Success) latest.data else emptyList()
                    currentPage = result.data.meta.currentPage
                    lastPage = result.data.meta.lastPage
                    _state.value = UiState.Success((current + result.data.data).distinctBy { it.id })
                }
                is ApiResult.Error -> {
                    if (result.code == 401) tokenManager.clear()
                    _messages.tryEmit(result.message)
                }
            }
            _isLoadingMore.value = false
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerListViewModel(
                    trainerRepository = app.container.trainerRepository,
                    tokenManager = app.container.tokenManager,
                )
            }
        }
    }
}
