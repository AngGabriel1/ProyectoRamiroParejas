package com.example.proyectoramiroparejas.ui.screens.auth

/** Estado de la pantalla Registro (formulario). */
data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val password: String = "",
    val passwordConfirmation: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,                       // mensaje general: 429 / sin red
    val fieldErrors: Map<String, String> = emptyMap(),      // "name", "email", "password"...
    val isRegistered: Boolean = false,                      // true => navegar a MyPokemon
) {
    /** Para mostrar el check verde de la confirmación. */
    val passwordsMatch: Boolean
        get() = passwordConfirmation.isNotEmpty() && password == passwordConfirmation
}
