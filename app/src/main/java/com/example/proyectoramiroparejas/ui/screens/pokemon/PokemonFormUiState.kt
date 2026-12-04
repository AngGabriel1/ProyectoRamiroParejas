package com.example.proyectoramiroparejas.ui.screens.pokemon

import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto

/**
 * Estado del formulario de Pokémon. Se reutiliza para Capturar (crear) y Editar.
 * En modo edición, [original] guarda el Pokémon cargado para detectar cambios.
 */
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

