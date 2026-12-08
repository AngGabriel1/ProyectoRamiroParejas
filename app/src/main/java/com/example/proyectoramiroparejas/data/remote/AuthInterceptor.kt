package com.example.proyectoramiroparejas.data.remote

import com.example.proyectoramiroparejas.data.local.TokenManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega a TODA petición:
 *  - Accept: application/json  (obligatorio para que Laravel responda JSON y no HTML)
 *  - Authorization: Bearer {token}  (solo si hay sesión guardada)
 */
class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        // OkHttp ejecuta el interceptor en un hilo de fondo, por eso runBlocking es aceptable aquí.
        val token = runBlocking { tokenManager.token.first() }
        val request = chain.request().newBuilder()
            .header("Accept", "application/json")
            .apply { if (!token.isNullOrBlank()) header("Authorization", "Bearer $token") }
            .build()
        val response = chain.proceed(request)
        if (response.code == 401 && !request.url.encodedPath.endsWith("login")) {
            runBlocking { tokenManager.clear() }
        }
        return response
    }

}

