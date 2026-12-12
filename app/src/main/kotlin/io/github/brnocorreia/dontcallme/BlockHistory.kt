package io.github.brnocorreia.dontcallme

import io.github.brnocorreia.dontcallme.data.BlockedCallDao
import java.time.Duration
import java.time.Instant

/** Bloqueios saem do histórico depois deste prazo. */
private val BLOCKED_CALL_RETENTION: Duration = Duration.ofDays(90)

suspend fun BlockedCallDao.deleteExpired(now: Instant) =
    deleteBefore(now.minus(BLOCKED_CALL_RETENTION).toEpochMilli())
