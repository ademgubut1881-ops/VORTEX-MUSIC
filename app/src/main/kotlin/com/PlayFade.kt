package io.github.vortexmusic.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player

// Duraklat / oynat düğmesinde yumuşak ses geçişi: ses birden kesilmez ve birden gelmez.
// Ses motoruna (ekolayzır, Saf mod) dokunmaz, sadece oynatıcının ses seviyesini kısıp açar.
// Bildirimden ya da kulaklık düğmesinden yapılan duraklatma şimdilik eskisi gibi hemen olur.
object PlayFade {

    private const val OUT_MS = 1100L
    private const val IN_MS = 750L
    private const val SKIP_OUT_MS = 180L
    private const val SKIP_IN_MS = 220L
    private const val STEP_MS = 16L

    private val handler = Handler(Looper.getMainLooper())
    private var task: Runnable? = null

    @Volatile var active = false
        private set
    @Volatile var fadingOut = false
        private set

    private fun stop() {
        task?.let { handler.removeCallbacks(it) }
        task = null
        active = false
        fadingOut = false
    }

    private fun ramp(p: Player, from: Float, to: Float, ms: Long, inPow: Int = 2, onDone: () -> Unit) {
        stop()
        active = true
        val start = SystemClock.uptimeMillis()
        val r = object : Runnable {
            override fun run() {
                try {
                    val t = ((SystemClock.uptimeMillis() - start).toFloat() / ms.toFloat()).coerceIn(0f, 1f)
                    // Kısarken ses önce yavaş sonra hızlı düşer (kulağa daha doğal gelir), açarken yumuşak başlar
                    val k = if (to < from) 1f - (1f - t) * (1f - t) else if (inPow >= 3) t * t * t else t * t
                    p.volume = from + (to - from) * k
                    if (t >= 1f) {
                        task = null
                        active = false
                        fadingOut = false
                        onDone()
                    } else {
                        handler.postDelayed(this, STEP_MS)
                    }
                } catch (e: Exception) {
                    task = null
                    active = false
                    fadingOut = false
                }
            }
        }
        task = r
        handler.post(r)
    }

    // Sesi yavaşça kısıp duraklatır
    fun pause(p: Player) {
        val from = p.volume
        ramp(p, from, 0f, OUT_MS) {
            p.pause()
            p.volume = 1f
        }
        fadingOut = true
    }

    // Duraklatma sürerken tekrar basılırsa ses geri açılır
    fun resume(p: Player) {
        val from = p.volume
        ramp(p, from, 1f, IN_MS, 3) {}
    }

    // Sesi sıfırdan yavaşça açarak başlatır
    fun play(p: Player) {
        p.volume = 0f
        p.play()
        ramp(p, 0f, 1f, IN_MS, 3) {}
    }

    // Şarkı atlarken: ses çok kısa kısılır, atlama yapılır, yeni şarkıda ses yumuşakça açılır
    fun skip(p: Player, action: () -> Unit) {
        // Çalmıyorsa ya da bir geçiş sürüyorsa (hızlı art arda basma) atlamayı hemen yap
        if (!p.isPlaying || active) {
            action()
            return
        }
        val from = p.volume
        ramp(p, from, 0f, SKIP_OUT_MS) {
            action()
            p.volume = 0f
            ramp(p, 0f, 1f, SKIP_IN_MS) {}
        }
    }
}
