package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import io.github.brnocorreia.dontcallme.R
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

/** Abas, na ordem da barra e da animação de troca. [body] é a forma do ícone e do destaque. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
enum class Screen(@StringRes val title: Int, val body: RoundedPolygon) {
    Home(R.string.home_title, MaterialShapes.Cookie12Sided),
    History(R.string.history_tab, MaterialShapes.Circle),
    Allowed(R.string.allowed_title, MaterialShapes.Clover4Leaf),
    Settings(R.string.settings_title, MaterialShapes.Sunny),
}

private class BarColors(val highlight: Color, val ink: Color)

/** As cores do mascote, para o estado da proteção ser visto de qualquer aba. */
private fun barColors(mood: Mood): BarColors = when (mood) {
    Mood.Asleep -> BarColors(Color(0xFFB9F2A1), Color(0xFF0B2A1E))
    Mood.Awake -> BarColors(Color(0xFFFFC84F), Color(0xFF3A2900))
    Mood.Alarmed -> BarColors(Color(0xFFFF8A76), Color(0xFF3B0603))
}

private val BarContent = Color(0xFFD5E8DA)
private val BarShape = RoundedCornerShape(28.dp)
private val IconSlot = 32.dp
private val ItemTop = 8.dp
private val Lift = 7.dp
private val HighlightRadius = 24.dp
private val HighlightRim = 4.dp
private val IconRadius = 13.dp
private val FadeHeight = 16.dp

/**
 * Barra flutuante. O corpo do mascote é o destaque: ele rola de uma aba a outra, muda de forma no
 * caminho e acende os ícones por onde passa.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NavigationBar(
    current: Screen,
    mood: Mood,
    onSelect: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = barColors(mood)
    val highlight by animateColorAsState(colors.highlight, label = "destaque")
    val ink by animateColorAsState(colors.ink, label = "traço")
    val container = if (isSystemInDarkTheme()) Color(0xFF1B3D2F) else Color(0xFF123F30)
    val background = MaterialTheme.colorScheme.background
    // Deitado, o topo do Início chega até a barra, e o esfumado mancharia a cor dele.
    val window = LocalWindowInfo.current.containerSize
    val fadeHeight = if (window.height > window.width) FadeHeight else 0.dp

    // Toda a animação sai daqui, então trocar de aba no meio do caminho não dá salto.
    val position = remember { Animatable(current.ordinal.toFloat()) }
    LaunchedEffect(current) {
        position.animateTo(current.ordinal.toFloat(), spring(dampingRatio = 0.68f, stiffness = 320f))
    }
    val morphs = remember { Screen.entries.zipWithNext { from, to -> Morph(from.body, to.body) } }
    val bodyPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            // A lista some aos poucos, em vez de ser cortada em linha reta.
            .drawBehind {
                val fade = fadeHeight.toPx()
                if (fade > 0f) {
                    translate(top = -fade) {
                        drawRect(
                            Brush.verticalGradient(listOf(background.copy(alpha = 0f), background), endY = fade),
                            size = Size(size.width, fade),
                        )
                    }
                }
                drawRect(background)
            }
            .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                // Sem cortar, para o destaque passar da borda.
                .shadow(4.dp, BarShape, clip = false)
                .background(container, BarShape)
                .drawBehind {
                    drawHighlight(morphs, bodyPath, position.value, position.velocity, highlight, container)
                }
                .selectableGroup(),
        ) {
            Screen.entries.forEach { screen ->
                NavigationItem(
                    screen = screen,
                    selected = screen == current,
                    mood = mood,
                    distance = { position.value - screen.ordinal },
                    highlight = highlight,
                    ink = ink,
                    onClick = { onSelect(screen) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun DrawScope.drawHighlight(
    morphs: List<Morph>,
    path: Path,
    position: Float,
    velocity: Float,
    color: Color,
    rim: Color,
) {
    val index = floor(position).toInt().coerceIn(morphs.indices)
    path.rewind()
    morphs[index].toPath(position - index, path)

    val itemWidth = size.width / Screen.entries.size
    val x = itemWidth * (position + 0.5f)
    val y = (ItemTop + IconSlot / 2 - Lift).toPx()
    // Na corrida, estica para os lados.
    val stretch = (abs(velocity) * 0.018f).coerceAtMost(0.22f)
    translate(x - center.x, y - center.y) {
        scale(1f + stretch, 1f - stretch) {
            // Um quarto de volta por aba: todas as formas voltam à posição original.
            val angle = position * 90f
            // A barra cresce em volta do destaque, para ele não se perder no fundo claro.
            drawBody(path, (HighlightRadius + HighlightRim).toPx(), angle, rim)
            drawBody(path, HighlightRadius.toPx(), angle, color)
        }
    }
}

/** [distance] é a distância até o destaque, em abas. Lida só ao desenhar. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NavigationItem(
    screen: Screen,
    selected: Boolean,
    mood: Mood,
    distance: () -> Float,
    highlight: Color,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Cada ícone tem um gesto próprio ao ser escolhido.
    val gesture = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            gesture.snapTo(0f)
            gesture.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        } else {
            gesture.snapTo(1f)
        }
    }
    val awake by animateFloatAsState(if (mood == Mood.Asleep) 0f else 1f, label = "olhos")
    val alarm by animateFloatAsState(if (mood == Mood.Alarmed) 1f else 0f, label = "susto")
    val outline = remember(screen) { Morph(screen.body, screen.body).toPath(0f) }
    val trim = remember { Path() }
    var itemWidth by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .onSizeChanged { itemWidth = it.width }
            .clip(BarShape)
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = ripple(color = highlight),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(top = ItemTop, bottom = 10.dp, start = 2.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(IconSlot)) {
            val away = distance()
            val amount = (1f - abs(away)).coerceIn(0f, 1f)
            val radius = IconRadius.toPx() * (1f + 0.6f * amount)
            val color = lerp(BarContent, ink, amount)
            // De perto, o desenho anda junto com o destaque.
            val follow = away * itemWidth * amount * amount
            translate(left = follow, top = -Lift.toPx() * amount) {
                if (amount < 1f) {
                    drawBody(
                        path = outline,
                        radius = radius,
                        angle = 0f,
                        color = BarContent.copy(alpha = 1f - amount),
                        stroke = 1.75.dp.toPx(),
                    )
                }
                when (screen) {
                    Screen.Home -> {
                        // Dormindo, espia quem chegou e volta a dormir.
                        val peek = sin(gesture.value * Math.PI).toFloat()
                        val eyes = maxOf(awake, peek)
                        drawFace(radius, color, eyes, eyes, alarm, line = radius * 0.135f)
                    }
                    Screen.History -> drawClockHands(radius, color, gesture.value)
                    Screen.Allowed -> drawCheck(radius, color, gesture.value, trim)
                    Screen.Settings -> drawGearHole(radius, color, gesture.value)
                }
            }
        }
        // Com a fonte do sistema muito grande, o nome não cabe inteiro.
        Text(
            text = stringResource(screen.title),
            color = if (selected) highlight else BarContent,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

/** O ponteiro dos minutos dá uma volta para trás, como quem procura no passado. */
private fun DrawScope.drawClockHands(radius: Float, color: Color, gesture: Float) {
    val width = radius * 0.155f
    rotate(-360f * gesture) {
        drawLine(color, center, center - Offset(0f, radius * 0.56f), width, StrokeCap.Round)
    }
    rotate(120f - 30f * gesture + 30f) {
        drawLine(color, center, center - Offset(0f, radius * 0.4f), width, StrokeCap.Round)
    }
}

/** O sinal é riscado de uma vez. */
private fun DrawScope.drawCheck(radius: Float, color: Color, gesture: Float, trim: Path) {
    val check = Path().apply {
        moveTo(center.x - radius * 0.38f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.1f, center.y + radius * 0.3f)
        lineTo(center.x + radius * 0.4f, center.y - radius * 0.26f)
    }
    val measure = PathMeasure().apply { setPath(check, forceClosed = false) }
    trim.rewind()
    measure.getSegment(0f, measure.length * gesture, trim)
    drawPath(
        path = trim,
        color = color,
        style = Stroke(radius * 0.17f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** O furo da engrenagem, que aperta e solta. */
private fun DrawScope.drawGearHole(radius: Float, color: Color, gesture: Float) {
    val squeeze = 1f - 0.45f * sin(gesture * Math.PI).toFloat()
    drawCircle(color, radius * 0.34f * squeeze, style = Stroke(radius * 0.155f))
}
