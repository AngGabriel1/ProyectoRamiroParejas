package com.example.proyectoramiroparejas.data.remote

import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.local.TokenManager
import com.example.proyectoramiroparejas.data.remote.dto.LoginRequest
import com.example.proyectoramiroparejas.data.remote.dto.RegisterRequest
import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto
import com.example.proyectoramiroparejas.data.safeApiCall
import com.example.proyectoramiroparejas.data.remote.PokeApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepository (
    private val api: PokeApiService,
    private val tokenManager: TokenManager
){
    val isLoggedIn: Flow<Boolean> = tokenManager.token.map { !it.isNullOrBlank()}
    suspend fun login(email: String, password: String): ApiResult<TrainerDto> {
        val result = safeApiCall { api.login(LoginRequest(email, password)) }
        if (result is ApiResult.Success) {
            tokenManager.save(result.data.accessToken, result.data.trainer.id)
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.trainer)
            is ApiResult.Error -> result
        }
    }
    suspend fun register(request: RegisterRequest): ApiResult<TrainerDto> {
        val result = safeApiCall { api.register(request) }
        if (result is ApiResult.Success) {
            tokenManager.save(result.data.accessToken, result.data.trainer.id)
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.trainer)
            is ApiResult.Error -> result
        }
    }
    suspend fun logout() {
        safeApiCall { api.logout() }
        tokenManager.clear()
    }

}