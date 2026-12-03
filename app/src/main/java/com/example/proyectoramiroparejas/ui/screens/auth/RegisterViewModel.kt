package com.example.proyectoramiroparejas.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.PokeTrainerApp
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.remote.dto.RegisterRequest
import com.example.proyectoramiroparejas.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val password: String = "",
    val passwordConfirmation: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val isRegistered: Boolean = false,
)

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null, fieldErrors = it.fieldErrors - "name") }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null, fieldErrors = it.fieldErrors - "email") }
    }

    fun onRegionChange(value: String) {
        _uiState.update { it.copy(region = value, errorMessage = null, fieldErrors = it.fieldErrors - "region") }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null, fieldErrors = it.fieldErrors - "password") }
    }

    fun onPasswordConfirmationChange(value: String) {
        _uiState.update {
            it.copy(
                passwordConfirmation = value,
                errorMessage = null,
                fieldErrors = it.fieldErrors - "password_confirmation"
            )
        }
    }

    fun register() {
        val current = _uiState.value
        if (current.isLoading) return

        val errors = mutableMapOf<String, String>()
        if (current.name.isBlank()) errors["name"] = "El nombre es obligatorio"
        if (current.email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(current.email).matches()) {
            errors["email"] = "Ingresa un email válido"
        }
        if (current.password.length < 8) {
            errors["password"] = "Mínimo 8 caracteres"
        }
        if (current.password != current.passwordConfirmation) {
            errors["password_confirmation"] = "Las contraseñas no coinciden"
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            val request = RegisterRequest(
                name = current.name.trim(),
                email = current.email.trim(),
                password = current.password,
                passwordConfirmation = current.passwordConfirmation,
                region = current.region
            )
            when (val result = authRepository.register(request)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, isRegistered = true) }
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
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                RegisterViewModel(app.container.authRepository)
            }
        }
    }
}