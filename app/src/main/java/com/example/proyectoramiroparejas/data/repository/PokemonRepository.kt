package com.example.proyectoramiroparejas.data.repository

import com.example.proyectoramiroparejas.data.ApiResult
import com.example.proyectoramiroparejas.data.remote.dto.StorePokemonRequest
import com.example.proyectoramiroparejas.data.remote.dto.UpdatePokemonRequest
import com.example.proyectoramiroparejas.data.safeApiCall
import com.example.proyectoramiroparejas.data.remote.PokeApiService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface PokemonChange {
    data object Saved : PokemonChange
    data class Released(val id: Int) : PokemonChange
}

class PokemonRepository(private val api: PokeApiService) {
    private val _changes = MutableSharedFlow<PokemonChange>(extraBufferCapacity = 1)
    val changes: SharedFlow<PokemonChange> = _changes.asSharedFlow()

    suspend fun getMyPokemon(page: Int = 1) = safeApiCall { api.getMyPokemon(page) }
    suspend fun getPokemon(id: Int) = safeApiCall { api.getPokemon(id).data }

    suspend fun create(body: StorePokemonRequest) = safeApiCall { api.createPokemon(body).data }
        .also { if (it is ApiResult.Success) _changes.tryEmit(PokemonChange.Saved) }

    suspend fun update(id: Int, body: UpdatePokemonRequest) = safeApiCall { api.updatePokemon(id, body).data }
        .also { if (it is ApiResult.Success) _changes.tryEmit(PokemonChange.Saved) }

    suspend fun delete(id: Int) = safeApiCall { api.deletePokemon(id) }
        .also { if (it is ApiResult.Success) _changes.tryEmit(PokemonChange.Released(id)) }
}