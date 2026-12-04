package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.proyectoramiroparejas.R

/**
 * Envuelve una tarjeta: al deslizar a la izquierda muestra el fondo de error con el icono Delete
 * y pide la liberación con [onRequestRelease] (la pantalla abre ReleasePokemonDialog).
 *
 * La tarjeta SIEMPRE regresa a su lugar: si el usuario cancela, no pasa nada; si confirma,
 * desaparece cuando el ViewModel la quita de la lista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToReleaseBox(
    onRequestRelease: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val currentOnRequest by rememberUpdatedState(onRequestRelease)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) currentOnRequest()
            false   // no se descarta aquí: decide el diálogo
        },
    )

    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enabled,
        backgroundContent = {
            val swiping = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            val background by animateColorAsState(
                targetValue = if (swiping) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
                label = "release_background",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(background, RoundedCornerShape(12.dp))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (swiping) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.release_swipe_desc),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        },
        content = { content() },
    )
}
