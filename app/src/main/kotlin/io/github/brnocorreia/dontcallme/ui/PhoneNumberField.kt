package io.github.brnocorreia.dontcallme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.cleanNumberInput
import io.github.brnocorreia.dontcallme.numberSeparators

private const val NUMBER_EXAMPLE = "(11) 90000-0000"

/** Guarda só o que importa: dígitos, `+` e `*`. */
private val CleanNumber = InputTransformation {
    val typed = asCharSequence().toString()
    val clean = cleanNumberInput(typed)
    if (clean != typed) replace(0, length, clean)
}

/** A pontuação só aparece; não entra no texto. */
private val PunctuateNumber = OutputTransformation {
    numberSeparators(asCharSequence().toString()).asReversed().forEach { (index, separator) ->
        insert(index, separator)
    }
}

/** Número ou prefixo. O +55 é fixo, mas sai de cena se o número começar com o código de outro país. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhoneNumberField(
    state: TextFieldState,
    valid: Boolean,
    supportingText: String,
    error: String?,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    SheetTextField(
        state = state,
        label = stringResource(R.string.allowed_number),
        placeholder = NUMBER_EXAMPLE,
        modifier = modifier,
        fieldModifier = fieldModifier,
        textStyle = MaterialTheme.typography.titleLarge,
        supportingText = supportingText,
        error = error,
        inputTransformation = CleanNumber,
        outputTransformation = PunctuateNumber,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next,
        ),
        leading = {
            AnimatedVisibility(
                visible = !state.text.startsWith('+'),
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                BrazilCode(Modifier.padding(end = 6.dp))
            }
        },
        trailing = {
            AnimatedVisibility(
                visible = valid && error == null,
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
    )
}

/** Só visual: o +55 nunca faz parte do número guardado. */
@Composable
private fun BrazilCode(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .background(colors.secondaryContainer, RoundedCornerShape(12.dp))
            .heightIn(min = 44.dp)
            .padding(horizontal = 10.dp)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.flag_brazil),
            contentDescription = null,
            modifier = Modifier
                .size(width = 28.dp, height = 20.dp)
                .clip(RoundedCornerShape(5.dp)),
        )
        Text(
            text = "+55",
            color = colors.onSecondaryContainer,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
