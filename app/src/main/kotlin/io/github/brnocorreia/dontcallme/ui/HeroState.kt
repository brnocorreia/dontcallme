package io.github.brnocorreia.dontcallme.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Quanto o topo do Início está recolhido, em pixels: de 0, aberto, a [range], minimizado.
 *
 * Rolar para baixo recolhe o topo antes de mover a lista. Ele só abre de novo com a lista no começo.
 */
class HeroState(initialOffset: Float, private val scope: CoroutineScope) {
    /** Infinito quando minimizado, para continuar assim se o estado novo tiver outra altura. */
    var stored by mutableFloatStateOf(initialOffset)
        private set
    private var settling: Job? = null

    /** Os dois são medidos no layout. */
    var range by mutableFloatStateOf(0f)
    var fitsScreen = true

    val offset: Float get() = stored.coerceIn(0f, range.coerceAtLeast(0f))

    /** 0 aberto, 1 minimizado. */
    val progress: Float get() = if (range > 0f) offset / range else 0f

    fun expand() = settle(0f)

    private fun moveBy(delta: Float): Float {
        val before = offset
        store(before + delta)
        return offset - before
    }

    private fun store(value: Float) {
        stored = if (range > 0f && value >= range) Float.POSITIVE_INFINITY else value.coerceAtLeast(0f)
    }

    private fun settle(target: Float) {
        settling?.cancel()
        settling = scope.launch {
            animate(offset, target, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { value, _ ->
                store(value)
            }
        }
    }

    val scrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            settling?.cancel()
            return if (available.y < 0f) Offset(0f, -moveBy(-available.y)) else Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
            if (available.y > 0f) Offset(0f, -moveBy(-available.y)) else Offset.Zero

        /** Não para no meio do caminho, a não ser que o topo aberto não caiba na tela. */
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (fitsScreen && offset > 0f && offset < range) settle(if (progress < 0.5f) 0f else range)
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberHeroState(): HeroState {
    val scope = rememberCoroutineScope()
    return rememberSaveable(saver = Saver({ it.stored }, { HeroState(it, scope) })) { HeroState(0f, scope) }
}
