package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
    var number by rememberSaveable { mutableStateOf(entry?.pattern.orEmpty()) }
    var nickname by rememberSaveable { mutableStateOf(entry?.nickname.orEmpty()) }
    var error by remember { mutableStateOf<Int?>(null) }
    var saving by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val parsed = remember(number) { AllowedPattern.parse(number) }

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
                            nickname = nickname.trim().ifEmpty { null },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(if (entry == null) R.string.allowed_add else R.string.allowed_edit),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            OutlinedTextField(
                value = number,
                onValueChange = {
                    number = it
                    error = null
                },
                label = { Text(stringResource(R.string.allowed_number)) },
                supportingText = {
                    Text(error?.let { stringResource(it) } ?: preview(parsed))
                },
                trailingIcon = {
                    AnimatedVisibility(
                        visible = parsed is ParseResult.Valid && error == null,
                        enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit = scaleOut(),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                isError = error != null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shake.value.dp.toPx().roundToInt(), 0) }
                    .focusRequester(numberFocus),
            )
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text(stringResource(R.string.allowed_nickname)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.fillMaxWidth(),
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
