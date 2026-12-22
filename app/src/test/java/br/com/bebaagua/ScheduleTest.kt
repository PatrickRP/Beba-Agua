package br.com.bebaagua

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleTest {
    private val zone = ZoneId.of("America/Campo_Grande")
    private fun ms(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()
    private fun check(now: String, min: Int, quiet: Boolean, expected: String) =
        assertEquals(ms(expected), Schedule.next(ms(now), min, quiet, zone))

    @Test fun soma30MinDuranteODia() =
        check("2026-12-22T16:44:00", 30, true, "2026-12-22T17:14:00")

    @Test fun noiteVaiParaAs7DoDiaSeguinte() =
        check("2026-12-31T21:45:00", 30, true, "2027-01-01T07:00:00")

    @Test fun madrugadaVaiParaAs7DoMesmoDia() =
        check("2026-12-22T02:00:00", 30, true, "2026-12-22T07:00:00")

    @Test fun exatamente22hJaEhSilencio() =
        check("2026-12-22T21:30:00", 30, true, "2026-12-23T07:00:00")

    @Test fun semPausaVibraANoite() =
        check("2026-12-22T23:50:00", 30, false, "2026-12-23T00:20:00")

    @Test fun limitaOIntervalo() {
        assertEquals(10, Schedule.clampInterval(5))
        assertEquals(180, Schedule.clampInterval(500))
        assertEquals(45, Schedule.clampInterval(45))
    }
}
