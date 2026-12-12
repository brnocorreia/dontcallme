package io.github.brnocorreia.dontcallme

import android.database.SQLException
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.util.Log
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.BlockedCall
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
                onOutgoingCall(number)
            } else {
                val decision = screen(number)
                respondToCall(callDetails, responseTo(decision))
                // Daqui em diante, nada atrasa a ligação.
                if (decision is CallDecision.Block) onBlocked(number, callDetails.verified())
            }
            deleteOldOutgoingCalls()
        }
    }

    private fun Call.Details.verified(): Boolean? =
        when (callerNumberVerificationStatus) {
            Connection.VERIFICATION_STATUS_PASSED -> true
            Connection.VERIFICATION_STATUS_FAILED -> false
            else -> null
        }

    private suspend fun screen(number: String?): CallDecision =
        decideCall(
            number = number,
            allowed = database.allowedDao().patterns().map(AllowedPattern::fromStored),
            blocking = currentBlocking(this),
            outgoing = database.outgoingCallDao().all(),
            returnWindow = preferences.returnWindow,
            now = Instant.now(),
        )

    private fun responseTo(decision: CallDecision): CallResponse =
        when (decision) {
            is CallDecision.Allow -> CallResponse.Builder().build()
            is CallDecision.Block -> rejectCall()
        }

    private suspend fun onBlocked(number: String?, verified: Boolean?) {
        val call = BlockedCall(
            number = number?.let(::normalizeNumber)?.ifEmpty { null },
            blockedAt = System.currentTimeMillis(),
            verified = verified,
        )
        // O Android pode encerrar o serviço antes de a gravação terminar.
        withContext(NonCancellable) {
            val id = record(call)
            PauseWidget.update(this@CallFilterService)
            if (preferences.notifyBlocks) BlockNotification.show(this@CallFilterService, call)
            if (id != null) {
                CallerInfo.fill(this@CallFilterService, call.copy(id = id))
                    ?.let { BlockNotification.update(this@CallFilterService, it) }
            }
        }
    }

    /** O histórico é secundário: uma falha aqui não pode derrubar o filtro de chamadas. */
    private suspend fun record(call: BlockedCall): Long? =
        try {
            val id = database.blockedCallDao().insert(call)
            database.blockedCallDao().deleteExpired(Instant.ofEpochMilli(call.blockedAt))
            id
        } catch (e: SQLException) {
            Log.e(TAG, "Falha ao gravar o histórico", e)
            null
        }

    private suspend fun onOutgoingCall(number: String?) {
        if (number.isNullOrBlank()) return
        val normalized = normalizeNumber(number)
        if (isEmergencyNumber(normalized)) {
            PauseControl.start(this, Pause(Instant.now().plus(EMERGENCY_PAUSE), emergency = true))
        } else {
            recordOutgoingCall(normalized)
        }
    }

    /** Com o recurso desligado, nada é gravado. */
    private suspend fun recordOutgoingCall(number: String) {
        if (preferences.returnWindow == ReturnWindow.Off) return
        val call = OutgoingCall(number, System.currentTimeMillis())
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

    private companion object {
        const val TAG = "CallFilterService"
    }
}
