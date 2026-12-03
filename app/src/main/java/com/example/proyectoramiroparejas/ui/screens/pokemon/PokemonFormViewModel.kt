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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PokemonFormUiState(
    val nombre: String = "",
    val tipo: String = "",
    val nivel: Int = 1,
    val original: PokemonDto? = null,
    val isLoadingInitial: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val savedPokemonId: Int? = null,
    val infoMessage: String? = null,
) {
    val isEditMode: Boolean get() = original != null
    val changesCount: Int
        get() {
            val orig = original ?: return 0
            var count = 0
            if (nombre.trim() != orig.nombre) count++
            if (tipo.trim() != orig.tipo) count++
            if (nivel != orig.nivel) count++
            return count
        }
    val hasChanges: Boolean get() = !isEditMode || changesCount > 0
}

class PokemonFormViewModel(
    private val pokemonId: Int?,
    private val repository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PokemonFormUiState(isLoadingInitial = pokemonId != null))
    val uiState: StateFlow<PokemonFormUiState> = _uiState.asStateFlow()

    init {
        if (pokemonId != null) loadPokemon(pokemonId)
    }

    private fun loadPokemon(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInitial = true, errorMessage = null) }
            when (val result = repository.getPokemon(id)) {
                is ApiResult.Success -> {
                    val p = result.data
                    _uiState.update {
                        it.copy(
                            nombre = p.nombre,
                            tipo = p.tipo,
                            nivel = p.nivel,
                            original = p,
                            isLoadingInitial = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoadingInitial = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun onNombreChange(value: String) {
        _uiState.update { it.copy(nombre = value, errorMessage = null, fieldErrors = it.fieldErrors - "nombre") }
    }

    fun onTipoChange(value: String) {
        _uiState.update { it.copy(tipo = value, errorMessage = null, fieldErrors = it.fieldErrors - "tipo") }
    }

    fun onNivelChange(value: Int) {
        val clamped = value.coerceIn(1, 100)
        _uiState.update { it.copy(nivel = clamped, errorMessage = null, fieldErrors = it.fieldErrors - "nivel") }
    }

    fun save() {
        val current = _uiState.value
        if (current.isLoading) return

        val errors = mutableMapOf<String, String>()
        if (current.nombre.isBlank()) errors["nombre"] = "El nombre es obligatorio"
        if (current.tipo.isBlank()) errors["tipo"] = "El tipo es obligatorio"
        if (current.nivel !in 1..100) errors["nivel"] = "El nivel debe estar entre 1 y 100"
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            val result = if (pokemonId == null) {
                repository.create(StorePokemonRequest(current.nombre.trim(), current.tipo.trim(), current.nivel))
            } else {
                val orig = current.original
                repository.update(
                    pokemonId,
                    UpdatePokemonRequest(
                        nombre = current.nombre.trim().takeIf { it != orig?.nombre },
                        tipo = current.tipo.trim().takeIf { it != orig?.tipo },
                        nivel = current.nivel.takeIf { it != orig?.nivel },
                    )
                )
            }

            when (result) {
                is ApiResult.Success -> {
                    val saved = result.data
                    val msg = if (pokemonId == null && saved.tipo != current.tipo.trim()) {
                        "¡Capturaste a ${saved.nombre}! Tipo actualizado desde PokéAPI"
                    } else if (pokemonId == null) {
                        "¡Capturaste a ${saved.nombre}!"
                    } else null

                    _uiState.update {
                        it.copy(isLoading = false, savedPokemonId = saved.id, infoMessage = msg)
                    }
                }
                is ApiResult.Error -> {
                    val mappedFields = result.fieldErrors.mapValues { (_, msgs) -> msgs.firstOrNull().orEmpty() }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = if (mappedFields.isEmpty()) result.message else null,
                            fieldErrors = mappedFields
                        )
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