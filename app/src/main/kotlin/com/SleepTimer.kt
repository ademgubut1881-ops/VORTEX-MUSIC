package io.github.vortexmusic.player

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

// Uyku zamanlayıcı: süre dolunca müzik son 10 saniyede yavaşça kısılır ve durur.
// "Bu şarkı bitince" seçeneği de var. Ses motoruna dokunmaz, sadece oynatıcının sesini ve durdurmasını kullanır.
// Uygulama ekranı kapansa bile (oynatıcı çalıştığı sürece) zamanlayıcı çalışır.
object SleepTimer {

    private const val FADE_MS = 10_000L
    private val handler = Handler(Looper.getMainLooper())
    private var player: Player? = null
    private var endAt = 0L
    private var atTrackEnd = false

    private val endListener = object : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                cancel()
            }
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val p = player ?: return
            val left = endAt - SystemClock.elapsedRealtime()
            if (left <= 0L) {
                try {
                    p.pause()
                } catch (e: Exception) {
                }
                cancel()
                return
            }
            if (left < FADE_MS) {
                try {
                    p.volume = (left.toFloat() / FADE_MS.toFloat()).coerceIn(0f, 1f)
                } catch (e: Exception) {
                }
                handler.postDelayed(this, 250L)
            } else {
                handler.postDelayed(this, (left - FADE_MS).coerceIn(250L, 15_000L))
            }
        }
    }

    val active: Boolean get() = endAt > 0L || atTrackEnd

    // Menüde gösterilecek kısa durum
    fun label(): String {
        if (atTrackEnd) return tx("Bu şarkı bitince", "At the end of this song")
        if (endAt > 0L) {
            val min = ((endAt - SystemClock.elapsedRealtime() + 59_999L) / 60_000L).coerceAtLeast(1L)
            return tx("$min dk kaldı", "$min min left")
        }
        return tx("Kapalı", "Off")
    }

    fun cancel() {
        handler.removeCallbacks(tick)
        endAt = 0L
        atTrackEnd = false
        val p = player
        if (p != null) {
            try {
                p.volume = 1f
                p.removeListener(endListener)
                if (p is ExoPlayer) p.pauseAtEndOfMediaItems = false
            } catch (e: Exception) {
            }
        }
        player = null
    }

    fun startMinutes(p: Player, minutes: Int) {
        cancel()
        player = p
        endAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        handler.post(tick)
    }

    fun startAtTrackEnd(p: Player) {
        cancel()
        player = p
        atTrackEnd = true
        p.addListener(endListener)
        if (p is ExoPlayer) p.pauseAtEndOfMediaItems = true
    }

    // Seçim sayfası (oynatıcıdaki hızlı ayarlardan açılır)
    fun showSheet(activity: Activity, ui: Ui, p: Player?) {
        if (p == null) {
            ui.toast(tx("Önce bir şarkı çal", "Play a song first"))
            return
        }
        val mins = intArrayOf(15, 30, 45, 60, 90)
        val items = ArrayList<String>()
        for (m in mins) items.add(tx("$m dakika", "$m minutes"))
        items.add(tx("Bu şarkı bitince", "At the end of this song"))
        if (active) items.add(tx("Zamanlayıcıyı kapat", "Turn timer off"))
        SheetDialog.Builder(activity, ui)
            .setTitle(tx("Uyku zamanlayıcı: ", "Sleep timer: ") + label())
            .setItems(Array<CharSequence>(items.size) { items[it] }) { _, i ->
                when {
                    i < mins.size -> {
                        startMinutes(p, mins[i])
                        ui.toast(tx("${mins[i]} dakika sonra duracak", "Will stop in ${mins[i]} minutes"))
                    }
                    i == mins.size -> {
                        startAtTrackEnd(p)
                        ui.toast(tx("Şarkı bitince duracak", "Will stop when this song ends"))
                    }
                    else -> {
                        cancel()
                        ui.toast(tx("Uyku zamanlayıcı kapatıldı", "Sleep timer turned off"))
                    }
                }
            }
            .create().show()
    }
}
