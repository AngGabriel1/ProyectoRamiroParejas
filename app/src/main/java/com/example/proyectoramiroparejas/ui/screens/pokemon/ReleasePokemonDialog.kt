package com.example.proyectoramiroparejas.ui.screens.pokemon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.proyectoramiroparejas.R
import com.example.proyectoramiroparejas.ui.theme.PokeTrainerTheme

/**
 * Confirmación obligatoria antes de liberar (ConfirmDialog del documento):
 * icono, título "¿Liberar a X?", botón Cancelar y acción en color error.
 */
@Composable
fun ReleasePokemonDialog(
    pokemonName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
        title = { Text(stringResource(R.string.release_title, pokemonName)) },
        text = { Text(stringResource(R.string.release_text, pokemonName)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.release_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.release_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ReleasePokemonDialogPreview() {
    PokeTrainerTheme {
        ReleasePokemonDialog(pokemonName = "Pikachu", onConfirm = {}, onDismiss = {})
    }
}
