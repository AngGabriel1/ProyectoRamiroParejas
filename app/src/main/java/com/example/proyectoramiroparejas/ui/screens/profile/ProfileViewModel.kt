package com.example.proyectoramiroparejas.ui.screens.profile

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.proyectoramiroparejas.di.PokeTrainerApp
import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.local.TokenManager
import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto
import com.example.proyectoramiroparejas.data.remote.dto.UpdateTrainerRequest
import com.example.proyectoramiroparejas.data.remote.AuthRepository
import com.example.proyectoramiroparejas.data.repository.TrainerRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val trainerRepository: TrainerRepository,
    private val authRepository: AuthRepository,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    // Mensajes de una sola vez (Snackbar): no se guardan en el estado.
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
    }

    /** GET trainers/{miId}: carga el perfil y precarga el formulario. */
    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val id = tokenManager.trainerId.first()
            if (id == null) {
                closeSession()
                return@launch
            }
            when (val result = trainerRepository.getTrainer(id)) {
                is ApiResult.Success -> showTrainer(result.data)
                is ApiResult.Error -> {
                    if (result.code == 401) {
                        closeSession()
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null, fieldErrors = it.fieldErrors - "name") }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null, fieldErrors = it.fieldErrors - "email") }
    }

    fun onRegionChange(value: String) {
        _uiState.update { it.copy(region = value, errorMessage = null, fieldErrors = it.fieldErrors - "region") }
    }

    /** PATCH trainers/{id}: envía solo los campos que cambiaron. */
    fun save() {
        val current = _uiState.value
        val trainer = current.trainer ?: return
        if (current.isSaving || !current.hasChanges) return

        val errors = mutableMapOf<String, String>()
        if (current.name.isBlank()) errors["name"] = "El nombre es obligatorio"
        if (current.email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(current.email.trim()).matches()) {
            errors["email"] = "Ingresa un email válido"
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        val body = UpdateTrainerRequest(
            name = current.name.trim().takeIf { it != trainer.name },
            email = current.email.trim().takeIf { it != trainer.email },
            region = current.region.takeIf { it != trainer.region },
        )
        if (body.name == null && body.email == null && body.region == null) {
            showTrainer(trainer)   // solo cambiaron espacios: nada que enviar
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            when (val result = trainerRepository.updateTrainer(trainer.id, body)) {
                is ApiResult.Success -> {
                    // El PATCH puede no traer el conteo de Pokémon: se conserva el anterior.
                    showTrainer(
                        result.data.copy(
                            pokemonCount = result.data.pokemonCount ?: trainer.pokemonCount,
                            pokemon = result.data.pokemon ?: trainer.pokemon,
                        ),
                    )
                    _messages.tryEmit("Cambios guardados")
                }
                is ApiResult.Error -> handleSaveError(result)
            }
        }
    }

    /** POST logout: aunque falle (sin red), AuthRepository borra el token local. */
    fun logout() {
        if (_uiState.value.sessionClosed) return
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { it.copy(sessionClosed = true) }
        }
    }

    /** DELETE trainers/{id}: tras 200 borra el token, avisa y vuelve a Login. */
    fun deleteAccount() {
        val trainer = _uiState.value.trainer ?: return
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            when (val result = trainerRepository.deleteTrainer(trainer.id)) {
                is ApiResult.Success -> {
                    _messages.tryEmit("Tu cuenta y tus Pokémon fueron eliminados")
                    // Se espera un momento para que el aviso se vea antes de salir:
                    // al borrar el token, la navegación global regresa a Login.
                    delay(1800)
                    tokenManager.clear()
                    _uiState.update { it.copy(sessionClosed = true) }
                }
                is ApiResult.Error -> {
                    if (result.code == 401) {
                        closeSession()
                    } else {
                        _uiState.update { it.copy(isSaving = false) }
                        _messages.tryEmit(result.message)
                    }
                }
            }
        }
    }

    private fun showTrainer(trainer: TrainerDto) {
        _uiState.update {
            it.copy(
                trainer = trainer,
                name = trainer.name,
                email = trainer.email,
                region = trainer.region,
                isLoading = false,
                isSaving = false,
                errorMessage = null,
                fieldErrors = emptyMap(),
            )
        }
    }

    private fun handleSaveError(error: ApiResult.Error) {
        if (error.code == 401) {
            viewModelScope.launch { closeSession() }
            return
        }
        // 422 (p. ej. email duplicado): el mensaje va debajo del campo.
        val mapped = error.fieldErrors.mapValues { (_, msgs) -> msgs.firstOrNull().orEmpty() }
        _uiState.update {
            it.copy(
                isSaving = false,
                fieldErrors = mapped,
                errorMessage = if (mapped.isEmpty()) error.message else null,
            )
        }
    }

    private suspend fun closeSession() {
        tokenManager.clear()
        _uiState.update { it.copy(isLoading = false, isSaving = false, sessionClosed = true) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                ProfileViewModel(
                    trainerRepository = app.container.trainerRepository,
                    authRepository = app.container.authRepository,
                    tokenManager = app.container.tokenManager,
                )
            }
        }
    }
}


