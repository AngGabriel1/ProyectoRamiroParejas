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
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),      // "nombre", "tipo", "nivel"
    val savedPokemonId: Int? = null,                        // != null => guardado, navegar
    val original: PokemonDto? = null,                       // solo en edición
) {
    val isEditing: Boolean get() = original != null

    /** Cantidad de campos distintos al original (0 si es modo crear). */
    val changesCount: Int
        get() = original?.let {
            listOf(nombre != it.nombre, tipo != it.tipo, nivel != it.nivel).count { changed -> changed }
        } ?: 0

    val hasChanges: Boolean get() = changesCount > 0
}
