package io.github.vortexmusic.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.math.abs

// Şarkı satırını sağa / sola kaydırma: sağa = klasöre ekle, sola = klasörden çıkar (sadece klasörün içinde).
// Şarkıyı telefondan ya da uygulamadan silmez. Kısa dokunma ve uzun basma eskisi gibi çalışır.
class SwipeRow(
    ctx: Context,
    private val ui: Ui,
    private val content: View,
    rightIcon: Int,          // sağa kaydırınca belirecek simge
    private val leftIcon: Int, // sola kaydırınca belirecek simge, -1 ise sola kaydırma kapalı
    private val onTap: () -> Unit,
    private val onLong: () -> Unit,
    private val onRight: () -> Unit,
    private val onLeft: () -> Unit,
    // Elle sıralama açıkken: basılı tutup yukarı/aşağı sürükle. onReorder satır sayısını (+ aşağı, - yukarı) verir
    private val reorder: Boolean = false,
    private val onReorder: (Int) -> Unit = {}
) : FrameLayout(ctx) {

    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop
    private val threshold = ui.dp(88)
    private val handler = Handler(Looper.getMainLooper())
    private val hintStart = ImageView(ctx)
    private val hintEnd = ImageView(ctx)

    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var longFired = false
    private var armed = false
    private var reordering = false

    private val longRun = Runnable {
        longFired = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        if (reorder) {
            // Satırı "kaldır": biraz büyür, parmakla birlikte hareket eder
            reordering = true
            parent?.requestDisallowInterceptTouchEvent(true)
            content.animate().scaleX(1.03f).scaleY(1.03f).setDuration(120).start()
            content.translationZ = ui.dp(8).toFloat()
        } else {
            onLong()
        }
    }

    private fun dropRow() {
        reordering = false
        content.translationZ = 0f
        content.animate().translationY(0f).scaleX(1f).scaleY(1f).setDuration(140).start()
    }

    init {
        layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val tint = ui.color(R.color.vortex_text)
        hintStart.setImageDrawable(ui.icon(rightIcon, tint, 26, false, false))
        hintStart.alpha = 0f
        addView(hintStart, LayoutParams(ui.dp(26), ui.dp(26)).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            marginStart = ui.dp(24)
        })
        if (leftIcon >= 0) {
            hintEnd.setImageDrawable(ui.icon(leftIcon, tint, 26, false, false))
        }
        hintEnd.alpha = 0f
        addView(hintEnd, LayoutParams(ui.dp(26), ui.dp(26)).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            marginEnd = ui.dp(24)
        })
        addView(content, LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.WRAP_CONTENT
        ))
    }

    private fun move(dx: Float) {
        // Kapalı yönde sadece çok küçük bir direnç göster
        val x = if (dx < 0f && leftIcon < 0) dx * 0.15f else dx
        content.translationX = x
        val p = (abs(x) / threshold.toFloat()).coerceIn(0f, 1f)
        hintStart.alpha = if (x > 0f) p else 0f
        hintEnd.alpha = if (x < 0f && leftIcon >= 0) p else 0f
        val scale = 0.8f + 0.4f * p
        hintStart.scaleX = scale
        hintStart.scaleY = scale
        hintEnd.scaleX = scale
        hintEnd.scaleY = scale
        val nowArmed = abs(x) >= threshold && !(x < 0f && leftIcon < 0)
        if (nowArmed && !armed) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        armed = nowArmed
    }

    private fun snapBack() {
        content.animate().translationX(0f).setDuration(160).start()
        hintStart.animate().alpha(0f).setDuration(160).start()
        hintEnd.animate().alpha(0f).setDuration(160).start()
        armed = false
    }

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean = false

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x
                downY = e.y
                dragging = false
                longFired = false
                handler.postDelayed(longRun, ViewConfiguration.getLongPressTimeout().toLong())
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - downX
                val dy = e.y - downY
                if (reordering) {
                    content.translationY = dy
                    return true
                }
                if (!dragging && !longFired && abs(dx) > slop * 2 && abs(dx) > abs(dy) * 1.6f) {
                    dragging = true
                    handler.removeCallbacks(longRun)
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (dragging) {
                    move(dx)
                } else if (abs(dy) > slop || abs(dx) > slop) {
                    handler.removeCallbacks(longRun)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longRun)
                if (reordering) {
                    val dy = e.y - downY
                    val h = content.height.coerceAtLeast(1)
                    dropRow()
                    if (abs(dy) < slop * 2) {
                        onLong()
                    } else {
                        val rows = Math.round(dy / h.toFloat())
                        if (rows != 0) onReorder(rows)
                    }
                    return true
                }
                if (dragging) {
                    val x = content.translationX
                    val fire = armed
                    snapBack()
                    if (fire) {
                        if (x > 0f) onRight() else onLeft()
                    }
                } else if (!longFired && abs(e.x - downX) <= slop * 2 && abs(e.y - downY) <= slop * 2) {
                    onTap()
                }
                dragging = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longRun)
                if (reordering) dropRow()
                if (dragging) snapBack()
                dragging = false
                return true
            }
        }
        return super.onTouchEvent(e)
    }
}
