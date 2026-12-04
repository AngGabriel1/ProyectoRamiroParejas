package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto
import com.example.proyectoramiroparejas.data.remote.dto.StorePokemonRequest
import com.example.proyectoramiroparejas.data.remote.dto.UpdatePokemonRequest
import com.example.proyectoramiroparejas.data.repository.PokemonRepository
import com.example.proyectoramiroparejas.di.PokeTrainerApp
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PokemonFormUiState(
    val nombre: String = "",
    val tipo: String = "",
    val nivel: Int = 1,
    val original: PokemonDto? = null,
    val isInitialLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val savedPokemonId: Int? = null,
) {
    val isEditMode: Boolean get() = original != null

    val nombreModified: Boolean
        get() = original != null && nombre.trim() != original.nombre

    val tipoModified: Boolean
        get() = original != null && tipo.trim() != original.tipo

    val nivelModified: Boolean
        get() = original != null && nivel != original.nivel

    val changesCount: Int
        get() = listOf(nombreModified, tipoModified, nivelModified).count { it }

    val hasChanges: Boolean
        get() = if (isEditMode) changesCount > 0 else (nombre.isNotBlank() || tipo.isNotBlank() || nivel != 1)
}

class PokemonFormViewModel(
    private val pokemonId: Int?,
    private val repository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PokemonFormUiState(isInitialLoading = pokemonId != null)
    )
    val uiState: StateFlow<PokemonFormUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _shouldGoBack = MutableSharedFlow<Unit>()
    val shouldGoBack: SharedFlow<Unit> = _shouldGoBack.asSharedFlow()

    init {
        if (pokemonId != null) {
            loadPokemon(pokemonId)
        }
    }

    private fun loadPokemon(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
            when (val result = repository.getPokemon(id)) {
                is ApiResult.Success -> {
                    val p = result.data
                    _uiState.update {
                        it.copy(
                            nombre = p.nombre,
                            tipo = p.tipo,
                            nivel = p.nivel,
                            original = p,
                            isInitialLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isInitialLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun onNombreChange(value: String) {
        if (value.length <= 255) {
            _uiState.update {
                it.copy(
                    nombre = value,
                    errorMessage = null,
                    fieldErrors = it.fieldErrors - "nombre"
                )
            }
        }
    }

    fun onTipoChange(value: String) {
        _uiState.update {
            it.copy(
                tipo = value,
                errorMessage = null,
                fieldErrors = it.fieldErrors - "tipo"
            )
        }
    }

    fun onNivelChange(value: Int) {
        val clamped = value.coerceIn(1, 100)
        _uiState.update {
            it.copy(
                nivel = clamped,
                errorMessage = null,
                fieldErrors = it.fieldErrors - "nivel"
            )
        }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSaving) return

        val errors = mutableMapOf<String, String>()
        if (current.nombre.isBlank()) {
            errors["nombre"] = "El nombre es obligatorio"
        }
        if (current.tipo.isBlank()) {
            errors["tipo"] = "El tipo es obligatorio"
        }
        if (current.nivel !in 1..100) {
            errors["nivel"] = "El nivel debe estar entre 1 y 100"
        }

        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        if (pokemonId == null) {
            createPokemon(current)
        } else {
            updatePokemon(pokemonId, current)
        }
    }

    private fun createPokemon(current: PokemonFormUiState) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            val sentType = current.tipo.trim()
            val request = StorePokemonRequest(
                nombre = current.nombre.trim(),
                tipo = sentType,
                nivel = current.nivel
            )
            when (val result = repository.create(request)) {
                is ApiResult.Success -> {
                    val created = result.data
                    val extra = if (!created.tipo.equals(sentType, ignoreCase = true)) {
                        " · Tipo actualizado desde PokeAPI"
                    } else ""
                    _messages.emit("Capturaste a ${created.nombre}!$extra")
                    _uiState.update { it.copy(isSaving = false, savedPokemonId = created.id) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = if (result.fieldErrors.isEmpty()) result.message else null,
                            fieldErrors = result.fieldErrors.mapValues { entry -> entry.value.firstOrNull().orEmpty() }
                        )
                    }
                }
            }
        }
    }

    private fun updatePokemon(id: Int, current: PokemonFormUiState) {
        if (current.changesCount == 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            val request = UpdatePokemonRequest(
                nombre = if (current.nombreModified) current.nombre.trim() else null,
                tipo = if (current.tipoModified) current.tipo.trim() else null,
                nivel = if (current.nivelModified) current.nivel else null
            )
            when (val result = repository.update(id, request)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, savedPokemonId = result.data.id) }
                }
                is ApiResult.Error -> {
                    if (result.code == 403) {
                        _messages.emit("No puedes editar un Pokemon de otro entrenador")
                        _shouldGoBack.emit(Unit)
                    } else {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = if (result.fieldErrors.isEmpty()) result.message else null,
                                fieldErrors = result.fieldErrors.mapValues { entry -> entry.value.firstOrNull().orEmpty() }
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        fun factory(pokemonId: Int?) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonFormViewModel(pokemonId, app.container.pokemonRepository)
            }
        }
    }
}