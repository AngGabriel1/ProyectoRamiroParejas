package com.example.proyectoramiroparejas.ui.screens.auth

/** Estado de la pantalla Iniciar sesión (formulario). */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,                       // mensaje general: 401 / 429 / sin red
    val fieldErrors: Map<String, String> = emptyMap(),      // "email", "password"
    val isLoggedIn: Boolean = false,                        // true => navegar a MyPokemon
)
