package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.AllowedPattern.ParseResult
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.data.AllowedEntry
import kotlinx.coroutines.launch

/** Adiciona ou, se [entry] não for nulo, edita. [onSave] devolve falso se o número já estiver na lista. */
@Composable
fun AllowedEntryDialog(
    entry: AllowedEntry?,
    onSave: suspend (AllowedEntry) -> Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var number by rememberSaveable { mutableStateOf(entry?.pattern.orEmpty()) }
    var nickname by rememberSaveable { mutableStateOf(entry?.nickname.orEmpty()) }
    var error by remember { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        when (val result = AllowedPattern.parse(number)) {
            is ParseResult.Invalid -> error = result.error.message
            is ParseResult.Valid -> {
                saving = true
                scope.launch {
                    val saved = onSave(
                        AllowedEntry(
                            id = entry?.id ?: 0,
                            pattern = result.pattern.value,
                            nickname = nickname.trim().ifEmpty { null },
                        ),
                    )
                    saving = false
                    if (saved) onDismiss() else error = R.string.allowed_error_duplicate
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (entry == null) R.string.allowed_add else R.string.allowed_edit))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = number,
                    onValueChange = {
                        number = it
                        error = null
                    },
                    label = { Text(stringResource(R.string.allowed_number)) },
                    supportingText = { Text(stringResource(error ?: R.string.allowed_number_hint)) },
                    isError = error != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next,
                    ),
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text(stringResource(R.string.allowed_nickname)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::save, enabled = !saving) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@get:StringRes
private val AllowedPattern.Error.message: Int
    get() = when (this) {
        AllowedPattern.Error.Empty -> R.string.allowed_error_empty
        AllowedPattern.Error.InvalidCharacters -> R.string.allowed_error_characters
        AllowedPattern.Error.EmptyPrefix -> R.string.allowed_error_prefix_empty
        AllowedPattern.Error.MissingAreaCode -> R.string.allowed_error_area_code
        AllowedPattern.Error.MissingCountryCode -> R.string.allowed_error_country_code
        AllowedPattern.Error.InvalidNumber -> R.string.allowed_error_invalid
    }
