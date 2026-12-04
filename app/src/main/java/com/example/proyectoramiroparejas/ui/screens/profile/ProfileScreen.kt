package com.example.proyectoramiroparejas.ui.screens.profile

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectoramiroparejas.R
import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme

private val ProfileRegions = listOf(
    "Kanto", "Johto", "Hoenn", "Sinnoh", "Unova", "Kalos", "Alola", "Galar", "Paldea",
)

/**
 * Pantalla raíz de Mi perfil (la única que conoce el ViewModel).
 * Navegación: sessionClosed -> onSessionClosed = navigator.replaceAll(Login).
 */
@Composable
fun ProfileScreen(
    onSessionClosed: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(state.sessionClosed) {
        if (state.sessionClosed) onSessionClosed()
    }

    ProfileContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onRegionChange = viewModel::onRegionChange,
        onSave = viewModel::save,
        onLogout = viewModel::logout,
        onDeleteAccount = viewModel::deleteAccount,
        onRetry = viewModel::load,
    )
}

/** Contenido sin ViewModel (state hoisting): datos + lambdas. Es lo que usan los @Preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileContent(
    state: ProfileUiState,
    snackbarHostState: SnackbarHostState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onSave: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onRetry: () -> Unit,
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var deleteText by rememberSaveable { mutableStateOf("") }
    val deleteWord = stringResource(R.string.profile_delete_word)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                actions = {
                    IconButton(onClick = { showLogoutDialog = true }, enabled = !state.isSaving) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.profile_logout),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // El Scaffold de la navegación ya reserva el espacio de la barra inferior.
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        val trainer = state.trainer
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when {
                trainer == null && state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                trainer == null -> {
                    ProfileError(
                        message = state.errorMessage ?: stringResource(R.string.profile_error_generic),
                        onRetry = onRetry,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ProfileHeader(trainer)

                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.profile_name)) },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            enabled = !state.isSaving,
                            isError = state.fieldErrors["name"] != null,
                            supportingText = state.fieldErrors["name"]?.let { msg -> { Text(msg) } },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )

                        OutlinedTextField(
                            value = state.email,
                            onValueChange = onEmailChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.profile_email)) },
                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            singleLine = true,
                            enabled = !state.isSaving,
                            isError = state.fieldErrors["email"] != null,
                            supportingText = state.fieldErrors["email"]?.let { msg -> { Text(msg) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done,
                            ),
                        )

                        ProfileRegionDropdown(
                            value = state.region,
                            onValueChange = onRegionChange,
                            enabled = !state.isSaving,
                            errorText = state.fieldErrors["region"],
                        )

                        state.errorMessage?.let { message ->
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }

                        Button(
                            onClick = onSave,
                            enabled = state.hasChanges && !state.isSaving,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = LocalContentColor.current,
                                )
                            } else {
                                Text(stringResource(R.string.profile_save))
                            }
                        }

                        OutlinedButton(
                            onClick = { showLogoutDialog = true },
                            enabled = !state.isSaving,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Text(stringResource(R.string.profile_logout))
                        }

                        ProfileDangerZone(
                            enabled = !state.isSaving,
                            onDeleteClick = { showDeleteDialog = true },
                        )
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        ProfileConfirmDialog(
            icon = Icons.AutoMirrored.Filled.Logout,
            title = stringResource(R.string.profile_logout_dialog_title),
            message = stringResource(R.string.profile_logout_dialog_text),
            confirmText = stringResource(R.string.profile_logout),
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false },
        )
    }

    if (showDeleteDialog) {
        ProfileConfirmDialog(
            icon = Icons.Filled.DeleteForever,
            title = stringResource(R.string.profile_delete_dialog_title),
            message = stringResource(R.string.profile_delete_dialog_text),
            confirmText = stringResource(R.string.profile_delete_confirm),
            confirmEnabled = deleteText == deleteWord,
            onConfirm = {
                showDeleteDialog = false
                deleteText = ""
                onDeleteAccount()
            },
            onDismiss = {
                showDeleteDialog = false
                deleteText = ""
            },
            extra = {
                OutlinedTextField(
                    value = deleteText,
                    onValueChange = { deleteText = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    label = { Text(stringResource(R.string.profile_delete_field)) },
                    singleLine = true,
                )
            },
        )
    }
}

@Composable
private fun ProfileHeader(trainer: TrainerDto) {
    val initial = trainer.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val subtitle = trainer.pokemonCount?.let {
        stringResource(R.string.profile_header_subtitle, trainer.email, it)
    } ?: trainer.email

    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = initial, style = MaterialTheme.typography.headlineSmall)
            }
        }
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(text = trainer.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Selector de región: campo de solo lectura + menú (9 regiones). */
@Composable
private fun ProfileRegionDropdown(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    errorText: String?,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.profile_region)) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            isError = errorText != null,
            supportingText = errorText?.let { msg -> { Text(msg) } },
        )
        // Capa transparente que abre el menú al tocar el campo.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(enabled = enabled) { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ProfileRegions.forEach { region ->
                DropdownMenuItem(
                    text = { Text(region) },
                    onClick = {
                        expanded = false
                        onValueChange(region)
                    },
                )
            }
        }
    }
}

@Composable
private fun ProfileDangerZone(enabled: Boolean, onDeleteClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.profile_danger_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Text(
                text = stringResource(R.string.profile_danger_text),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = onDeleteClick,
                enabled = enabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.profile_delete_account))
            }
        }
    }
}

@Composable
private fun ProfileConfirmDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    extra: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(icon, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column {
                Text(message)
                extra?.invoke()
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel)) }
        },
    )
}

@Composable
private fun ProfileError(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Text(text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        FilledTonalButton(onClick = onRetry) { Text(stringResource(R.string.profile_retry)) }
    }
}

// ---------------------------------------------------------------------------
// Previews con datos falsos
// ---------------------------------------------------------------------------

private val previewTrainer = TrainerDto(
    id = 1, name = "Ash Ketchum", email = "ash@example.com", region = "Kanto", pokemonCount = 6,
)

@Preview(showBackground = true, showSystemUi = true, name = "Perfil - con cambios y error")
@Composable
private fun ProfilePreview() {
    PokeTrainerTheme {
        ProfileContent(
            state = ProfileUiState(
                trainer = previewTrainer,
                name = "Ash Ketchum",
                email = "otro@example.com",
                region = "Johto",
                isLoading = false,
                fieldErrors = mapOf("email" to "El email ya está registrado."),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNameChange = {}, onEmailChange = {}, onRegionChange = {},
            onSave = {}, onLogout = {}, onDeleteAccount = {}, onRetry = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Perfil - oscuro",
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProfilePreviewDark() {
    PokeTrainerTheme {
        ProfileContent(
            state = ProfileUiState(
                trainer = previewTrainer,
                name = previewTrainer.name,
                email = previewTrainer.email,
                region = previewTrainer.region,
                isLoading = false,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNameChange = {}, onEmailChange = {}, onRegionChange = {},
            onSave = {}, onLogout = {}, onDeleteAccount = {}, onRetry = {},
        )
    }
}
