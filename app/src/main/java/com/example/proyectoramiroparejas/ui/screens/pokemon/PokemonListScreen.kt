package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectoramiroparejas.data.remote.dto.PokemonDto
import com.example.proyectoramiroparejas.ui.UiState
import com.example.proyectoramiroparejas.ui.components.ConfirmDialog
import com.example.proyectoramiroparejas.ui.components.EmptyView
import com.example.proyectoramiroparejas.ui.components.ErrorView
import com.example.proyectoramiroparejas.ui.components.LoadingView
import com.example.proyectoramiroparejas.ui.components.PokemonCard
import com.example.proyectoramiroparejas.ui.components.pokemonTypeLabel
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme

@Composable
fun PokemonListScreen(
    onPokemonClick: (Int) -> Unit,
    onAddClick: () -> Unit,
    viewModel: PokemonListViewModel = viewModel(factory = PokemonListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    PokemonListContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::load,
        onPokemonClick = onPokemonClick,
        onAddClick = onAddClick,
        onReleaseConfirmed = viewModel::release,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonListContent(
    state: UiState<List<PokemonDto>>,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onAddClick: () -> Unit,
    onReleaseConfirmed: (PokemonDto) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val listState = rememberLazyListState()
    val expandedFab by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    var selectedType by rememberSaveable { mutableStateOf("Todos") }
    var pokemonToRelease by remember { mutableStateOf<PokemonDto?>(null) }

    val allPokemon = (state as? UiState.Success)?.data.orEmpty()
    val availableTypes = remember(allPokemon) {
        listOf("Todos") + allPokemon.flatMap { it.tipos }.distinctBy { it.lowercase() }
    }
    val filteredPokemon = remember(allPokemon, selectedType) {
        if (selectedType == "Todos") allPokemon
        else allPokemon.filter { p -> p.tipos.any { it.equals(selectedType, ignoreCase = true) } }
    }

    pokemonToRelease?.let { target ->
        ConfirmDialog(
            icon = Icons.Default.Delete,
            title = "Liberar a ${target.nombre}?",
            text = "Esta accion eliminara al Pokemon de tu equipo de forma permanente.",
            confirmLabel = "Liberar",
            onConfirm = {
                onReleaseConfirmed(target)
                pokemonToRelease = null
            },
            onDismiss = { pokemonToRelease = null }
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mi equipo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (state is UiState.Success) {
                            Text(
                                text = "${allPokemon.size} Pokemon capturados",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar equipo")
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                expanded = expandedFab,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = { Icon(Icons.Default.Add, contentDescription = "Capturar") },
                text = { Text("Capturar", fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(16.dp)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state is UiState.Loading && allPokemon.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (state) {
                is UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorView(message = state.message, onRetry = onRefresh)
                is UiState.Success -> {
                    if (allPokemon.isEmpty()) {
                        EmptyView(
                            message = "Aun no has capturado ningun Pokemon",
                            actionLabel = "Capturar mi primer Pokemon",
                            onAction = onAddClick
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(availableTypes) { type ->
                                    val selected = selectedType.equals(type, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedType = type },
                                        label = {
                                            Text(if (type == "Todos") "Todos" else pokemonTypeLabel(type))
                                        },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                                        } else null
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items = filteredPokemon, key = { it.id }) { pokemon ->
                                    SwipeToReleaseCard(
                                        pokemon = pokemon,
                                        onClick = { onPokemonClick(pokemon.id) },
                                        onSwipeLeft = { pokemonToRelease = pokemon }
                                    )
                                }

                                item {
                                    Text(
                                        text = "Desliza a la izquierda para liberar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToReleaseCard(
    pokemon: PokemonDto,
    onClick: () -> Unit,
    onSwipeLeft: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onSwipeLeft()
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.error)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.onError)
                    Text(
                        text = "Liberar",
                        color = MaterialTheme.colorScheme.onError,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) {
        PokemonCard(pokemon = pokemon, onClick = onClick)
    }
}

@Preview(showBackground = true)
@Composable
private fun PokemonListScreenPreview() {
    val samplePokemon = listOf(
        PokemonDto(id = 1, userId = 1, nombre = "Bulbasaur", tipo = "grass,poison", nivel = 5, spriteUrl = null),
        PokemonDto(id = 2, userId = 1, nombre = "Pikachu", tipo = "electric", nivel = 12, spriteUrl = null),
        PokemonDto(id = 3, userId = 1, nombre = "Fakemon", tipo = "dragon", nivel = 1, spriteUrl = null),
    )
    PokeTrainerTheme {
        PokemonListContent(
            state = UiState.Success(samplePokemon),
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onPokemonClick = {},
            onAddClick = {},
            onReleaseConfirmed = {}
        )
    }
}