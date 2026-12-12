package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.areaCode
import io.github.brnocorreia.dontcallme.data.AllowedEntry
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.formatNumber

private const val NEW_ENTRY = 0L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AllowedScreen(undo: UndoSnackbar, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val dao = remember(context) { AppDatabase.get(context).allowedDao() }
    val entries by remember(dao) { dao.observeAll() }.collectAsStateWithLifecycle(null)

    // Guardado por id, para a edição continuar aberta ao girar a tela.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    val list = rememberLazyListState()
    val atTop by remember(list) { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    fun add() {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        editingId = NEW_ENTRY
    }

    fun remove(entry: AllowedEntry) {
        undo.launch {
            dao.delete(entry)
            Undoable(
                message = resources.getString(R.string.allowed_removed_message, entry.label),
                // Com id novo, o item volta no lugar em vez de retomar o deslize que o removeu.
                undo = { dao.insert(entry.copy(id = NEW_ENTRY)) },
            )
        }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.allowed_title)) },
                subtitle = {
                    Text(
                        text = stringResource(R.string.allowed_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            // Com a lista vazia, o botão fica no meio da tela.
            if (!entries.isNullOrEmpty()) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.allowed_add)) },
                    icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.allowed_add)) },
                    onClick = ::add,
                    expanded = atTop,
                )
            }
        },
        snackbarHost = { UndoSnackbarHost(undo) },
    ) { innerPadding ->
        val loaded = entries
        when {
            loaded == null -> LoadingList(Modifier.padding(innerPadding).padding(16.dp))
            loaded.isEmpty() -> EmptyAllowed(onAdd = ::add, modifier = Modifier.padding(innerPadding))
            else -> AllowedList(
                entries = loaded,
                state = list,
                contentPadding = innerPadding,
                onEdit = { editingId = it.id },
                onRemove = ::remove,
            )
        }
    }

    // Espera a leitura, para a edição não abrir em branco ao girar a tela.
    val id = editingId
    if (id != null && entries != null) {
        AllowedEntrySheet(
            entry = entries?.find { it.id == id },
            onSave = { entry ->
                if (entry.id == NEW_ENTRY) dao.insert(entry) != -1L else dao.update(entry) > 0
            },
            onRemove = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                remove(it)
            },
            onDismiss = { editingId = null },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyAllowed(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyState(
            title = stringResource(R.string.allowed_empty),
            description = stringResource(R.string.allowed_empty_description),
            mood = Mood.Awake,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            Button(
                onClick = onAdd,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                Icon(painterResource(R.drawable.ic_add), null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.allowed_add), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun AllowedList(
    entries: List<AllowedEntry>,
    state: LazyListState,
    contentPadding: PaddingValues,
    onEdit: (AllowedEntry) -> Unit,
    onRemove: (AllowedEntry) -> Unit,
) {
    // O espaço no fim impede que o botão de adicionar cubra o último item.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        state = state,
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
    ) {
        itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
            AllowedItem(
                entry = entry,
                index = index,
                count = entries.size,
                onEdit = { onEdit(entry) },
                onRemove = { onRemove(entry) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/** Toque para editar, deslize para remover. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AllowedItem(
    entry: AllowedEntry,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val swipe = rememberSwipeToDismissBoxState()
    val willRemove = swipe.targetValue != SwipeToDismissBoxValue.Settled
    var wasRemoving by remember { mutableStateOf(false) }
    LaunchedEffect(willRemove) {
        if (willRemove != wasRemoving) {
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        }
        wasRemoving = willRemove
    }

    val removeLabel = stringResource(R.string.allowed_remove, entry.label)
    SwipeToDismissBox(
        state = swipe,
        modifier = modifier.listItemSpacing(index, count),
        enableDismissFromStartToEnd = false,
        backgroundContent = { SwipeBackground(willRemove) },
        onDismiss = { onRemove() },
    ) {
        val pattern = AllowedPattern.fromStored(entry.pattern)
        val number = formatNumber(entry.pattern)
        val detail = if (pattern.isPrefix) stringResource(R.string.allowed_prefix, number) else number
        SegmentedListItem(
            onClick = onEdit,
            shapes = ListItemDefaults.segmentedShapes(index, count),
            colors = listItemColors(),
            leadingContent = { AllowedAvatar(pattern, entry.nickname) },
            supportingContent = entry.nickname?.let { { Text(detail) } },
            modifier = Modifier.semantics {
                customActions = listOf(
                    CustomAccessibilityAction(removeLabel) {
                        onRemove()
                        true
                    },
                )
            },
        ) {
            Text(
                text = entry.nickname ?: detail,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A cor se intensifica quando soltar já remove. */
@Composable
private fun SwipeBackground(willRemove: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = if (willRemove) colors.error else colors.errorContainer,
        contentColor = if (willRemove) colors.onError else colors.onErrorContainer,
        shape = RoundedCornerShape(16.dp),
    ) {
        Box(Modifier.padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) {
            Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(24.dp))
        }
    }
}

/** Avatar de um liberado. [pattern] é nulo enquanto o número digitado não for válido. */
@Composable
fun AllowedAvatar(pattern: AllowedPattern?, nickname: String?, modifier: Modifier = Modifier) {
    Avatar(
        seed = pattern?.value.orEmpty(),
        label = when {
            nickname != null -> initial(nickname)
            pattern == null -> "?"
            pattern.isPrefix -> "*"
            else -> areaCode(pattern.value)
        },
        modifier = modifier,
    )
}

/** Primeira letra, sem cortar ao meio emojis e letras acentuadas. */
private fun initial(nickname: String): String =
    Regex("""\X""").find(nickname)?.value.orEmpty().uppercase()

private val AllowedEntry.label: String get() = nickname ?: formatNumber(pattern)
