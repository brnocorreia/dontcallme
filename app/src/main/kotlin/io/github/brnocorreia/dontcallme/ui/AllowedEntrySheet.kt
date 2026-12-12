package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.AllowedPattern.ParseResult
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.data.AllowedEntry
import io.github.brnocorreia.dontcallme.formatNumber
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Adiciona ou, se [entry] não for nulo, edita e remove.
 *
 * [onSave] devolve falso se o número já estiver na lista.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AllowedEntrySheet(
    entry: AllowedEntry?,
    onSave: suspend (AllowedEntry) -> Boolean,
    onRemove: (AllowedEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val number = rememberTextFieldState(entry?.pattern.orEmpty())
    val nickname = rememberTextFieldState(entry?.nickname.orEmpty())
    val typed = number.text.toString()
    // O erro vale só para o número que o causou.
    var error by remember(typed) { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val parsed = remember(typed) { AllowedPattern.parse(typed) }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion {
            onDismiss()
            then()
        }
    }

    fun fail(@StringRes message: Int) {
        error = message
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        scope.launch {
            shake.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    -10f at 60
                    9f at 130
                    -6f at 200
                    4f at 270
                },
            )
        }
    }

    fun save() {
        if (saving) return
        when (parsed) {
            is ParseResult.Invalid -> fail(parsed.error.message)
            is ParseResult.Valid -> {
                saving = true
                scope.launch {
                    val saved = onSave(
                        AllowedEntry(
                            id = entry?.id ?: 0,
                            pattern = parsed.pattern.value,
                            nickname = nickname.text.trim().toString().ifEmpty { null },
                        ),
                    )
                    if (saved) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        close()
                    } else {
                        saving = false
                        fail(R.string.allowed_error_duplicate)
                    }
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        val numberFocus = remember { FocusRequester() }
        if (entry == null) LaunchedEffect(Unit) { numberFocus.requestFocus() }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(if (entry == null) R.string.allowed_add else R.string.allowed_edit),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            PhoneNumberField(
                state = number,
                valid = parsed is ParseResult.Valid,
                supportingText = preview(parsed),
                error = error?.let { stringResource(it) },
                fieldModifier = Modifier
                    .offset { IntOffset(shake.value.dp.toPx().roundToInt(), 0) }
                    .focusRequester(numberFocus),
            )
            SheetTextField(
                state = nickname,
                label = stringResource(R.string.allowed_nickname),
                placeholder = stringResource(R.string.allowed_nickname_example),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = { save() },
                leading = {
                    AllowedAvatar(
                        pattern = (parsed as? ParseResult.Valid)?.pattern,
                        nickname = nickname.text.trim().toString().ifEmpty { null },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                },
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (entry != null) {
                    TextButton(
                        onClick = { close(then = { onRemove(entry) }) },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.remove), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Button(
                    onClick = ::save,
                    enabled = !saving,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** Como o app entendeu o que foi digitado, ou a instrução enquanto não dá para entender. */
@Composable
private fun preview(parsed: ParseResult): String = when (parsed) {
    is ParseResult.Invalid -> stringResource(R.string.allowed_number_hint)
    is ParseResult.Valid -> stringResource(
        if (parsed.pattern.isPrefix) R.string.allowed_preview_prefix else R.string.allowed_preview_number,
        formatNumber(parsed.pattern.value),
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
