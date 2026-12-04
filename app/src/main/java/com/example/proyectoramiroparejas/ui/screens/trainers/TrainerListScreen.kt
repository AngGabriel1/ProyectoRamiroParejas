package com.example.proyectoramiroparejas.ui.screens.trainers

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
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
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme

/**
 * Pantalla raíz de Entrenadores (la única que conoce el ViewModel).
 * Navegación: tarjeta -> navigator.navigate(TrainerDetail(id)).
 */
@Composable
fun TrainerListScreen(
    onTrainerClick: (Int) -> Unit,
    viewModel: TrainerListViewModel = viewModel(factory = TrainerListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val myId by viewModel.myId.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    TrainerListContent(
        state = state,
        query = query,
        myId = myId,
        isRefreshing = isRefreshing,
        isLoadingMore = isLoadingMore,
        snackbarHostState = snackbarHostState,
        onQueryChange = viewModel::onQueryChange,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadNextPage,
        onRetry = viewModel::load,
        onTrainerClick = onTrainerClick,
    )
}

/** Contenido sin ViewModel (state hoisting): datos + lambdas. Es lo que usan los @Preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerListContent(
    state: UiState<List<TrainerDto>>,
    query: String,
    myId: Int?,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    snackbarHostState: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onTrainerClick: (Int) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.trainers_title))
                        if (state is UiState.Success) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.trainers_count, state.data.size, state.data.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // El Scaffold de la navegación ya reserva el espacio de la barra inferior.
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            if (state is UiState.Success) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    placeholder = { Text(stringResource(R.string.trainers_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.trainers_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when (state) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        TrainersError(message = state.message, onRetry = onRetry)
                    }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            TrainersEmpty(
                                message = stringResource(
                                    if (query.isBlank()) R.string.trainers_empty
                                    else R.string.trainers_no_results,
                                ),
                            )
                        } else {
                            TrainerList(
                                trainers = state.data,
                                myId = myId,
                                isLoadingMore = isLoadingMore,
                                onLoadMore = onLoadMore,
                                onTrainerClick = onTrainerClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainerList(
    trainers: List<TrainerDto>,
    myId: Int?,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onTrainerClick: (Int) -> Unit,
) {
    val listState = rememberLazyListState()

    // true cuando quedan pocas tarjetas por ver: pide la siguiente página.
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, trainers.size) {
        if (nearEnd) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(trainers, key = { it.id }) { trainer ->
            TrainerListCard(
                trainer = trainer,
                isMe = trainer.id == myId,
                onClick = { onTrainerClick(trainer.id) },
            )
        }
        if (isLoadingMore) {
            item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}

/** Tarjeta de entrenador: avatar de iniciales, nombre, "Región · N Pokémon" y hasta 4 mini-sprites. */
@Composable
private fun TrainerListCard(
    trainer: TrainerDto,
    isMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = trainer.pokemonCount ?: trainer.pokemon?.size ?: 0
    val sprites = trainer.pokemon.orEmpty().take(4)
    val extra = if (sprites.isEmpty()) 0 else (count - sprites.size).coerceAtLeast(0)

    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrainerAvatar(name = trainer.name)
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = trainer.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isMe) {
                            Spacer(Modifier.width(8.dp))
                            MeChip()
                        }
                    }
                    Text(
                        text = stringResource(R.string.trainers_region_count, trainer.region, count),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (count == 0) {
                Text(
                    text = stringResource(R.string.trainers_no_pokemon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (sprites.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    sprites.forEach { MiniSprite(url = it.spriteUrl) }
                    if (extra > 0) {
                        Text(
                            text = stringResource(R.string.trainers_more_count, extra),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainerAvatar(name: String) {
    val initials = name.trim().split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "?" }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/** Etiqueta "Tú" para el entrenador con sesión. */
@Composable
private fun MeChip() {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = stringResource(R.string.trainers_me),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun MiniSprite(url: String?) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(32.dp),
    ) {
        if (url == null) {
            MiniPokeball()
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                loading = { MiniPokeball() },
                error = { MiniPokeball() },
            )
        }
    }
}

/** Pokébola gris que se muestra cuando no hay sprite o aún carga. */
@Composable
private fun MiniPokeball() {
    val gray = MaterialTheme.colorScheme.outline
    Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
        val d = this.size.minDimension
        val stroke = d * 0.1f
        drawCircle(color = gray, radius = d / 2f - stroke / 2f, style = Stroke(width = stroke))
        drawLine(
            color = gray,
            start = Offset(0f, d / 2f),
            end = Offset(d, d / 2f),
            strokeWidth = stroke,
        )
        drawCircle(color = gray, radius = d * 0.15f, style = Stroke(width = stroke))
    }
}

@Composable
private fun TrainersError(message: String, onRetry: () -> Unit) {
    // Columna desplazable para que el pull to refresh también funcione aquí.
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.padding(6.dp))
        Text(text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.padding(6.dp))
        FilledTonalButton(onClick = onRetry) { Text(stringResource(R.string.trainers_retry)) }
    }
}

@Composable
private fun TrainersEmpty(message: String) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Groups,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.padding(6.dp))
        Text(text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

// ---------------------------------------------------------------------------
// Previews con datos falsos
// ---------------------------------------------------------------------------

private fun fakePokemon(id: Int, name: String) =
    PokemonDto(id = id, userId = 1, nombre = name, tipo = "normal", nivel = 5, spriteUrl = null)

private val previewTrainers = listOf(
    TrainerDto(
        id = 1, name = "Ash Ketchum", email = "ash@example.com", region = "Kanto", pokemonCount = 6,
        pokemon = listOf("Pikachu", "Bulbasaur", "Charmander", "Squirtle", "Pidgey").mapIndexed { i, n -> fakePokemon(i, n) },
    ),
    TrainerDto(
        id = 2, name = "Misty", email = "misty@example.com", region = "Kanto", pokemonCount = 2,
        pokemon = listOf(fakePokemon(10, "Staryu"), fakePokemon(11, "Psyduck")),
    ),
    TrainerDto(id = 3, name = "Brock", email = "brock@example.com", region = "Kanto", pokemonCount = 0),
)

@Preview(showBackground = true, showSystemUi = true, name = "Entrenadores - lista")
@Composable
private fun TrainerListPreview() {
    PokeTrainerTheme {
        TrainerListContent(
            state = UiState.Success(previewTrainers),
            query = "",
            myId = 1,
            isRefreshing = false,
            isLoadingMore = false,
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {}, onRefresh = {}, onLoadMore = {}, onRetry = {}, onTrainerClick = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Entrenadores - error (oscuro)",
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TrainerListErrorPreview() {
    PokeTrainerTheme {
        TrainerListContent(
            state = UiState.Error("Sin conexión con el servidor. Revisa tu red o la URL."),
            query = "",
            myId = null,
            isRefreshing = false,
            isLoadingMore = false,
            snackbarHostState = remember { SnackbarHostState() },
            onQueryChange = {}, onRefresh = {}, onLoadMore = {}, onRetry = {}, onTrainerClick = {},
        )
    }
}
