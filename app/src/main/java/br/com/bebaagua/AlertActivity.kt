package br.com.bebaagua

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Tela animada do lembrete. Acende o relógio e fecha sozinha ou ao toque. */
class AlertActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(
            WaterView(this).apply {
                contentDescription = "Hora de beber água"
                setOnClickListener { finish() }
            },
        )
        handler.postDelayed({ finish() }, Reminder.VIBRATION_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (isFinishing) Reminder(this).stopVibration() // fechar a tela também cala o relógio
        super.onDestroy()
    }
}

/** Água subindo em ondas e uma gota que pulsa no ritmo da vibração. */
class WaterView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val drop = checkNotNull(context.getDrawable(R.drawable.ic_drop))
    private val path = Path()
    private val water = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ripple = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3 * density
        color = MainActivity.ACCENT
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 20 * density * resources.configuration.fontScale.coerceAtMost(1.2f)
        isFakeBoldText = true
    }
    private var startedAt = 0L

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.uptimeMillis()
        if (startedAt == 0L) startedAt = now // conta a partir do primeiro quadro visível
        val t = now - startedAt

        canvas.drawColor(Color.BLACK)
        val rise = 1f - (1f - (t / RISE_MS).coerceAtMost(1f)).let { it * it * it }
        val level = height * (1.05f - 0.6f * rise)
        drawWave(canvas, level - 6 * density, t / 1_100f, BACK_WAVE)
        drawWave(canvas, level, -t / 800f, MainActivity.BLUE)

        val cx = width / 2f
        val cy = height * 0.36f
        drawPulses(canvas, cx, cy, t % Reminder.CYCLE_MS)

        canvas.drawText("Hora de", cx, height * 0.68f, text)
        canvas.drawText("beber água", cx, height * 0.68f + text.textSize * 1.2f, text)
        postInvalidateOnAnimation()
    }

    private fun drawWave(canvas: Canvas, level: Float, turns: Float, fill: Int) {
        val amplitude = 6 * density
        val step = 4 * density
        path.rewind()
        path.moveTo(0f, height.toFloat())
        var x = 0f
        while (x < width + step) {
            val angle = 2 * PI * (x / width + turns)
            path.lineTo(x, level + amplitude * sin(angle).toFloat())
            x += step
        }
        path.lineTo(x, height.toFloat())
        path.close()
        water.color = fill
        canvas.drawPath(path, water)
    }

    /** Cada pulso da vibração incha a gota e solta um anel. */
    private fun drawPulses(canvas: Canvas, cx: Float, cy: Float, t: Long) {
        val base = min(width, height) * 0.17f
        var scale = 1f
        var from = 0L
        Reminder.PATTERN.forEachIndexed { i, length ->
            if (i % 2 == 1) { // índices ímpares são os trechos que vibram
                val pulse = (t - from).toFloat() / length
                if (pulse in 0f..1f) scale += 0.22f * sin(pulse * PI).toFloat()
                val spread = (t - from) / RIPPLE_MS
                if (spread in 0f..1f) {
                    ripple.alpha = (200 * (1f - spread)).toInt()
                    canvas.drawCircle(cx, cy, base * (1f + 1.2f * spread), ripple)
                }
            }
            from += length
        }
        val r = (base * scale).toInt()
        drop.setBounds(cx.toInt() - r, cy.toInt() - r, cx.toInt() + r, cy.toInt() + r)
        drop.draw(canvas)
    }

    private companion object {
        const val RISE_MS = 1_800f
        const val RIPPLE_MS = 600f
        val BACK_WAVE = Color.rgb(1, 74, 120)
    }
}
