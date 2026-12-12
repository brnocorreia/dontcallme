package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.ReturnWindow
import io.github.brnocorreia.dontcallme.data.Preferences

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val preferences = remember(context) { Preferences(context) }
    val returnWindow by remember(preferences) { preferences.observeReturnWindow() }
        .collectAsStateWithLifecycle(preferences.returnWindow)

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ReturnWindowSetting(
            selected = returnWindow,
            onSelect = { preferences.returnWindow = it },
        )
    }
}

@Composable
private fun ReturnWindowSetting(selected: ReturnWindow, onSelect: (ReturnWindow) -> Unit) {
    Text(
        text = stringResource(R.string.return_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            .semantics { heading() },
    )
    Text(
        text = stringResource(R.string.return_description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
    Column(Modifier.selectableGroup()) {
        ReturnWindow.entries.forEach { window ->
            ListItem(
                headlineContent = { Text(stringResource(window.label)) },
                leadingContent = { RadioButton(selected = window == selected, onClick = null) },
                modifier = Modifier.selectable(
                    selected = window == selected,
                    role = Role.RadioButton,
                    onClick = { onSelect(window) },
                ),
            )
        }
    }
}

@get:StringRes
private val ReturnWindow.label: Int
    get() = when (this) {
        ReturnWindow.OneDay -> R.string.return_one_day
        ReturnWindow.SevenDays -> R.string.return_seven_days
        ReturnWindow.ThirtyDays -> R.string.return_thirty_days
        ReturnWindow.Off -> R.string.return_off
    }
