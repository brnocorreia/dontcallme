package io.github.brnocorreia.dontcallme.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.brnocorreia.dontcallme.Blocking
import io.github.brnocorreia.dontcallme.PauseOption
import io.github.brnocorreia.dontcallme.R
import java.time.Instant
import kotlin.math.hypot
import kotlin.math.roundToInt

data class HeroColors(
    val container: Color,
    val content: Color,
    val mascot: Color,
    val ink: Color,
)

/** Uma cor por estado, para ele ser reconhecido de relance. */
@Composable
fun heroColors(mood: Mood): HeroColors {
    val dark = isSystemInDarkTheme()
    return when (mood) {
        Mood.Asleep -> HeroColors(
            container = if (dark) Color(0xFF113426) else Color(0xFF123F30),
            content = Color(0xFFE9F7EC),
            mascot = Color(0xFFB9F2A1),
            ink = Color(0xFF0B2A1E),
        )
        Mood.Awake -> if (dark) {
            HeroColors(Color(0xFF453200), Color(0xFFFFECC4), Color(0xFFFFC84F), Color(0xFF3A2900))
        } else {
            HeroColors(Color(0xFFFFC84F), Color(0xFF2E2000), Color(0xFFFFF6DE), Color(0xFF3A2900))
        }
        Mood.Alarmed -> if (dark) {
            HeroColors(Color(0xFF571811), Color(0xFFFFE2DC), Color(0xFFFF8A76), Color(0xFF3B0603))
        } else {
            HeroColors(Color(0xFFFF7D69), Color(0xFF370502), Color(0xFFFFE6E0), Color(0xFF3B0603))
        }
    }
}

private val MascotSize = 168.dp
private val CompactMascotSize = 72.dp
private val CompactHeight = 72.dp
private val SidePadding = 24.dp
private val BottomPadding = 28.dp
private const val COMPACT_TITLE_SCALE = 0.62f

/** Posição do mascote e do título entre o topo aberto e o minimizado. */
private class HeroGeometry(density: Density, val statusBar: Int) {
    val mascotSize = with(density) { MascotSize.toPx() }
    private val compactMascotScale = CompactMascotSize / MascotSize
    val compactHeight = statusBar + with(density) { CompactHeight.roundToPx() }
    val sidePadding = with(density) { SidePadding.roundToPx() }
    val bottomPadding = with(density) { BottomPadding.roundToPx() }
    val gap = with(density) { 8.dp.roundToPx() }

    val titleTop = statusBar + mascotSize.roundToInt() + gap
    val compactCenterY = statusBar + (compactHeight - statusBar) / 2f
    private val compactMascotSide = mascotSize * compactMascotScale

    /** O mascote chega antes ao canto, para não passar por cima do título. */
    private fun mascotProgress(progress: Float) = (progress * 1.35f).coerceAtMost(1f)

    fun mascotScale(progress: Float): Float = lerp(1f, compactMascotScale, mascotProgress(progress))

    fun mascotCenter(width: Int, progress: Float): Offset = lerp(
        Offset(width / 2f, statusBar + mascotSize / 2),
        Offset(gap + compactMascotSide / 2, compactCenterY),
        mascotProgress(progress),
    )

    fun titleCenter(width: Int, title: Size, progress: Float): Offset = lerp(
        Offset(width / 2f, titleTop + title.height / 2),
        Offset(gap * 2 + compactMascotSide + title.width * COMPACT_TITLE_SCALE / 2, compactCenterY),
        progress,
    )
}

/**
 * Topo do Início: estado da proteção e o que dá para fazer com ele. Minimiza conforme [state].
 *
 * Ao mudar de estado, o novo se abre em um círculo a partir do mascote, por cima do antigo. Os dois
 * ficam parados no lugar, sem cores intermediárias. Ativo e pausado têm a mesma altura.
 */
@Composable
fun StatusHero(
    mood: Mood,
    state: HeroState,
    blocking: Blocking,
    showDefaultApps: Boolean,
    onActivate: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onPause: (PauseOption) -> Unit,
    onCustomPause: () -> Unit,
    onEndPause: () -> Unit,
    onOpenRoutines: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var from by remember { mutableStateOf(mood) }
    var to by remember { mutableStateOf(mood) }
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(mood) {
        if (mood == to) return@LaunchedEffect
        from = to
        to = mood
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        from = mood
    }
    val changing = from != to

    // A pausa encerrada continua na tela até ser coberta.
    var shownOff by remember { mutableStateOf(blocking as? Blocking.Off ?: Blocking.OffHours(Instant.now())) }
    if (blocking is Blocking.Off) shownOff = blocking

    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    val geometry = remember(density, statusBar) { HeroGeometry(density, statusBar) }
    val colorSpec = tween<Color>(450)
    val bodyColor by animateColorAsState(heroColors(to).mascot, colorSpec, label = "corpo")
    val inkColor by animateColorAsState(heroColors(to).ink, colorSpec, label = "rosto")

    // Ativo e pausado sempre existem, para um saber a altura do outro.
    val moods = Mood.entries.filter { it != Mood.Alarmed || it == from || it == to }
    Layout(
        modifier = modifier
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            // Arrastar o próprio topo também o recolhe.
            .scrollable(rememberScrollableState { 0f }, Orientation.Vertical)
            // Um toque duplo em "Encerrar pausa" não pode cair no botão que aparece no lugar.
            .pointerInput(changing) {
                if (!changing) return@pointerInput
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            },
        content = {
            moods.forEach { layer ->
                key(layer) {
                    HeroLayer(layer, state, geometry, shownOff, Modifier.layoutId(layer)) {
                        val colors = heroColors(layer)
                        when (layer) {
                            Mood.Asleep -> PauseOptions(colors.content, onPause, onCustomPause)
                            Mood.Awake -> ResumeCountdown(shownOff, colors, onEndPause, onOpenRoutines)
                            Mood.Alarmed -> Activation(showDefaultApps, colors, onActivate, onOpenDefaultApps)
                        }
                    }
                }
            }
            Mascot(to, bodyColor, inkColor, Modifier.layoutId("mascot").size(MascotSize), waveColor = bodyColor)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val layers = moods.associateWith { id -> measurables.first { it.layoutId == id } }
        val natural = layers.mapValues { (_, layer) -> layer.maxIntrinsicHeight(width) }
        val calmHeight = maxOf(natural.getValue(Mood.Asleep), natural.getValue(Mood.Awake))
        fun heightOf(id: Mood) = if (id == Mood.Alarmed) natural.getValue(id) else calmHeight

        val expanded = lerp(heightOf(from), heightOf(to), reveal.value)
        state.range = (expanded - geometry.compactHeight).toFloat()
        val placeables = layers.mapValues { (id, layer) -> layer.measure(Constraints.fixed(width, heightOf(id))) }
        val mascot = measurables.first { it.layoutId == "mascot" }.measure(Constraints())

        val height = expanded - state.offset.roundToInt()
        layout(width, height) {
            val center = geometry.mascotCenter(width, state.progress)
            if (changing) {
                placeables.getValue(from).place(0, 0)
                val radius = reveal.value * hypot(maxOf(center.x, width - center.x), maxOf(center.y, height - center.y))
                placeables.getValue(to).placeWithLayer(0, 0) {
                    clip = true
                    shape = CircleAt(center, radius)
                }
            } else {
                placeables.getValue(to).place(0, 0)
            }
            mascot.placeWithLayer(
                x = (center.x - mascot.width / 2f).roundToInt(),
                y = (center.y - mascot.height / 2f).roundToInt(),
            ) {
                val scale = geometry.mascotScale(state.progress)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}

/** Um estado inteiro, com fundo e cores próprias. */
@Composable
private fun HeroLayer(
    mood: Mood,
    state: HeroState,
    geometry: HeroGeometry,
    off: Blocking.Off,
    modifier: Modifier,
    controls: @Composable () -> Unit,
) {
    val colors = heroColors(mood)
    val (title, description) = when (mood) {
        Mood.Asleep -> R.string.protection_active to R.string.protection_active_description
        Mood.Awake -> when (off) {
            is Blocking.OffHours -> R.string.off_hours to R.string.off_hours_description
            is Blocking.Paused -> R.string.protection_paused to
                if (off.pause.emergency) R.string.protection_paused_emergency else R.string.protection_paused_description
        }
        Mood.Alarmed -> R.string.protection_inactive to R.string.protection_inactive_description
    }
    Layout(
        // O fundo passa do fim para cobrir as trocas entre estados de alturas diferentes.
        modifier = modifier.drawBehind { drawRect(colors.container, size = size.copy(height = size.height * 2)) },
        content = {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.displaySmall,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            // Se um estado for mais baixo que o outro, a sobra fica entre o texto e os controles.
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.content.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) { controls() }
            }
            // Só com o topo minimizado.
            Text(
                text = off.resumesAt?.takeIf { mood == Mood.Awake }?.let { remainingTime(it) }.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.content,
                maxLines = 1,
            )
        },
        measurePolicy = remember(state, geometry) { HeroLayerPolicy(state, geometry) },
    )
}

private class HeroLayerPolicy(
    private val state: HeroState,
    private val geometry: HeroGeometry,
) : MeasurePolicy {
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
    ): Int = with(geometry) {
        val inner = width - sidePadding * 2
        titleTop + measurables.take(2).sumOf { it.maxIntrinsicHeight(inner) } + gap + bottomPadding
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val width = constraints.maxWidth
        val expanded = constraints.maxHeight
        val inner = width - geometry.sidePadding * 2
        val title = measurables[0].measure(Constraints(maxWidth = inner))
        val bodyHeight =
            (expanded - geometry.titleTop - title.height - geometry.gap - geometry.bottomPadding).coerceAtLeast(0)
        val body = measurables[1].measure(Constraints.fixed(inner, bodyHeight))
        val time = measurables[2].measure(Constraints(maxWidth = inner))
        val titleSize = Size(title.width.toFloat(), title.height.toFloat())

        // Só o posicionamento lê a rolagem, então rolar não mede nada de novo.
        return layout(width, expanded) {
            val progress = state.progress
            val titleScale = lerp(1f, COMPACT_TITLE_SCALE, progress)
            val titleCenter = geometry.titleCenter(width, titleSize, progress)
            if (progress < 0.95f) {
                // O corpo acompanha a borda de baixo e some ao chegar no título.
                val top = expanded - state.offset.roundToInt() - geometry.bottomPadding - bodyHeight
                val titleBottom = titleCenter.y + title.height * titleScale / 2
                body.placeWithLayer(geometry.sidePadding, top) {
                    clip = true
                    shape = Below(titleBottom - top)
                    // Se o topo não cabe na tela, os botões só aparecem rolando e não podem sumir.
                    alpha = if (state.fitsScreen) (1f - progress * 1.6f).coerceAtLeast(0f) else 1f
                }
            }
            val timeLeft = width - geometry.sidePadding - time.width
            val titleRight = titleCenter.x + title.width * titleScale / 2
            if (progress > 0.8f && timeLeft > titleRight + geometry.gap) {
                time.placeWithLayer(timeLeft, (geometry.compactCenterY - time.height / 2f).roundToInt()) {
                    alpha = (progress - 0.8f) / 0.2f
                }
            }
            title.placeWithLayer(
                x = (titleCenter.x - title.width / 2f).roundToInt(),
                y = (titleCenter.y - title.height / 2f).roundToInt(),
            ) {
                scaleX = titleScale
                scaleY = titleScale
            }
        }
    }
}

private class CircleAt(private val center: Offset, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(center, radius), CornerRadius(radius)))
}

private class Below(private val top: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(0f, top.coerceIn(0f, size.height), size.width, size.height))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Activation(
    showDefaultApps: Boolean,
    colors: HeroColors,
    onActivate: () -> Unit,
    onOpenDefaultApps: () -> Unit,
) {
    HeroButton(stringResource(R.string.protection_activate), colors.content, colors.container, onActivate)
    // Depois de recusas repetidas, o Android deixa de mostrar o pedido.
    if (showDefaultApps) {
        TextButton(
            onClick = onOpenDefaultApps,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.textButtonColors(contentColor = colors.content),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.protection_open_default_apps))
        }
    }
}

/** Botão principal do topo, nas cores invertidas dele. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeroButton(text: String, content: Color, container: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(containerColor = content, contentColor = container),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
