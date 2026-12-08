package com.example.proyectoramiroparejas.ui.screens.trainers

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import com.example.proyectoramiroparejas.R
import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto
import com.example.proyectoramiroparejas.data.remote.dto.TrainerDto
import com.example.proyectoramiroparejas.ui.UiState
import com.example.proyectoramiroparejas.ui.components.EmptyView
import com.example.proyectoramiroparejas.ui.components.ErrorView
import com.example.proyectoramiroparejas.ui.components.LevelBadge
import com.example.proyectoramiroparejas.ui.components.LoadingView
import com.example.proyectoramiroparejas.ui.components.pokemonTypeColor
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pantalla raíz de Detalle de Entrenador (única que conoce el ViewModel).
 * Navegación: onBack = goBack(), onPokemonClick = navigate(PokemonDetail(id)),
 *             onEditProfile = switchTab(PROFILE).
 */
@Composable
fun TrainerDetailScreen(
    id: Int,
    onBack: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
    viewModel: TrainerDetailViewModel = viewModel(factory = TrainerDetailViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isCurrentUser by viewModel.isCurrentUser.collectAsStateWithLifecycle()

    TrainerDetailContent(
        state = state,
        isCurrentUser = isCurrentUser,
        onBack = onBack,
        onPokemonClick = onPokemonClick,
        onEditProfile = onEditProfile,
        onRetry = viewModel::load,
    )
}

/** Contenido sin ViewModel (state hoisting): datos + lambdas. Es lo que usan los @Preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerDetailContent(
    state: UiState<TrainerDto>,
    isCurrentUser: Boolean,
    onBack: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trainer = (state as? UiState.Success)?.data

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    if (trainer != null) {
                        Text(
                            text = trainer.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.trainer_detail_back),
                        )
                    }
                },
                actions = {
                    if (isCurrentUser && trainer != null) {
                        IconButton(onClick = onEditProfile) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.trainer_detail_edit_profile),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (state) {
                is UiState.Loading -> LoadingView()
                is UiState.Error -> {
                    val isNotFound = state.code == 404
                    ErrorView(
                        message = if (isNotFound) {
                            stringResource(R.string.trainer_detail_not_found)
                        } else {
                            state.message
                        },
                        buttonText = stringResource(
                            if (isNotFound) R.string.trainer_detail_back
                            else R.string.trainer_detail_retry,
                        ),
                        onRetry = if (isNotFound) onBack else onRetry,
                    )
                }
                is UiState.Success -> {
                    TrainerDetailBody(
                        trainer = state.data,
                        onPokemonClick = onPokemonClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainerDetailBody(
    trainer: TrainerDto,
    onPokemonClick: (Int) -> Unit,
) {
    val team = trainer.pokemon.orEmpty()
    val pokemonCount = trainer.pokemonCount ?: team.size
    val memberSince = formatMemberSince(trainer.createdAt)
        ?: stringResource(R.string.trainer_detail_unknown)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TrainerLargeAvatar(name = trainer.name)

                Spacer(Modifier.height(14.dp))

                Text(
                    text = trainer.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                TrainerRegionBadge(region = trainer.region)

                Spacer(Modifier.height(20.dp))

                TrainerStatsCard(
                    pokemonCount = pokemonCount,
                    memberSince = memberSince,
                )

                Spacer(Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.trainer_detail_team_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (team.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EmptyView(
                    message = stringResource(R.string.trainer_detail_empty_team),
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        } else {
            items(team, key = { it.id }) { pokemon ->
                TrainerPokemonGridCard(
                    pokemon = pokemon,
                    onClick = { onPokemonClick(pokemon.id) },
                )
            }
        }
    }
}

@Composable
private fun TrainerLargeAvatar(name: String) {
    val initials = name.trim().split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "?" }

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(88.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun TrainerRegionBadge(region: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = region,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TrainerStatsCard(
    pokemonCount: Int,
    memberSince: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = pokemonCount.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.trainer_detail_pokemon_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            VerticalDivider(
                modifier = Modifier.height(36.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = memberSince,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.trainer_detail_since_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TrainerPokemonGridCard(
    pokemon: PokemonDto,
    onClick: () -> Unit,
) {
    val typeColor = pokemonTypeColor(pokemon.tipos.firstOrNull())

    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(typeColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                TrainerPokemonSprite(
                    url = pokemon.spriteUrl,
                    name = pokemon.nombre,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = pokemon.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            LevelBadge(nivel = pokemon.nivel)
        }
    }
}

@Composable
private fun TrainerPokemonSprite(url: String?, name: String) {
    if (url.isNullOrBlank()) {
        TeamPokeball(modifier = Modifier.size(64.dp))
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(0.78f),
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            },
            error = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TeamPokeball(modifier = Modifier.size(64.dp))
                }
            },
        )
    }
}

@Composable
private fun TeamPokeball(modifier: Modifier = Modifier) {
    val red = Color(0xFFC62828)
    val dark = Color(0xFF212121)
    Canvas(modifier = modifier) {
        val d = size.minDimension
        val r = d / 2f
        val band = d * 0.1f
        val stroke = d * 0.055f
        val circle = Path().apply { addOval(Rect(0f, 0f, d, d)) }

        clipPath(circle) {
            drawRect(color = Color.White)
            drawArc(
                color = red,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset.Zero,
                size = Size(d, d),
            )
            drawRect(color = dark, topLeft = Offset(0f, r - band / 2f), size = Size(d, band))
        }
        drawCircle(
            color = dark,
            radius = r - stroke / 2f,
            center = Offset(r, r),
            style = Stroke(width = stroke),
        )
        drawCircle(color = Color.White, radius = r * 0.28f, center = Offset(r, r))
        drawCircle(
            color = dark,
            radius = r * 0.28f,
            center = Offset(r, r),
            style = Stroke(width = stroke),
        )
    }
}

/** "2026-11-24T18:00:00+00:00" -> "11/2026" (en la zona horaria del dispositivo). */
private fun formatMemberSince(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        OffsetDateTime.parse(raw)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MM/yyyy"))
    }.getOrNull()
}

// ---------------------------------------------------------------------------
// Previews con datos falsos
// ---------------------------------------------------------------------------

private val previewTrainerDetail = TrainerDto(
    id = 1,
    name = "Ash Ketchum",
    email = "ash@example.com",
    region = "Kanto",
    pokemonCount = 6,
    createdAt = "2026-11-24T18:00:00+00:00",
    pokemon = listOf(
        PokemonDto(id = 25, userId = 1, nombre = "Pikachu", tipo = "electric", nivel = 25, spriteUrl = null),
        PokemonDto(id = 6, userId = 1, nombre = "Charizard", tipo = "fire,flying", nivel = 36, spriteUrl = null),
        PokemonDto(id = 1, userId = 1, nombre = "Bulbasaur", tipo = "grass,poison", nivel = 18, spriteUrl = null),
        PokemonDto(id = 7, userId = 1, nombre = "Squirtle", tipo = "water", nivel = 14, spriteUrl = null),
    ),
)

@Preview(showBackground = true, showSystemUi = true, name = "Detalle Entrenador - claro")
@Composable
private fun TrainerDetailPreview() {
    PokeTrainerTheme {
        TrainerDetailContent(
            state = UiState.Success(previewTrainerDetail),
            isCurrentUser = false,
            onBack = {},
            onPokemonClick = {},
            onEditProfile = {},
            onRetry = {},
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "Detalle Entrenador - oscuro",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TrainerDetailDarkPreview() {
    PokeTrainerTheme {
        TrainerDetailContent(
            state = UiState.Success(previewTrainerDetail),
            isCurrentUser = true,
            onBack = {},
            onPokemonClick = {},
            onEditProfile = {},
            onRetry = {},
        )
    }
}
