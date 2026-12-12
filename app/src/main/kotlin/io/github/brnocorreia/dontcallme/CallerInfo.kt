package io.github.brnocorreia.dontcallme

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CallLog.Calls
import android.util.Log
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.BlockedCall
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Nome e cidade de quem ligou, copiados do registro de chamadas do Android (ADR 0007).
 *
 * A triagem só recebe o número. O resto é gravado no registro depois da resposta do app. Só são
 * lidas as linhas das ligações que este app bloqueou.
 */
object CallerInfo {
    private const val TAG = "CallerInfo"

    /** Entre a hora do registro, a da chegada, e a do histórico, a do bloqueio. */
    private const val MAX_DISTANCE_MS = 15_000L

    private const val ATTEMPTS = 10
    private const val ATTEMPT_INTERVAL_MS = 500L

    private class Entry(val number: String?, val date: Long, val name: String?, val city: String?)

    fun canRead(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    /** Completa as ligações do histórico que ainda não têm nome nem cidade. */
    suspend fun fillAll(context: Context) {
        if (!canRead(context)) return
        val calls = AppDatabase.get(context).blockedCallDao().withoutCaller()
        val oldest = calls.minOfOrNull { it.blockedAt } ?: return
        val entries = read(context, since = oldest)
        calls.forEach { call -> entries.matching(call)?.let { save(context, call, it) } }
    }

    /** Espera o Android registrar [call], recém-bloqueada. Devolve a ligação completa, ou nulo se nada mudou. */
    suspend fun fill(context: Context, call: BlockedCall): BlockedCall? {
        if (!canRead(context)) return null
        repeat(ATTEMPTS) {
            delay(ATTEMPT_INTERVAL_MS)
            val entry = read(context, since = call.blockedAt).matching(call)
            if (entry != null) return save(context, call, entry)
        }
        return null
    }

    private suspend fun save(context: Context, call: BlockedCall, entry: Entry): BlockedCall? {
        if (entry.name == null && entry.city == null) return null
        AppDatabase.get(context).blockedCallDao().setCaller(call.id, entry.name, entry.city)
        return call.copy(name = entry.name, city = entry.city)
    }

    private fun List<Entry>.matching(call: BlockedCall): Entry? =
        filter { it.number == call.number && abs(it.date - call.blockedAt) <= MAX_DISTANCE_MS }
            .minByOrNull { abs(it.date - call.blockedAt) }

    /** É secundário: uma falha aqui não pode derrubar o filtro de chamadas. */
    private suspend fun read(context: Context, since: Long): List<Entry> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.query(
                Calls.CONTENT_URI,
                // Todas as colunas: pedir uma que o aparelho não tem é um erro.
                null,
                "${Calls.TYPE} = ? AND ${Calls.CALL_SCREENING_COMPONENT_NAME} = ? AND ${Calls.DATE} >= ?",
                arrayOf(
                    Calls.BLOCKED_TYPE.toString(),
                    ComponentName(context, CallFilterService::class.java).flattenToString(),
                    (since - MAX_DISTANCE_MS).toString(),
                ),
                null,
            )?.use { cursor -> generateSequence { if (cursor.moveToNext()) cursor.entry() else null }.toList() }
                .orEmpty()
        } catch (e: RuntimeException) {
            Log.e(TAG, "Falha ao ler o registro de chamadas", e)
            emptyList()
        }
    }

    // Onde a coluna não existe, o valor é nulo.
    @SuppressLint("InlinedApi")
    private fun Cursor.entry() = Entry(
        number = text(Calls.NUMBER)?.let(::normalizeNumber)?.ifEmpty { null },
        date = getLong(getColumnIndexOrThrow(Calls.DATE)),
        // O primeiro é oficial desde o Android 17, mas já existe em alguns aparelhos com o 16.
        name = text(Calls.PREFERRED_DISPLAY_NAME) ?: text(Calls.ASSERTED_DISPLAY_NAME),
        city = text(Calls.GEOCODED_LOCATION),
    )

    private fun Cursor.text(column: String): String? =
        getColumnIndex(column).takeIf { it >= 0 }?.let(::getString)?.trim()?.ifEmpty { null }
}
