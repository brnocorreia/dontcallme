package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.brnocorreia.dontcallme.R

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B5E45),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC6F0CF),
    onPrimaryContainer = Color(0xFF06281A),
    inversePrimary = Color(0xFF9BDDAF),
    secondary = Color(0xFF4A6355),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E8D8),
    onSecondaryContainer = Color(0xFF0E2017),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDF9B),
    onTertiaryContainer = Color(0xFF271900),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410001),
    background = Color(0xFFF3F7F1),
    onBackground = Color(0xFF151D18),
    surface = Color(0xFFF3F7F1),
    onSurface = Color(0xFF151D18),
    surfaceVariant = Color(0xFFDCE5DC),
    onSurfaceVariant = Color(0xFF46524A),
    surfaceTint = Color(0xFF1B5E45),
    surfaceBright = Color(0xFFFDFFFB),
    surfaceDim = Color(0xFFD4DCD3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF3EB),
    surfaceContainer = Color(0xFFE7EEE5),
    surfaceContainerHigh = Color(0xFFE0E8DF),
    surfaceContainerHighest = Color(0xFFDAE3D9),
    inverseSurface = Color(0xFF2A332D),
    inverseOnSurface = Color(0xFFEBF2EA),
    outline = Color(0xFF6C786F),
    outlineVariant = Color(0xFFC2CDC4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9BDDAF),
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF1A4F38),
    onPrimaryContainer = Color(0xFFC6F0CF),
    inversePrimary = Color(0xFF1B5E45),
    secondary = Color(0xFFB4CCBB),
    onSecondary = Color(0xFF20352A),
    secondaryContainer = Color(0xFF324B3D),
    onSecondaryContainer = Color(0xFFD3E8D8),
    tertiary = Color(0xFFF2C04E),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF574200),
    onTertiaryContainer = Color(0xFFFFDF9B),
    error = Color(0xFFFFB4A8),
    onError = Color(0xFF690003),
    errorContainer = Color(0xFF7D1D14),
    onErrorContainer = Color(0xFFFFDAD4),
    background = Color(0xFF0D1410),
    onBackground = Color(0xFFDDE5DC),
    surface = Color(0xFF0D1410),
    onSurface = Color(0xFFDDE5DC),
    surfaceVariant = Color(0xFF3E4A42),
    onSurfaceVariant = Color(0xFFB9C5BB),
    surfaceTint = Color(0xFF9BDDAF),
    surfaceBright = Color(0xFF333C35),
    surfaceDim = Color(0xFF0D1410),
    surfaceContainerLowest = Color(0xFF080F0B),
    surfaceContainerLow = Color(0xFF151D18),
    surfaceContainer = Color(0xFF1A221D),
    surfaceContainerHigh = Color(0xFF242D27),
    surfaceContainerHighest = Color(0xFF2F3832),
    inverseSurface = Color(0xFFDDE5DC),
    inverseOnSurface = Color(0xFF2A332D),
    outline = Color(0xFF849087),
    outlineVariant = Color(0xFF3E4A42),
)

/** Embutida no APK, porque o app não acessa a internet (ADR 0005). */
@OptIn(ExperimentalTextApi::class)
private val Bricolage = FontFamily(
    listOf(FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map { weight ->
        Font(
            resId = R.font.bricolage_grotesque,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)

/** Só os textos grandes ficam mais juntos; nos pequenos, isso atrapalha a leitura. */
private fun TextStyle.branded(weight: FontWeight) = copy(
    fontFamily = Bricolage,
    fontWeight = weight,
    letterSpacing = if (fontSize.value >= 24) (-0.01 * fontSize.value).sp else 0.sp,
)

/** Títulos na fonte da marca; textos e botões na do sistema. */
private val AppTypography = Typography().run {
    copy(
        displayMedium = displayMedium.branded(FontWeight.ExtraBold),
        displaySmall = displaySmall.branded(FontWeight.ExtraBold),
        headlineLarge = headlineLarge.branded(FontWeight.ExtraBold),
        headlineMedium = headlineMedium.branded(FontWeight.ExtraBold),
        headlineSmall = headlineSmall.branded(FontWeight.Bold),
        titleLarge = titleLarge.branded(FontWeight.Bold),
        titleMedium = titleMedium.branded(FontWeight.Bold),
        // O espaçamento padrão é largo demais ao lado dos títulos.
        bodyLarge = bodyLarge.copy(letterSpacing = 0.1.sp),
        bodyMedium = bodyMedium.copy(letterSpacing = 0.1.sp),
    )
}

/** Claro ou escuro, com as cores do app. A escolha feita em Configurações já chega como a do sistema. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DontCallMeTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography,
        content = content,
    )
}
