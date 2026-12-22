package br.com.bebaagua

import java.time.Instant
import java.time.ZoneId

/** Cálculo de horários sem dependência de Android, para rodar em teste unitário. */
object Schedule {
    const val DEFAULT_MIN = 30
    const val STEP_MIN = 5

    // Em Doze o sistema limita alarmes "while idle" a cerca de um a cada 9 min por app.
    const val MIN_MIN = 10
    const val MAX_MIN = 180

    const val QUIET_START_HOUR = 22
    const val QUIET_END_HOUR = 7

    fun clampInterval(minutes: Int): Int = minutes.coerceIn(MIN_MIN, MAX_MIN)

    /** Próximo disparo; se cair no silêncio noturno, vai para o fim dele. */
    fun next(nowMs: Long, intervalMin: Int, quiet: Boolean, zone: ZoneId): Long {
        val candidate = nowMs + intervalMin * 60_000L
        if (!quiet) return candidate
        val t = Instant.ofEpochMilli(candidate).atZone(zone)
        val day = when {
            t.hour >= QUIET_START_HOUR -> t.toLocalDate().plusDays(1)
            t.hour < QUIET_END_HOUR -> t.toLocalDate()
            else -> return candidate
        }
        return day.atTime(QUIET_END_HOUR, 0).atZone(zone).toInstant().toEpochMilli()
    }
}
