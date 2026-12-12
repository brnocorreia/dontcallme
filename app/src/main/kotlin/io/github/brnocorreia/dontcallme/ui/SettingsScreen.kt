package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.ReturnWindow
import io.github.brnocorreia.dontcallme.data.Preferences

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(undo: UndoSnackbar, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val preferences = remember(context) { Preferences(context) }
    val returnWindow by remember(preferences) { preferences.observeReturnWindow() }
        .collectAsStateWithLifecycle(preferences.returnWindow)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { UndoSnackbarHost(undo) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            ReturnWindowSetting(
                selected = returnWindow,
                onSelect = {
                    if (it != returnWindow) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    preferences.returnWindow = it
                },
            )
            PrivacyCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReturnWindowSetting(selected: ReturnWindow, onSelect: (ReturnWindow) -> Unit) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.return_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.return_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column(Modifier.selectableGroup()) {
        ReturnWindow.entries.forEachIndexed { index, window ->
            val shapes = ListItemDefaults.segmentedShapes(index, ReturnWindow.entries.size)
            SegmentedListItem(
                selected = window == selected,
                onClick = { onSelect(window) },
                // O selecionado se destaca só pela cor; cantos próprios quebrariam o grupo.
                shapes = shapes.copy(selectedShape = shapes.shape),
                colors = listItemColors(),
                leadingContent = { RadioButton(selected = window == selected, onClick = null) },
                modifier = Modifier
                    .listItemSpacing(index, ReturnWindow.entries.size)
                    .semantics { role = Role.RadioButton },
            ) {
                Text(stringResource(window.label), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PrivacyCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mascot(Mood.Asleep, colors.primary, colors.onPrimary, Modifier.size(72.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.privacy_description), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.app_version, version),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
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
