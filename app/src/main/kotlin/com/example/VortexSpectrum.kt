package io.github.vortexmusic.player

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator

// Büyük görselleştirici: ortadan simetrik dikey çubuklar.
// Veriyi ses motorunun 32 bantlık spektrumundan alır (ortada bas, kenarlarda tiz).
// Renkler albüm kapağından gelir (Vortex animasyonlarıyla aynı renk kaynağı).
class VortexSpectrumView(
    ctx: Context,
    private val corner: Float,
    private var c1: Int,
    private var c2: Int
) : View(ctx) {

    // Çalan sesin 32 bantlık spektrumu (0-1)
    var spectrumSource: () -> FloatArray? = { null }

    private val sm = FloatArray(32)
    private var peak = 0.3f
    private var playing = false
    private var rainbow = false
    private var t = 0f
    private var lastNs = 0L
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val rect = RectF()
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
        if (!playing) {
            for (i in sm.indices) sm[i] = 0f
        }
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
        val up = 1f - Math.exp((-dt / 0.075f).toDouble()).toFloat()
        val down = 1f - Math.exp((-dt / 0.24f).toDouble()).toFloat()
        val sp = spectrumSource()
        for (i in 0 until 32) {
            val tv = if (playing && sp != null && i < sp.size) sp[i] else 0f
            sm[i] += (tv - sm[i]) * (if (tv > sm[i]) up else down)
        }
        // Son duyulan en güçlü banda göre ölçekle: çubuklar hep tavana yapışmaz
        var mx = 0f
        for (i in 0 until 32) if (sm[i] > mx) mx = sm[i]
        peak = maxOf(mx, peak * Math.exp((-dt * 0.36f).toDouble()).toFloat())
        val scale = maxOf(peak, 0.12f)

        val half = 15
        val n = half * 2 + 1
        val padX = w * 0.08f
        val slot = (w - 2f * padX) / n
        val bw = slot * 0.46f
        val cy = h / 2f
        val maxLen = h * 0.78f
        for (i in 0 until n) {
            val k = Math.abs(i - half)
            val band = (k * 31 / half).coerceIn(0, 31)
            val v = Math.pow((sm[band] / scale).coerceIn(0f, 1f).toDouble(), 1.3).toFloat()
            val halfLine = (maxLen - bw) * v / 2f
            val x = padX + slot * (i + 0.5f)
            val col = lerp(a, b, k / half.toFloat())
            // Yumuşak ışıma
            bar.color = col
            bar.alpha = 45
            bar.strokeWidth = bw * 2.4f
            canvas.drawLine(x, cy - halfLine, x, cy + halfLine, bar)
            // Çubuğun kendisi
            bar.alpha = (150 + 105 * v).toInt().coerceAtMost(255)
            bar.strokeWidth = bw
            canvas.drawLine(x, cy - halfLine, x, cy + halfLine, bar)
        }
    }
}
