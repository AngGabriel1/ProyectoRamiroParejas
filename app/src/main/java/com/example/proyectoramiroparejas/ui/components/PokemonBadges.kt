package com.example.proyectoramiroparejas.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun TypeChip(tipo: String, modifier: Modifier = Modifier) {
    val bgColor = pokemonTypeColor(tipo)
    val darkText = tipo.lowercase().trim() in listOf(
        "electric", "electrico", "ice", "hielo", "steel", "acero"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Text(
            text = pokemonTypeLabel(tipo),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (darkText) Color(0xFF1C1B1F) else Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun LevelBadge(nivel: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Text(
            text = "Nv. $nivel",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun PokemonSprite(
    spriteUrl: String?,
    contentDescription: String?,
    size: Dp = 72.dp,
    modifier: Modifier = Modifier,
) {
    if (spriteUrl.isNullOrBlank()) {
        PokeballPlaceholder(size = size, modifier = modifier)
    } else {
        AsyncImage(
            model = spriteUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun PokeballPlaceholder(size: Dp = 64.dp, modifier: Modifier = Modifier) {
    val strokeColor = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.size(size * 0.72f)) {
        val stroke = Stroke(
            width = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = strokeColor, radius = radius, center = center, style = stroke)
        drawLine(
            color = strokeColor,
            start = Offset(0f, center.y),
            end = Offset(this.size.width, center.y),
            strokeWidth = 2.dp.toPx()
        )
        drawCircle(color = strokeColor, radius = radius * 0.28f, center = center, style = stroke)
    }
}

fun pokemonTypeLabel(tipo: String): String = when (tipo.lowercase().trim()) {
    "fire" -> "Fuego"
    "water" -> "Agua"
    "grass" -> "Planta"
    "electric" -> "Electrico"
    "poison" -> "Veneno"
    "normal" -> "Normal"
    "psychic" -> "Psiquico"
    "ice" -> "Hielo"
    "fighting" -> "Lucha"
    "ground" -> "Tierra"
    "flying" -> "Volador"
    "bug" -> "Bicho"
    "rock" -> "Roca"
    "ghost" -> "Fantasma"
    "dragon" -> "Dragon"
    "dark" -> "Siniestro"
    "steel" -> "Acero"
    "fairy" -> "Hada"
    else -> tipo
}

fun pokemonTypeColor(tipo: String?): Color = when (tipo?.lowercase()?.trim()) {
    "fire", "fuego" -> Color(0xFFF08030)
    "water", "agua" -> Color(0xFF6890F0)
    "grass", "planta" -> Color(0xFF78C850)
    "electric", "electrico" -> Color(0xFFF8D030)
    "poison", "veneno" -> Color(0xFFA040A0)
    "normal" -> Color(0xFFA8A878)
    "psychic", "psiquico" -> Color(0xFFF85888)
    "ice", "hielo" -> Color(0xFF98D8D8)
    "fighting", "lucha" -> Color(0xFFC03028)
    "ground", "tierra" -> Color(0xFFE0C068)
    "flying", "volador" -> Color(0xFFA890F0)
    "bug", "bicho" -> Color(0xFFA8B820)
    "rock", "roca" -> Color(0xFFB8A038)
    "ghost", "fantasma" -> Color(0xFF705898)
    "dragon" -> Color(0xFF7038F8)
    "dark", "siniestro" -> Color(0xFF705848)
    "steel", "acero" -> Color(0xFFB8B8D0)
    "fairy", "hada" -> Color(0xFFEE99AC)
    else -> Color(0xFF9E9E9E)
}