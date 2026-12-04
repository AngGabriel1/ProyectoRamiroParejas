package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectoramiroparejas.ui.components.CapturePreviewCard
import com.example.proyectoramiroparejas.ui.components.ConfirmDialog
import com.example.proyectoramiroparejas.ui.components.EditSpriteHeader
import com.example.proyectoramiroparejas.ui.components.ErrorView
import com.example.proyectoramiroparejas.ui.components.LevelSelectorCard
import com.example.proyectoramiroparejas.ui.components.LoadingView
import com.example.proyectoramiroparejas.ui.components.PokeApiInfoBanner
import com.example.proyectoramiroparejas.ui.components.pokemonTypeColor
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme

private val QUICK_TYPES = listOf(
    "fire", "water", "grass", "electric", "dragon", "psychic", "ghost", "normal"
)

@Composable
fun PokemonFormScreen(
    pokemonId: Int?,
    onBack: () -> Unit,
    onSaved: (Int) -> Unit,
    viewModel: PokemonFormViewModel = viewModel(
        key = "pokemon_form_${pokemonId ?: "create"}",
        factory = PokemonFormViewModel.factory(pokemonId)
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.savedPokemonId) {
        state.savedPokemonId?.let { onSaved(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.shouldGoBack.collect { onBack() }
    }

    PokemonFormContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onNombreChange = viewModel::onNombreChange,
        onTipoChange = viewModel::onTipoChange,
        onNivelChange = viewModel::onNivelChange,
        onSubmit = viewModel::submit,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PokemonFormContent(
    state: PokemonFormUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onNombreChange: (String) -> Unit,
    onTipoChange: (String) -> Unit,
    onNivelChange: (Int) -> Unit,
    onSubmit: () -> Unit,
) {
    var showDiscardDialog by remember { mutableStateOf(false) }

    val handleExit: () -> Unit = {
        if (state.isEditMode && state.hasChanges) showDiscardDialog = true else onBack()
    }

    BackHandler(enabled = state.isEditMode && state.hasChanges) {
        showDiscardDialog = true
    }

    if (showDiscardDialog) {
        ConfirmDialog(
            icon = Icons.Default.WarningAmber,
            title = "Descartar cambios?",
            text = "Tienes cambios sin guardar. Si sales ahora se perderan.",
            confirmLabel = "Descartar",
            onConfirm = {
                showDiscardDialog = false
                onBack()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditMode) {
                            "Editar ${state.original?.nombre.orEmpty()}"
                        } else {
                            "Capturar Pokemon"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleExit) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            state.isInitialLoading -> LoadingView(modifier = Modifier.padding(padding))

            state.isEditMode && state.original == null && state.errorMessage != null -> {
                ErrorView(
                    message = state.errorMessage,
                    onRetry = onBack,
                    buttonText = "Volver",
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                val previewTypeColor = pokemonTypeColor(
                    state.tipo.split(",").firstOrNull()?.trim()
                )

                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (state.isEditMode) {
                        EditSpriteHeader(
                            nombre = state.nombre,
                            spriteUrl = state.original?.spriteUrl,
                            typeColor = previewTypeColor
                        )
                    } else {
                        CapturePreviewCard(
                            nombre = state.nombre,
                            nivel = state.nivel,
                            typeColor = previewTypeColor
                        )
                    }

                    val nombreError = state.fieldErrors["nombre"]
                    OutlinedTextField(
                        value = state.nombre,
                        onValueChange = onNombreChange,
                        label = { Text("Nombre") },
                        singleLine = true,
                        isError = nombreError != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        trailingIcon = if (state.nombre.isNotEmpty()) {
                            {
                                IconButton(onClick = { onNombreChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar nombre")
                                }
                            }
                        } else null,
                        supportingText = {
                            when {
                                nombreError != null -> Text(nombreError)
                                state.nombreModified -> Text("Modificado")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!state.isEditMode) {
                        PokeApiInfoBanner()
                    }

                    val tipoError = state.fieldErrors["tipo"]
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.tipo,
                            onValueChange = onTipoChange,
                            label = { Text(if (state.isEditMode) "Tipo" else "Tipo (respaldo)") },
                            singleLine = true,
                            isError = tipoError != null,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            supportingText = {
                                when {
                                    tipoError != null -> Text(tipoError)
                                    state.tipoModified -> Text("Modificado")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!state.isEditMode) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                QUICK_TYPES.forEach { chipType ->
                                    val selected = state.tipo.equals(chipType, ignoreCase = true)
                                    SuggestionChip(
                                        onClick = { onTipoChange(chipType) },
                                        label = { Text(chipType) },
                                        colors = if (selected) {
                                            SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        } else {
                                            SuggestionChipDefaults.suggestionChipColors()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    LevelSelectorCard(
                        nivel = state.nivel,
                        originalNivel = state.original?.nivel,
                        isEditMode = state.isEditMode,
                        nivelModified = state.nivelModified,
                        nivelError = state.fieldErrors["nivel"],
                        onNivelChange = onNivelChange
                    )

                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val buttonEnabled = !state.isSaving && (!state.isEditMode || state.hasChanges)
                    Button(
                        onClick = onSubmit,
                        enabled = buttonEnabled,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isEditMode) Icons.Default.Check else Icons.Default.CatchingPokemon,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (state.isEditMode) "Guardar cambios" else "Capturar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (state.isEditMode && state.changesCount > 0) {
                        Text(
                            text = if (state.changesCount == 1) {
                                "1 cambio sin guardar"
                            } else {
                                "${state.changesCount} cambios sin guardar"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CreatePokemonFormPreview() {
    PokeTrainerTheme {
        PokemonFormContent(
            state = PokemonFormUiState(
                nombre = "Charmander",
                tipo = "fire",
                nivel = 5
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNombreChange = {},
            onTipoChange = {},
            onNivelChange = {},
            onSubmit = {}
        )

    }
}

@Preview(showBackground = true)
@Composable
private fun EditPokemonFormPreview() {
    PokeTrainerTheme {
        PokemonFormContent(
            state = PokemonFormUiState(
                nombre = "Ivysaur",
                tipo = "grass,poison",
                nivel = 16,
                original = com.example.proyectoramiroparejas.data.remote.dto.PokemonDto(
                    id = 1,
                    userId = 1,
                    nombre = "Bulbasaur",
                    tipo = "grass,poison",
                    nivel = 5,
                    spriteUrl = null
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNombreChange = {},
            onTipoChange = {},
            onNivelChange = {},
            onSubmit = {}
        )
    }
}