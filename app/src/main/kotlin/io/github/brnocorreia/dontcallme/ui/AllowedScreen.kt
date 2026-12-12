package io.github.brnocorreia.dontcallme.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.brnocorreia.dontcallme.R

@Composable
fun AllowedScreen(modifier: Modifier = Modifier) {
    EmptyState(stringResource(R.string.allowed_empty), modifier)
}
