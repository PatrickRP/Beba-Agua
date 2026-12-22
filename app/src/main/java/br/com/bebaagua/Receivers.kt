package br.com.bebaagua

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper

/** Disparo do alarme: agenda o próximo, vibra, abre a animação e deixa um aviso na lista. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = Reminder(context)
        if (!reminder.enabled) return

        reminder.scheduleNext() // primeiro, para um erro abaixo não quebrar a corrente
        reminder.vibrate()
        notify(context)
        // Com o app aberto a tela cheia não dispara, mas abrir direto é permitido.
        // Em segundo plano o sistema só ignora esta chamada.
        context.startActivity(alertIntent(context))

        // Segura o wakelock do broadcast até o fim do padrão de vibração.
        val pending = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({ pending.finish() }, Reminder.VIBRATION_MS)
    }

    private fun notify(context: Context) {
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
        if (granted != PackageManager.PERMISSION_GRANTED) return

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL)
        // HIGH é exigido pela tela cheia. A vibração já é nossa, então o canal fica mudo.
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(false)
                setSound(null, null)
            },
        )
        val alert = PendingIntent.getActivity(
            context,
            1,
            alertIntent(context),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_drop)
            .setContentTitle("Hora de beber água")
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(alert, true)
            .setAutoCancel(true)
            .setTimeoutAfter(10 * 60_000L)
            .build()
        manager.notify(1, notification)
    }

    private fun alertIntent(context: Context) =
        Intent(context, AlertActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private companion object {
        const val OLD_CHANNEL = "agua" // a importância de um canal já criado não pode subir
        const val CHANNEL = "agua_alerta"
    }
}

class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = Reminder(context)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> reminder.restore()
            // Relógio ou fuso mudou: o horário salvo não vale mais, recomeça a contagem.
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> if (reminder.enabled) reminder.scheduleNext()
        }
    }
}
