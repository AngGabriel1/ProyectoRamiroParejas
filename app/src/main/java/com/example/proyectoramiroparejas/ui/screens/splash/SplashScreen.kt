package com.example.proyectoramiroparejas.ui.screens.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun SplashScreen(onResult: (Boolean) -> Unit) {
    LaunchedEffect(Unit) { onResult(false) }
}