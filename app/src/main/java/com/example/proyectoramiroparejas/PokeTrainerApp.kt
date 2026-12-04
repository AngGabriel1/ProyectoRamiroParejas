package com.example.proyectoramiroparejas.di

import android.app.Application
import com.example.proyectoramiroparejas.di.AppContainer
class PokeTrainerApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}