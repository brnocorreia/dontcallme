package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Destaca os itens do fundo da tela, igual em todas as listas. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun listItemColors(): ListItemColors = ListItemDefaults.segmentedColors(
    containerColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceBright
    },
)

/** Margem lateral e a fresta entre itens do mesmo grupo. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.listItemSpacing(index: Int, count: Int): Modifier =
    padding(
        start = 16.dp,
        end = 16.dp,
        bottom = if (index < count - 1) ListItemDefaults.SegmentedGap else 0.dp,
    )
