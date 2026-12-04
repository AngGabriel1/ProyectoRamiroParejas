package com.example.proyectoramiroparejas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TrainerDto(
    val id: Int,
    val name: String,
    val email: String,
    val region: String,
    @SerializedName("pokemon_count") val pokemonCount: Int? = null,
    val pokemon: List<PokemonDto>? = null,
    @SerializedName("created_at") val createdAt: String? = null,   // ISO-8601, p. ej. 2026-11-24T18:00:00+00:00
)

data class PokemonDto(
    val id: Int,
    @SerializedName("user_id") val userId: Int,
    val nombre: String,
    val tipo: String,                       // "grass,poison"
    val nivel: Int,
    @SerializedName("sprite_url") val spriteUrl: String?,
    val trainer: TrainerDto? = null,        // solo en GET pokemons/{id}
    @SerializedName("created_at") val createdAt: String? = null,   // fecha de captura (ISO-8601)
) {
    val tipos: List<String> get() = tipo.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

data class AuthResponse(
    val trainer: TrainerDto,
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
)

data class DataResponse<T>(val data: T)

data class PageResponse<T>(val data: List<T>, val meta: PageMeta)

data class PageMeta(
    @SerializedName("current_page") val currentPage: Int,
    @SerializedName("last_page") val lastPage: Int,
    val total: Int,
)

data class MessageResponse(val message: String)

data class ApiErrorResponse(val message: String, val errors: Map<String, List<String>>? = null)
