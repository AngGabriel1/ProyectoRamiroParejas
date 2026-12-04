package com.example.proyectoramiroparejas.ui.screens.pokemon

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import com.example.proyectoramiroparejas.R
import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto
import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto
import com.example.proyectoramiroparejas.ui.UiState
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pantalla raíz de Detalle de Pokémon (la única que conoce el ViewModel).
 * Navegación: onBack = goBack(), onEdit = navigate(EditPokemon(id)),
 *             onTrainerClick = navigate(TrainerDetail(trainerId)).
 */
@Composable
fun PokemonDetailScreen(
    id: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTrainerClick: (Int) -> Unit,
    viewModel: PokemonDetailViewModel = viewModel(factory = PokemonDetailViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isOwner by viewModel.isOwner.collectAsStateWithLifecycle()
    val isReleasing by viewModel.isReleasing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    // Tras liberar: regresar; la lista de Mi equipo se actualiza sola con PokemonChange.Released.
    LaunchedEffect(Unit) {
        viewModel.released.collect { onBack() }
    }

    PokemonDetailContent(
        state = state,
        isOwner = isOwner,
        isReleasing = isReleasing,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onEdit = onEdit,
        onRelease = viewModel::release,
        onTrainerClick = onTrainerClick,
        onRetry = viewModel::load,
    )
}

/** Contenido sin ViewModel (state hoisting): datos + lambdas. Es lo que usan los @Preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonDetailContent(
    state: UiState<PokemonDto>,
    isOwner: Boolean,
    isReleasing: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRelease: () -> Unit,
    onTrainerClick: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    var showReleaseDialog by rememberSaveable { mutableStateOf(false) }
    val pokemon = if (state is UiState.Success) state.data else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isReleasing) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                        )
                    }
                },
                actions = {
                    if (isOwner && pokemon != null) {
                        IconButton(onClick = onEdit, enabled = !isReleasing) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.detail_edit))
                        }
                        IconButton(onClick = { showReleaseDialog = true }, enabled = !isReleasing) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.detail_release))
                        }
                    }
                },
                // Transparente: el degradado del encabezado se ve por detrás.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (state) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    DetailError(
                        message = if (state.code == 404) stringResource(R.string.detail_error_gone) else state.message,
                        isNotFound = state.code == 404,
                        onRetry = onRetry,
                        onBack = onBack,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
                is UiState.Success -> {
                    DetailBody(
                        pokemon = state.data,
                        topPadding = innerPadding.calculateTopPadding(),
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        onTrainerClick = onTrainerClick,
                    )
                }
            }

            // Mientras se libera: bloquea toques y muestra progreso.
            if (isReleasing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }

    if (showReleaseDialog && pokemon != null) {
        AlertDialog(
            onDismissRequest = { showReleaseDialog = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(stringResource(R.string.detail_release_title, pokemon.nombre)) },
            text = { Text(stringResource(R.string.detail_release_text, pokemon.nombre)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReleaseDialog = false
                        onRelease()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.detail_release))
                }
            },
            dismissButton = {
                TextButton(onClick = { showReleaseDialog = false }) {
                    Text(stringResource(R.string.detail_cancel))
                }
            },
        )
    }
}

@Composable
private fun DetailBody(
    pokemon: PokemonDto,
    topPadding: Dp,
    bottomPadding: Dp,
    onTrainerClick: (Int) -> Unit,
) {
    val typeColor = pokemon.tipos.firstOrNull()?.let { detailTypeColor(it) } ?: UnknownTypeColor
    val capturedAt = formatCapturedDate(pokemon.createdAt) ?: stringResource(R.string.detail_unknown)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomPadding),
    ) {
        // Encabezado: degradado del color del primer tipo (20 % -> 10 %), esquinas inferiores de 32 dp.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(typeColor.copy(alpha = 0.20f), typeColor.copy(alpha = 0.10f)),
                    ),
                    shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                )
                .padding(top = topPadding + 8.dp, bottom = 24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(192.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        DetailSprite(url = pokemon.spriteUrl, name = pokemon.nombre, size = 168.dp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = pokemon.nombre,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pokemon.tipos.forEach { DetailTypeChip(it) }
                }
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Tarjeta de nivel
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.detail_level),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.detail_level_value, pokemon.nivel),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (pokemon.nivel / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                }
            }

            // Datos: entrenador, región y fecha de captura
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                val noColor = ListItemDefaults.colors(containerColor = Color.Transparent)
                val trainerName = pokemon.trainer?.name ?: stringResource(R.string.detail_unknown)

                ListItem(
                    modifier = Modifier.clickable { onTrainerClick(pokemon.userId) },
                    overlineContent = { Text(stringResource(R.string.detail_trainer)) },
                    headlineContent = { Text(trainerName) },
                    leadingContent = { DetailTrainerAvatar(trainerName) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    },
                    colors = noColor,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    overlineContent = { Text(stringResource(R.string.detail_region)) },
                    headlineContent = {
                        Text(pokemon.trainer?.region ?: stringResource(R.string.detail_unknown))
                    },
                    leadingContent = {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    },
                    colors = noColor,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    overlineContent = { Text(stringResource(R.string.detail_captured)) },
                    headlineContent = { Text(capturedAt) },
                    leadingContent = {
                        Icon(
                            Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    },
                    colors = noColor,
                )
            }
        }
    }
}

@Composable
private fun DetailTrainerAvatar(name: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Sprite, TypeChip y errores
// ---------------------------------------------------------------------------

@Composable
private fun DetailSprite(url: String?, name: String, size: Dp) {
    if (url == null) {
        DetailPokeball(size = size * 0.6f)
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = stringResource(R.string.detail_sprite_desc, name),
            modifier = Modifier.size(size),
            loading = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator()
                }
            },
            error = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    DetailPokeball(size = size * 0.6f)
                }
            },
        )
    }
}

/** Pokébola gris con contorno discontinuo (placeholder cuando no hay sprite). */
@Composable
private fun DetailPokeball(size: Dp) {
    val gray = MaterialTheme.colorScheme.outline
    Canvas(modifier = Modifier.size(size)) {
        val d = this.size.minDimension
        val stroke = d * 0.05f
        val dashed = PathEffect.dashPathEffect(floatArrayOf(stroke * 3f, stroke * 2f))
        drawCircle(
            color = gray,
            radius = d / 2f - stroke / 2f,
            style = Stroke(width = stroke, pathEffect = dashed),
        )
        drawLine(
            color = gray,
            start = Offset(stroke, d / 2f),
            end = Offset(d - stroke, d / 2f),
            strokeWidth = stroke,
            pathEffect = dashed,
        )
        drawCircle(color = gray, radius = d * 0.14f, style = Stroke(width = stroke))
    }
}

@Composable
private fun DetailTypeChip(type: String) {
    val color = detailTypeColor(type)
    val label = detailTypeLabelRes(type)?.let { stringResource(it) } ?: type
    // Texto oscuro sobre tipos claros (p. ej. Eléctrico), blanco sobre el resto.
    val textColor = if (color.luminance() > 0.5f) Color(0xFF1B1B1B) else Color.White
    Surface(shape = RoundedCornerShape(8.dp), color = color) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private val UnknownTypeColor = Color(0xFF9E9E9E)

private fun detailTypeColor(type: String): Color = when (type.trim().lowercase()) {
    "fire" -> Color(0xFFF08030)
    "water" -> Color(0xFF6890F0)
    "grass" -> Color(0xFF78C850)
    "electric" -> Color(0xFFF8D030)
    "poison" -> Color(0xFFA040A0)
    "normal" -> Color(0xFFA8A878)
    "psychic" -> Color(0xFFF85888)
    "ice" -> Color(0xFF98D8D8)
    "fighting" -> Color(0xFFC03028)
    "ground" -> Color(0xFFE0C068)
    "flying" -> Color(0xFFA890F0)
    "bug" -> Color(0xFFA8B820)
    "rock" -> Color(0xFFB8A038)
    "ghost" -> Color(0xFF705898)
    "dragon" -> Color(0xFF7038F8)
    "dark" -> Color(0xFF705848)
    "steel" -> Color(0xFFB8B8D0)
    "fairy" -> Color(0xFFEE99AC)
    else -> UnknownTypeColor
}

/** null = tipo no reconocido: se muestra el texto tal cual y en gris. */
@StringRes
private fun detailTypeLabelRes(type: String): Int? = when (type.trim().lowercase()) {
    "fire" -> R.string.detail_type_fire
    "water" -> R.string.detail_type_water
    "grass" -> R.string.detail_type_grass
    "electric" -> R.string.detail_type_electric
    "poison" -> R.string.detail_type_poison
    "normal" -> R.string.detail_type_normal
    "psychic" -> R.string.detail_type_psychic
    "ice" -> R.string.detail_type_ice
    "fighting" -> R.string.detail_type_fighting
    "ground" -> R.string.detail_type_ground
    "flying" -> R.string.detail_type_flying
    "bug" -> R.string.detail_type_bug
    "rock" -> R.string.detail_type_rock
    "ghost" -> R.string.detail_type_ghost
    "dragon" -> R.string.detail_type_dragon
    "dark" -> R.string.detail_type_dark
    "steel" -> R.string.detail_type_steel
    "fairy" -> R.string.detail_type_fairy
    else -> null
}

/** "2026-11-24T18:00:00+00:00" -> "24/11/2026" (en la zona horaria del teléfono). */
private fun formatCapturedDate(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        OffsetDateTime.parse(raw)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.getOrNull()
}

@Composable
private fun DetailError(
    message: String,
    isNotFound: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(12.dp))
        Text(text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        // 404: ya no existe -> "Volver"; otros errores -> "Reintentar".
        FilledTonalButton(onClick = if (isNotFound) onBack else onRetry) {
            Text(stringResource(if (isNotFound) R.string.detail_back_button else R.string.detail_retry))
        }
    }
}

// ---------------------------------------------------------------------------
// Previews con datos falsos
// ---------------------------------------------------------------------------

private val previewPokemon = PokemonDto(
    id = 25,
    userId = 1,
    nombre = "Pikachu",
    tipo = "electric",
    nivel = 42,
    spriteUrl = null,
    trainer = TrainerDto(id = 1, name = "Ash Ketchum", email = "ash@example.com", region = "Kanto"),
    createdAt = "2026-11-24T18:00:00+00:00",
)

@Preview(showBackground = true, showSystemUi = true, name = "Detalle - mi Pokémon")
@Composable
private fun PokemonDetailOwnerPreview() {
    PokeTrainerTheme {
        PokemonDetailContent(
            state = UiState.Success(previewPokemon),
            isOwner = true,
            isReleasing = false,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {}, onEdit = {}, onRelease = {}, onTrainerClick = {}, onRetry = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Detalle - no existe (oscuro)",
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PokemonDetailNotFoundPreview() {
    PokeTrainerTheme {
        PokemonDetailContent(
            state = UiState.Error("Recurso no encontrado", 404),
            isOwner = false,
            isReleasing = false,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {}, onEdit = {}, onRelease = {}, onTrainerClick = {}, onRetry = {},
        )
    }
}
