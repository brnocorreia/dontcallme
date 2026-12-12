package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.R

/** Pares de fundo e texto. */
private val LightPalette = listOf(
    Color(0xFFC6F0CF) to Color(0xFF06281A),
    Color(0xFFFFDF9B) to Color(0xFF271900),
    Color(0xFFFFD3CA) to Color(0xFF410001),
    Color(0xFFCDE5FF) to Color(0xFF001D32),
    Color(0xFFE9DDFF) to Color(0xFF22005D),
)
private val DarkPalette = listOf(
    Color(0xFF1A4F38) to Color(0xFFC6F0CF),
    Color(0xFF574200) to Color(0xFFFFDF9B),
    Color(0xFF7D2D22) to Color(0xFFFFDAD4),
    Color(0xFF1B4965) to Color(0xFFCDE5FF),
    Color(0xFF4A3D78) to Color(0xFFE9DDFF),
)

/**
 * Forma e cor tiradas de [seed], para o mesmo número ter sempre a mesma cara.
 *
 * Sem [label], mostra um telefone. É decorativo: leitores de tela o ignoram.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Avatar(
    seed: String,
    label: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    val hash = seed.hashCode()
    val shape = when (hash.mod(6)) {
        0 -> MaterialShapes.Cookie4Sided
        1 -> MaterialShapes.Cookie9Sided
        2 -> MaterialShapes.Clover4Leaf
        3 -> MaterialShapes.Sunny
        4 -> MaterialShapes.Pentagon
        else -> MaterialShapes.Circle
    }
    val palette = if (isSystemInDarkTheme()) DarkPalette else LightPalette
    val (container, content) = palette[hash.floorDiv(6).mod(palette.size)]
    Box(
        modifier = modifier
            .size(size)
            .background(container, shape.toShape())
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (label == null) {
            Icon(painterResource(R.drawable.ic_call_block), null, Modifier.size(size * 0.45f), tint = content)
        } else {
            // O tamanho da forma é fixo, então o texto não acompanha a fonte do sistema.
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 1f),
            ) {
                Text(label, color = content, style = textStyle)
            }
        }
    }
}
