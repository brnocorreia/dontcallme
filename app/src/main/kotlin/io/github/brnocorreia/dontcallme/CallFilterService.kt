package io.github.brnocorreia.dontcallme

import android.telecom.Call
import android.telecom.CallScreeningService
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.Preferences
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Consultado pelo Android antes de tocar. Sem resposta em 5 segundos, a ligação toca. */
class CallFilterService : CallScreeningService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onScreenCall(callDetails: Call.Details) {
        // O Android também informa as ligações feitas, que não dependem de resposta.
        if (callDetails.callDirection == Call.Details.DIRECTION_OUTGOING) return

        scope.launch {
            val allowed = AppDatabase.get(this@CallFilterService).allowedDao()
                .patterns()
                .map(AllowedPattern::fromStored)
            val decision = decideCall(
                number = callDetails.handle?.schemeSpecificPart,
                allowed = allowed,
                pausedUntil = Preferences(this@CallFilterService).pausedUntil,
                now = Instant.now(),
            )
            val response = when (decision) {
                is CallDecision.Allow -> CallResponse.Builder().build()
                is CallDecision.Block -> rejectCall()
            }
            respondToCall(callDetails, response)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** Recusa na hora. Sem recusar, o Android avisa de chamada perdida quando quem liga desiste (ADR 0006). */
    private fun rejectCall(): CallResponse =
        CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipNotification(true)
            .build()
}
