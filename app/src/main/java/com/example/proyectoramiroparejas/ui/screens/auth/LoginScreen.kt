package com.example.proyectoramiroparejas.ui.screens.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegisterClick: () -> Unit,
) {
    LaunchedEffect(Unit) { onRegisterClick() }
}