package io.github.brnocorreia.dontcallme.ui

import android.appwidget.AppWidgetManager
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.AppLanguage
import io.github.brnocorreia.dontcallme.PauseControl
import io.github.brnocorreia.dontcallme.PauseWidget
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.ReturnWindow
import io.github.brnocorreia.dontcallme.ThemeMode
import io.github.brnocorreia.dontcallme.appLanguage
import io.github.brnocorreia.dontcallme.applyTheme
import io.github.brnocorreia.dontcallme.data.Preferences
import io.github.brnocorreia.dontcallme.data.Routine

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    routines: List<Routine>,
    undo: UndoSnackbar,
    onOpenRoutines: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val preferences = remember(context) { Preferences(context) }
    val returnWindow by remember(preferences) { preferences.observeReturnWindow() }
        .collectAsStateWithLifecycle(preferences.returnWindow)
    val notifyBlocks by remember(preferences) { preferences.observeNotifyBlocks() }
        .collectAsStateWithLifecycle(preferences.notifyBlocks)
    val notifyPause by remember(preferences) { preferences.observeNotifyPause() }
        .collectAsStateWithLifecycle(preferences.notifyPause)
    val callerInfo = rememberCallerInfoAccess()
    val widgets = remember(context) { AppWidgetManager.getInstance(context) }
    val theme by remember(preferences) { preferences.observeTheme() }
        .collectAsStateWithLifecycle(preferences.theme)
    var language by remember(context) { mutableStateOf(context.appLanguage) }
    // O idioma também pode ser trocado nas configurações do Android.
    LifecycleResumeEffect(context) {
        language = context.appLanguage
        onPauseOrDispose {}
    }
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
            fun <T> select(option: T, selected: T, save: (T) -> Unit) {
                if (option == selected) return
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                save(option)
            }

            fun toggle(checked: Boolean, save: (Boolean) -> Unit) {
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                )
                save(checked)
            }

            RoutinesItem(routines, onOpenRoutines, Modifier.padding(top = 8.dp, bottom = 24.dp))
            ChoiceSetting(
                title = stringResource(R.string.return_title),
                description = stringResource(R.string.return_description),
                options = ReturnWindow.entries,
                selected = returnWindow,
                label = { it.label },
                onSelect = { option -> select(option, returnWindow) { preferences.returnWindow = it } },
            )
            SwitchSetting(
                title = stringResource(R.string.notify_blocks_title),
                description = stringResource(R.string.notify_blocks_description),
                checked = notifyBlocks,
                onCheckedChange = { checked -> toggle(checked) { preferences.notifyBlocks = it } },
                index = 0,
                count = 2,
                modifier = Modifier.padding(top = 24.dp),
            )
            SwitchSetting(
                title = stringResource(R.string.notify_pause_title),
                description = stringResource(R.string.notify_pause_description),
                checked = notifyPause,
                onCheckedChange = { checked ->
                    toggle(checked) {
                        preferences.notifyPause = it
                        // Vale também para uma pausa já em vigor.
                        PauseControl.refresh(context)
                    }
                },
                index = 1,
                count = 2,
            )
            SwitchSetting(
                title = stringResource(R.string.caller_info_title),
                description = stringResource(R.string.caller_info_description),
                checked = callerInfo.granted,
                onCheckedChange = { checked ->
                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    if (checked) callerInfo.request() else callerInfo.openAppSettings()
                },
                index = 0,
                count = 1,
                modifier = Modifier.padding(top = 24.dp),
            )
            // Remover é pela tela inicial: o Android não deixa o app fazer isso.
            if (widgets.isRequestPinAppWidgetSupported) {
                WidgetSetting(
                    onAdd = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        widgets.requestPinAppWidget(PauseWidget.component(context), null, null)
                    },
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            ChoiceSetting(
                title = stringResource(R.string.theme_title),
                options = ThemeMode.entries,
                selected = theme,
                label = { it.label },
                onSelect = { option ->
                    select(option, theme) {
                        preferences.theme = it
                        applyTheme(context, it)
                    }
                },
                modifier = Modifier.padding(top = 24.dp),
            )
            ChoiceSetting(
                title = stringResource(R.string.language_title),
                options = AppLanguage.entries,
                selected = language,
                label = { it.label },
                onSelect = { option ->
                    select(option, language) {
                        language = it
                        context.appLanguage = it
                    }
                },
                modifier = Modifier.padding(top = 24.dp),
            )
            PrivacyCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> ChoiceSetting(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> Int,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Column(
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Column(Modifier.selectableGroup()) {
        options.forEachIndexed { index, option ->
            val shapes = ListItemDefaults.segmentedShapes(index, options.size)
            SegmentedListItem(
                selected = option == selected,
                onClick = { onSelect(option) },
                // O selecionado se destaca só pela cor; cantos próprios quebrariam o grupo.
                shapes = shapes.copy(selectedShape = shapes.shape),
                colors = listItemColors(),
                leadingContent = { RadioButton(selected = option == selected, onClick = null) },
                modifier = Modifier
                    .listItemSpacing(index, options.size)
                    .semantics { role = Role.RadioButton },
            ) {
                Text(stringResource(label(option)), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SwitchSetting(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val colors = listItemColors()
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        // Quem mostra o estado é o interruptor; o item não muda de forma nem de cor.
        shapes = shapes.copy(selectedShape = shapes.shape),
        colors = colors.copy(
            selectedContainerColor = colors.containerColor,
            selectedContentColor = colors.contentColor,
            selectedSupportingContentColor = colors.supportingContentColor,
        ),
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = modifier
            .listItemSpacing(index, count)
            .semantics { role = Role.Switch },
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WidgetSetting(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
        Text(
            text = stringResource(R.string.widget_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
    }
    SegmentedListItem(
        onClick = onAdd,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = listItemColors(),
        supportingContent = { Text(stringResource(R.string.widget_description)) },
        trailingContent = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
        modifier = Modifier.listItemSpacing(index = 0, count = 1),
    ) {
        Text(stringResource(R.string.widget_add), style = MaterialTheme.typography.titleMedium)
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

@get:StringRes
private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.System -> R.string.same_as_device
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    }

@get:StringRes
private val AppLanguage.label: Int
    get() = when (this) {
        AppLanguage.System -> R.string.same_as_device
        AppLanguage.Portuguese -> R.string.language_portuguese
        AppLanguage.English -> R.string.language_english
        AppLanguage.Spanish -> R.string.language_spanish
    }
