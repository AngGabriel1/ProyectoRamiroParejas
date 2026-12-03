package com.example.proyectoramiroparejas.ui.screens.profile

import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto

/** Estado de la pantalla Mi perfil. */
data class ProfileUiState(
    val trainer: TrainerDto? = null,                        // datos cargados con GET trainers/{id}
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val isLoading: Boolean = true,                          // carga inicial del perfil
    val isSaving: Boolean = false,                          // PATCH en curso
    val fieldErrors: Map<String, String> = emptyMap(),      // "name", "email", "region"
    val errorMessage: String? = null,
    val sessionClosed: Boolean = false,                     // true => navegar a Login
) {
    /** Habilita "Guardar cambios" solo si algo cambió respecto al perfil cargado. */
    val hasChanges: Boolean
        get() = trainer != null &&
            (name != trainer.name || email != trainer.email || region != trainer.region)
}
