package br.com.bebaagua

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var reminder: Reminder
    private lateinit var ring: RingView
    private lateinit var status: TextView
    private lateinit var value: TextView
    private lateinit var toggle: TextView
    private lateinit var quiet: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 1_000)
        }
    }
    private var rotaryAccum = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reminder = Reminder(this)
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    /** Borda sensível ao toque do Galaxy Watch: gira para mudar o intervalo. */
    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_SCROLL ||
            !event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)
        ) {
            return super.onGenericMotionEvent(event)
        }
        rotaryAccum -= event.getAxisValue(MotionEvent.AXIS_SCROLL)
        if (rotaryAccum >= 1f) {
            changeInterval(Schedule.STEP_MIN)
            rotaryAccum = 0f
        } else if (rotaryAccum <= -1f) {
            changeInterval(-Schedule.STEP_MIN)
            rotaryAccum = 0f
        }
        return true
    }

    private fun changeInterval(delta: Int) {
        reminder.setInterval(reminder.intervalMin + delta)
        render()
    }

    private fun onToggle() {
        if (reminder.enabled) {
            reminder.stop()
        } else {
            reminder.start()
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(permission), 0)
            } else {
                preview()
            }
        }
        render()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        preview()
    }

    /** Confirma o início e mostra como será o lembrete. */
    private fun preview() {
        reminder.vibrate()
        startActivity(Intent(this, AlertActivity::class.java))
    }

    private fun render() {
        val on = reminder.enabled
        val leftMs = (reminder.nextAt - System.currentTimeMillis()).coerceAtLeast(0L)
        val leftMin = ((leftMs + 59_999L) / 60_000L).toInt()
        val total = reminder.intervalMin * 60_000f

        value.text = "${reminder.intervalMin} min"
        status.text = when {
            !on -> "Vibrar a cada"
            leftMin > 90 -> "Próximo em ${leftMin / 60}h${"%02d".format(leftMin % 60)}"
            else -> "Próximo em $leftMin min"
        }
        toggle.text = if (on) "Parar" else "Iniciar"
        toggle.background = pill(if (on) GRAY else BLUE)
        val start = Schedule.QUIET_START_HOUR
        val end = Schedule.QUIET_END_HOUR
        quiet.text = if (reminder.quiet) "Pausa ${start}h–${end}h: sim" else "Pausa ${start}h–${end}h: não"
        ring.progress = if (on) (leftMs / total).coerceIn(0f, 1f) else 0f
    }

    private fun buildUi(): View {
        ring = RingView(this)
        status = label(13f, LIGHT)
        value = label(26f, Color.WHITE)
        toggle = label(16f, Color.WHITE).apply { setOnClickListener { onToggle() } }
        quiet = label(12f, LIGHT).apply {
            setOnClickListener {
                reminder.setQuiet(!reminder.quiet)
                render()
            }
        }
        val minus = roundButton("−", "Diminuir intervalo") { changeInterval(-Schedule.STEP_MIN) }
        val plus = roundButton("+", "Aumentar intervalo") { changeInterval(Schedule.STEP_MIN) }

        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(minus, LinearLayout.LayoutParams(dp(44), dp(44)))
            addView(value, LinearLayout.LayoutParams(dp(92), WRAP_CONTENT))
            addView(plus, LinearLayout.LayoutParams(dp(44), dp(44)))
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(status, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            addView(row, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                topMargin = dp(4)
                bottomMargin = dp(6)
            })
            addView(toggle, LinearLayout.LayoutParams(dp(112), dp(42)))
            addView(quiet, LinearLayout.LayoutParams(dp(120), dp(36)))
        }
        return FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(ring, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(column, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
    }

    private fun label(sizeSp: Float, textColor: Int) = TextView(this).apply {
        textSize = sizeSp
        setTextColor(textColor)
        gravity = Gravity.CENTER
        maxLines = 1
    }

    private fun roundButton(symbol: String, description: String, onClick: () -> Unit) =
        label(22f, Color.WHITE).apply {
            text = symbol
            contentDescription = description
            background = pill(GRAY)
            setOnClickListener { onClick() }
        }

    private fun pill(fill: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(24).toFloat()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        val BLUE = Color.rgb(2, 119, 189)
        val GRAY = Color.rgb(48, 52, 58)
        val LIGHT = Color.rgb(179, 215, 235)
        val ACCENT = Color.rgb(79, 195, 247)
    }
}

/** Anel na borda que esvazia até o próximo lembrete. */
class RingView(context: Context) : View(context) {
    private val stroke = 5 * resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = stroke
    }

    var progress = 0f
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = stroke
        val right = width - inset
        val bottom = height - inset
        paint.color = MainActivity.GRAY
        canvas.drawArc(inset, inset, right, bottom, 0f, 360f, false, paint)
        if (progress > 0f) {
            paint.color = MainActivity.ACCENT
            canvas.drawArc(inset, inset, right, bottom, -90f, 360f * progress, false, paint)
        }
    }
}
