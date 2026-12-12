package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.data.AllowedEntry
import io.github.brnocorreia.dontcallme.data.AppDatabase
import kotlinx.coroutines.launch

private const val NEW_ENTRY = 0L

@Composable
fun AllowedScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember(context) { AppDatabase.get(context).allowedDao() }
    val scope = rememberCoroutineScope()
    val entries by remember(dao) { dao.observeAll() }.collectAsStateWithLifecycle(null)

    // Guardados por id, para os diálogos continuarem abertos ao girar a tela.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removingId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Nulo enquanto o banco é lido, para não piscar a mensagem de lista vazia.
    val loaded = entries ?: return

    Box(modifier.fillMaxSize()) {
        if (loaded.isEmpty()) {
            EmptyState(stringResource(R.string.allowed_empty))
        } else {
            AllowedList(
                entries = loaded,
                onEdit = { editingId = it.id },
                onRemove = { removingId = it.id },
            )
        }
        FloatingActionButton(
            onClick = { editingId = NEW_ENTRY },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.allowed_add))
        }
    }

    editingId?.let { id ->
        AllowedEntryDialog(
            entry = loaded.find { it.id == id },
            onSave = { entry ->
                if (entry.id == NEW_ENTRY) dao.insert(entry) != -1L else dao.update(entry) > 0
            },
            onDismiss = { editingId = null },
        )
    }

    loaded.find { it.id == removingId }?.let { entry ->
        RemoveDialog(
            entry = entry,
            onConfirm = {
                removingId = null
                scope.launch { dao.delete(entry) }
            },
            onDismiss = { removingId = null },
        )
    }
}

@Composable
private fun AllowedList(
    entries: List<AllowedEntry>,
    onEdit: (AllowedEntry) -> Unit,
    onRemove: (AllowedEntry) -> Unit,
) {
    // O espaço no fim impede que o botão de adicionar cubra o último item.
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        items(entries, key = { it.id }) { entry ->
            ListItem(
                headlineContent = { Text(entry.label) },
                supportingContent = entry.nickname?.let { { Text(entry.pattern) } },
                trailingContent = {
                    IconButton(onClick = { onRemove(entry) }) {
                        Icon(
                            painterResource(R.drawable.ic_remove),
                            stringResource(R.string.allowed_remove, entry.label),
                        )
                    }
                },
                modifier = Modifier.clickable(
                    onClickLabel = stringResource(R.string.allowed_edit),
                    onClick = { onEdit(entry) },
                ),
            )
        }
    }
}

@Composable
private fun RemoveDialog(entry: AllowedEntry, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.allowed_remove_title)) },
        text = { Text(stringResource(R.string.allowed_remove_description, entry.label)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private val AllowedEntry.label: String get() = nickname ?: pattern
