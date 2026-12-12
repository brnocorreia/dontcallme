package io.github.brnocorreia.dontcallme

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.brnocorreia.dontcallme.data.Preferences
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Botão das Configurações Rápidas: pausa por 1 hora ou encerra a pausa. */
class PauseTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val preferences by lazy { Preferences(this) }
    private var updates: Job? = null

    override fun onStartListening() {
        updates?.cancel()
        updates = scope.launch { observeBlocking(this@PauseTileService).collect(::show) }
    }

    override fun onStopListening() {
        updates?.cancel()
    }

    override fun onClick() {
        if (preferences.pause?.isActive(Instant.now()) == true) {
            PauseControl.end(this)
        } else {
            PauseControl.start(this, PauseOption.OneHour.startingAt(ZonedDateTime.now()))
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun pausedUntil(paused: Blocking.Paused): String =
        if (paused.resumesAt == null) {
            getString(R.string.tile_paused_endless)
        } else {
            getString(R.string.tile_paused, formatShortMoment(this, paused.resumesAt))
        }

    private fun show(blocking: Blocking) {
        val tile = qsTile ?: return
        // O nome do manifesto segue o idioma do aparelho; este, o escolhido para o app.
        tile.label = getString(R.string.tile_label)
        when {
            // Sem proteção não há o que pausar, e mostrar "Ativo" seria falso.
            !isProtectionActive(this) -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.subtitle = getString(R.string.protection_inactive)
            }
            blocking is Blocking.Paused -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = pausedUntil(blocking)
            }
            // Não há o que pausar nem encerrar.
            blocking is Blocking.OffHours -> {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.subtitle = getString(R.string.off_hours)
            }
            else -> {
                tile.state = Tile.STATE_ACTIVE
                tile.subtitle = getString(R.string.tile_active)
            }
        }
        tile.stateDescription = tile.subtitle
        tile.updateTile()
    }
}
