package io.github.brnocorreia.dontcallme.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Dorme enquanto o app bloqueia, acorda na pausa e fora do horário, e se assusta sem proteção. */
enum class Mood { Asleep, Awake, Alarmed }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val Mood.body: RoundedPolygon
    get() = when (this) {
        Mood.Asleep -> MaterialShapes.Cookie12Sided
        Mood.Awake -> MaterialShapes.Sunny
        Mood.Alarmed -> MaterialShapes.SoftBurst
    }

private const val WAVE_COUNT = 3

/**
 * Personagem do app. Só decora: o estado precisa estar também em texto.
 *
 * Com [waveColor], desenha as ondas de som em volta do corpo: o mascote dormindo as absorve e o
 * assustado as espalha.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Mascot(
    mood: Mood,
    bodyColor: Color,
    inkColor: Color,
    modifier: Modifier = Modifier,
    waveColor: Color? = null,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var from by remember { mutableStateOf(mood) }
    var to by remember { mutableStateOf(mood) }
    val morphProgress = remember { Animatable(1f) }
    val morph = remember(from, to) { Morph(from.body, to.body) }
    val bodyPath = remember { Path() }
    LaunchedEffect(mood) {
        if (mood == to) return@LaunchedEffect
        from = to
        to = mood
        morphProgress.snapTo(0f)
        morphProgress.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }

    val openness by animateFloatAsState(if (mood == Mood.Asleep) 0f else 1f, label = "olhos")
    val alarm by animateFloatAsState(if (mood == Mood.Alarmed) 1f else 0f, label = "susto")
    val sleep by animateFloatAsState(if (mood == Mood.Asleep) 1f else 0f, label = "sono")

    val blink = remember { Animatable(1f) }
    LaunchedEffect(mood) {
        blink.snapTo(1f)
        while (mood != Mood.Asleep) {
            delay(Random.nextLong(1_800, 4_200))
            blink.animateTo(0f, tween(80))
            blink.animateTo(1f, tween(120))
        }
    }

    // Lidos só ao desenhar, para as animações contínuas não recomporem a tela.
    val loop = rememberInfiniteTransition(label = "mascote")
    val breath = loop.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2_600), RepeatMode.Reverse), label = "respiração",
    )
    val turn = loop.animateFloat(
        0f, 360f, infiniteRepeatable(tween(48_000, easing = LinearEasing)), label = "giro",
    )
    val wave = loop.animateFloat(
        0f, 1f, infiniteRepeatable(tween(4_200, easing = LinearEasing)), label = "ondas",
    )
    val shake = loop.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(90, easing = LinearEasing), RepeatMode.Reverse), label = "tremor",
    )

    // Ao toque, o mascote se encolhe e, se estiver dormindo, abre um olho.
    val squash = remember { Animatable(0f) }
    val peek = remember { Animatable(0f) }
    val poke = Modifier.pointerInput(Unit) {
        detectTapGestures {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            scope.launch {
                squash.snapTo(1f)
                squash.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMediumLow))
            }
            scope.launch {
                peek.animateTo(1f, tween(140))
                delay(700)
                peek.animateTo(0f, tween(260))
            }
        }
    }

    Canvas(modifier.then(poke)) {
        val radius = size.minDimension * if (waveColor == null) 0.47f else 0.33f
        bodyPath.rewind()
        morph.toPath(morphProgress.value, bodyPath)

        if (waveColor != null) {
            repeat(WAVE_COUNT) { index ->
                val phase = (wave.value + index / WAVE_COUNT.toFloat()) % 1f
                val inward = sin(phase * PI).toFloat() * 0.45f * sleep
                val outward = (1f - phase) * 0.7f * alarm
                drawBody(
                    path = bodyPath,
                    radius = radius * (1f + 0.55f * if (sleep > alarm) 1f - phase else phase),
                    angle = turn.value,
                    color = waveColor.copy(alpha = (inward + outward).coerceIn(0f, 1f)),
                    stroke = radius * 0.035f,
                )
            }
        }

        val breathing = 1f + 0.035f * breath.value
        val squeeze = 0.16f * squash.value
        translate(left = shake.value * alarm * radius * 0.02f) {
            scale(scaleX = breathing + squeeze, scaleY = breathing - squeeze) {
                drawBody(bodyPath, radius, turn.value, bodyColor)
                drawFace(
                    radius = radius,
                    color = inkColor,
                    leftEye = openness * blink.value,
                    rightEye = maxOf(openness * blink.value, peek.value * sleep),
                    alarm = alarm,
                )
            }
        }
        if (sleep > 0f) drawSnore(radius, waveColor ?: inkColor, wave.value, sleep)
    }
}

/** [path] ocupa um quadrado de lado 1, como as formas do Material. */
fun DrawScope.drawBody(
    path: Path,
    radius: Float,
    angle: Float,
    color: Color,
    stroke: Float? = null,
) {
    val side = radius * 2
    rotate(angle) {
        translate(center.x - radius, center.y - radius) {
            scale(side, side, pivot = Offset.Zero) {
                if (stroke == null) {
                    drawPath(path, color)
                } else {
                    drawPath(path, color, style = Stroke(stroke / side))
                }
            }
        }
    }
}

/** Em tamanhos pequenos, [line] precisa ser mais grosso que o proporcional. */
fun DrawScope.drawFace(
    radius: Float,
    color: Color,
    leftEye: Float,
    rightEye: Float,
    alarm: Float,
    line: Float = radius * 0.085f,
) {
    val stroke = Stroke(line, cap = StrokeCap.Round)
    val eyeX = radius * 0.33f
    val eyeY = center.y - radius * 0.1f
    drawEye(Offset(center.x - eyeX, eyeY), radius, leftEye, alarm, color, stroke)
    drawEye(Offset(center.x + eyeX, eyeY), radius, rightEye, alarm, color, stroke)

    val mouth = Offset(center.x, center.y + radius * 0.27f)
    if (alarm > 0.5f) {
        val height = radius * 0.3f * alarm
        val width = radius * 0.22f
        drawOval(color, Offset(mouth.x - width / 2, mouth.y - height / 2), Size(width, height))
    } else {
        val width = radius * 0.28f
        drawArc(
            color = color,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(mouth.x - width / 2, mouth.y - radius * 0.12f),
            size = Size(width, radius * 0.2f),
            style = stroke,
        )
    }
}

private fun DrawScope.drawEye(
    eye: Offset,
    radius: Float,
    openness: Float,
    alarm: Float,
    color: Color,
    line: Stroke,
) {
    if (openness < 0.25f) {
        val width = radius * 0.3f
        drawArc(
            color = color,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(eye.x - width / 2, eye.y - radius * 0.12f),
            size = Size(width, radius * 0.22f),
            style = line,
        )
        return
    }
    val width = radius * (0.19f + 0.05f * alarm)
    val height = radius * (0.29f + 0.06f * alarm) * openness
    drawOval(color, Offset(eye.x - width / 2, eye.y - height / 2), Size(width, height))
}

/** Dois "z" que sobem e somem. */
private fun DrawScope.drawSnore(radius: Float, color: Color, time: Float, strength: Float) {
    repeat(2) { index ->
        val phase = (time + index * 0.5f) % 1f
        val side = radius * (0.12f + 0.12f * phase)
        val left = center.x + radius * (0.72f + 0.3f * phase)
        val top = center.y - radius * (0.75f + 0.5f * phase)
        val letter = Path().apply {
            moveTo(left, top)
            lineTo(left + side, top)
            lineTo(left, top + side)
            lineTo(left + side, top + side)
        }
        drawPath(
            path = letter,
            color = color.copy(alpha = sin(phase * PI).toFloat() * strength),
            style = Stroke(radius * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
