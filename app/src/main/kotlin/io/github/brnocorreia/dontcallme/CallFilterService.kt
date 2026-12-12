package io.github.brnocorreia.dontcallme

import android.telecom.Call
import android.telecom.CallScreeningService
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.OutgoingCall
import io.github.brnocorreia.dontcallme.data.Preferences
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Consultado pelo Android antes de tocar. Sem resposta em 5 segundos, a ligação toca. */
class CallFilterService : CallScreeningService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database by lazy { AppDatabase.get(this) }
    private val preferences by lazy { Preferences(this) }

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart
        scope.launch {
            // O Android também informa as ligações feitas, que não dependem de resposta.
            if (callDetails.callDirection == Call.Details.DIRECTION_OUTGOING) {
                recordOutgoingCall(number)
            } else {
                respondToCall(callDetails, screen(number))
            }
            // Depois da resposta, para não atrasar a ligação.
            deleteOldOutgoingCalls()
        }
    }

    private suspend fun screen(number: String?): CallResponse {
        val decision = decideCall(
            number = number,
            allowed = database.allowedDao().patterns().map(AllowedPattern::fromStored),
            pausedUntil = preferences.pausedUntil,
            outgoing = database.outgoingCallDao().all(),
            returnWindow = preferences.returnWindow,
            now = Instant.now(),
        )
        return when (decision) {
            is CallDecision.Allow -> CallResponse.Builder().build()
            is CallDecision.Block -> rejectCall()
        }
    }

    /** Com o recurso desligado, nada é gravado. */
    private suspend fun recordOutgoingCall(number: String?) {
        if (number.isNullOrBlank() || preferences.returnWindow == ReturnWindow.Off) return
        val call = OutgoingCall(normalizeNumber(number), System.currentTimeMillis())
        // O Android pode encerrar o serviço antes de a gravação terminar.
        withContext(NonCancellable) { database.outgoingCallDao().save(call) }
    }

    private suspend fun deleteOldOutgoingCalls() {
        val limit = Instant.now().minus(OUTGOING_CALL_RETENTION).toEpochMilli()
        withContext(NonCancellable) { database.outgoingCallDao().deleteBefore(limit) }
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
