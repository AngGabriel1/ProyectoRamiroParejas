package com.example.proyectoramiroparejas.di

import android.content.Context
import com.example.proyectoramiroparejas.data.local.TokenManager
import com.example.proyectoramiroparejas.data.remote.AuthRepository
import com.example.proyectoramiroparejas.data.remote.NetworkModule
import com.example.proyectoramiroparejas.data.remote.PokeApiService
import com.example.proyectoramiroparejas.data.repository.PokemonRepository
import com.example.proyectoramiroparejas.data.repository.TrainerRepository
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AppContainer(context: Context) {
    val tokenManager = TokenManager(context)

    private val api: PokeApiService = NetworkModule.createApi(tokenManager)

    val authRepository = AuthRepository(api, tokenManager)
    val trainerRepository = TrainerRepository(api)
    val pokemonRepository = PokemonRepository(api)
}