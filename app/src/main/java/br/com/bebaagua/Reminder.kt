package br.com.bebaagua

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.wear.tiles.TileService
import java.time.ZoneId

/** Estado do lembrete e agendamento. App, Tile e receivers passam todos por aqui. */
class Reminder(context: Context) {
    private val ctx = context.applicationContext
    private val prefs = ctx.getSharedPreferences("reminder", Context.MODE_PRIVATE)

    val enabled: Boolean get() = prefs.getBoolean("enabled", false)
    val intervalMin: Int get() = prefs.getInt("interval", Schedule.DEFAULT_MIN)
    val quiet: Boolean get() = prefs.getBoolean("quiet", true)
    val nextAt: Long get() = prefs.getLong("nextAt", 0L)

    fun start() {
        prefs.edit().putBoolean("enabled", true).apply()
        scheduleNext()
    }

    fun stop() {
        prefs.edit().putBoolean("enabled", false).putLong("nextAt", 0L).apply()
        alarms().cancel(alarmIntent())
        stopVibration()
        refreshTile()
    }

    fun setInterval(minutes: Int) {
        prefs.edit().putInt("interval", Schedule.clampInterval(minutes)).apply()
        if (enabled) scheduleNext() else refreshTile()
    }

    fun setQuiet(value: Boolean) {
        prefs.edit().putBoolean("quiet", value).apply()
        if (enabled) scheduleNext()
    }

    fun scheduleNext() {
        val now = System.currentTimeMillis()
        scheduleAt(Schedule.next(now, intervalMin, quiet, ZoneId.systemDefault()))
    }

    /** Após reboot: mantém o horário que já estava marcado, se ainda não passou. */
    fun restore() {
        if (!enabled) return
        if (nextAt > System.currentTimeMillis()) scheduleAt(nextAt) else scheduleNext()
    }

    private fun scheduleAt(at: Long) {
        prefs.edit().putLong("nextAt", at).apply()
        // setRepeating é inexato e adiado em Doze. Aqui é um alarme exato por vez,
        // e cada disparo agenda o seguinte.
        alarms().setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent())
        refreshTile()
    }

    fun vibrate(cycles: Int = CYCLES) {
        val timings = LongArray(PATTERN.size * cycles) { PATTERN[it % PATTERN.size] }
        val effect = VibrationEffect.createWaveform(timings, -1)
        // Sem um usage como ALARM, o sistema ignora vibração pedida em segundo plano.
        val attrs = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM)
        vibrator().vibrate(effect, attrs)
    }

    fun stopVibration() = vibrator().cancel()

    private fun vibrator() = ctx.getSystemService(VibratorManager::class.java).defaultVibrator

    private fun alarms() = ctx.getSystemService(AlarmManager::class.java)

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        ctx,
        0,
        Intent(ctx, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun refreshTile() {
        TileService.getUpdater(ctx).requestUpdate(WaterTileService::class.java)
    }

    companion object {
        // Um ciclo: pausa, vibra, pausa, vibra, pausa, vibra (ms). A soma é CYCLE_MS.
        val PATTERN = longArrayOf(700, 400, 200, 400, 200, 600)
        const val CYCLE_MS = 2_500L
        private const val CYCLES = 8
        const val VIBRATION_MS = CYCLE_MS * CYCLES // 20 s
    }
}
