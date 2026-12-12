package io.github.brnocorreia.dontcallme

import android.telecom.Call
import android.telecom.CallScreeningService

/** Consultado pelo Android antes de tocar. Sem resposta em 5 segundos, a ligação toca. */
class CallFilterService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        // O Android também informa as ligações feitas, que não dependem de resposta.
        if (callDetails.callDirection == Call.Details.DIRECTION_OUTGOING) return

        val response = when (decideCall(callDetails.handle?.schemeSpecificPart)) {
            is CallDecision.Block -> rejectCall()
        }
        respondToCall(callDetails, response)
    }

    /** Recusa na hora. Sem recusar, o Android avisa de chamada perdida quando quem liga desiste (ADR 0006). */
    private fun rejectCall(): CallResponse =
        CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipNotification(true)
            .build()
}
