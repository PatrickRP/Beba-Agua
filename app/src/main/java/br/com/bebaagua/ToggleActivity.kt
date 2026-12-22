package br.com.bebaagua

import android.app.Activity
import android.os.Bundle

class ToggleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reminder = Reminder(this)
        if (reminder.enabled) {
            reminder.stop()
        } else {
            reminder.start()
            reminder.vibrate()
        }
        finish() // Theme.NoDisplay exige finish() antes do onResume
    }
}
