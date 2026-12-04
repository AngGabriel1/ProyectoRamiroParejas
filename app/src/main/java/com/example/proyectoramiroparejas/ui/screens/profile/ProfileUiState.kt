package com.example.proyectoramiroparejas.ui.screens.profile

import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto

/** Estado de la pantalla Mi perfil. */
data class ProfileUiState(
    val trainer: TrainerDto? = null,
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val errorMessage: String? = null,
    val sessionClosed: Boolean = false,
) {
    val hasChanges: Boolean
        get() = trainer != null &&
                (name != trainer.name || email != trainer.email || region != trainer.region)
}
