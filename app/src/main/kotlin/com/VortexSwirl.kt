package io.github.vortexmusic.player

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator

// Büyük Spiral: kapağın yerine geçen, merkeze doğru kıvrılan dönen kollar.
// Müziğin gücüyle hızlanır, bas vuruşunda parlar. Renkler albüm kapağından gelir.
class VortexSwirlView(
    ctx: Context,
    private val corner: Float,
    private var c1: Int,
    private var c2: Int
) : View(ctx) {

    // Çalan sesin seviyesi (0-1) ve bas vuruşu sayacı
    var levelSource: () -> Float = { 0f }
    var beatSource: () -> Int = { 0 }

    private val d = ctx.resources.displayMetrics.density
    private var lastBeat = 0
    private var kick = 0f
    private var lvl = 0f
    private var swirl = 0f
    private var playing = false
    private var rainbow = false
    private var t = 0f
    private var lastNs = 0L
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rect = RectF()
    private val clip = Path()
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 6000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            t = it.animatedValue as Float
            invalidate()
        }
    }

    fun setColors(a: Int, b: Int) {
        c1 = a
        c2 = b
        invalidate()
    }

    fun setRainbow(on: Boolean) {
        rainbow = on
        invalidate()
    }

    fun setPlaying(p: Boolean) {
        playing = p
        update()
    }

    private fun update() {
        val run = playing && isShown
        if (run && !anim.isRunning) anim.start()
        if (!run && anim.isRunning) anim.cancel()
        invalidate()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        update()
    }

    override fun onDetachedFromWindow() {
        anim.cancel()
        super.onDetachedFromWindow()
    }

    private fun lerp(a: Int, b: Int, f: Float): Int {
        val ar = Color.red(a); val ag = Color.green(a); val ab = Color.blue(a)
        val br = Color.red(b); val bg = Color.green(b); val bb = Color.blue(b)
        return Color.rgb((ar + (br - ar) * f).toInt(), (ag + (bg - ag) * f).toInt(), (ab + (bb - ab) * f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        var a = c1
        var b = c2
        if (rainbow) {
            val hue = (t * 360f) % 360f
            a = Color.HSVToColor(floatArrayOf(hue, 0.75f, 1f))
            b = Color.HSVToColor(floatArrayOf((hue + 140f) % 360f, 0.75f, 1f))
        }
        // Koyu, albüm rengine hafifçe boyalı zemin
        rect.set(0f, 0f, w, h)
        panel.color = lerp(Color.BLACK, a, 0.16f)
        canvas.drawRoundRect(rect, corner, corner, panel)

        // Süre: hızlar ekranın yenileme hızından (60/90/120 Hz) bağımsız, saniyeye göre hesaplanır
        val now = System.nanoTime()
        val dt = if (lastNs == 0L) 0.016f else ((now - lastNs) / 1.0e9f).coerceIn(0.001f, 0.05f)
        lastNs = now

        // Müzik: seviye ve bas vuruşu
        if (playing) {
            val raw = (levelSource() * 3.6f).coerceIn(0f, 1f)
            val tau = if (raw > lvl) 0.07f else 0.28f
            lvl += (raw - lvl) * (1f - Math.exp((-dt / tau).toDouble()).toFloat())
            val bc = beatSource()
            if (bc != lastBeat) {
                lastBeat = bc
                kick = 1f
            } else {
                kick *= Math.exp((-dt / 0.13f).toDouble()).toFloat()
            }
        } else {
            lvl *= Math.exp((-dt / 0.1f).toDouble()).toFloat()
            kick *= Math.exp((-dt / 0.1f).toDouble()).toFloat()
        }
        val lv = maxOf(lvl, 0.12f)
        // Dönüş hızı (tur/saniye): sakin başlar, müzik güçlenince ve vuruşta biraz hızlanır
        swirl = (swirl + dt * (0.02f + 0.05f * lv + 0.05f * kick)) % 1f

        canvas.save()
        clip.reset()
        clip.addRoundRect(rect, corner, corner, Path.Direction.CW)
        canvas.clipPath(clip)

        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) / 2f * 0.94f
        val arms = 3
        val steps = 96
        val off = swirl * 2f * Math.PI.toFloat()
        val twist = 2.6f * Math.PI.toFloat()
        // Küt uçlu çizgi: parçaların birleşiminde boncuk gibi lekeler oluşmaz
        line.strokeCap = Paint.Cap.BUTT
        for (k in 0 until arms) {
            var px = 0f
            var py = 0f
            for (j in 0..steps) {
                val u = j / steps.toFloat()
                val r = radius * (1f - 0.93f * u)
                val ang = off + k * 2f * Math.PI.toFloat() / arms + u * twist
                val x = cx + r * Math.cos(ang.toDouble()).toFloat()
                val y = cy + r * Math.sin(ang.toDouble()).toFloat()
                if (j > 0) {
                    val col = lerp(a, b, u)
                    val body = (0.55f + 0.45f * lv)
                    // Yumuşak ışıma
                    line.color = col
                    line.alpha = ((30 + 40 * (1f - u)) * body + 40 * kick).toInt().coerceIn(0, 255)
                    line.strokeWidth = (5.5f - 3f * u) * d * 2.2f * (1f + 0.5f * kick)
                    canvas.drawLine(px, py, x, y, line)
                    // Kolun kendisi
                    line.alpha = ((70 + 150 * (1f - u)) * body + 60 * kick).toInt().coerceIn(0, 255)
                    line.strokeWidth = (4.2f - 2.4f * u) * d * (1f + 0.6f * kick)
                    canvas.drawLine(px, py, x, y, line)
                }
                px = x
                py = y
            }
        }
        // Merkezde bas vuruşuyla atan ışık
        dot.color = lerp(b, Color.WHITE, 0.4f)
        dot.alpha = (60 + 120 * lv + 60 * kick).toInt().coerceIn(0, 255)
        canvas.drawCircle(cx, cy, radius * (0.05f + 0.05f * lv + 0.05f * kick), dot)
        canvas.restore()
    }
}
