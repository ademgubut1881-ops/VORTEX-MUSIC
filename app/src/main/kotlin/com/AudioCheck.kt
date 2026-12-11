package io.github.vortexmusic.player

import android.app.AlertDialog
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

// Ses doğrulama: Vortex ses işlemcisini yapay sinyallerle çevrimdışı sınar. Çalan müziğe ve ayarlarına dokunmaz.
// 1) Saf mod bit-doğru mu?  2) Düz ekolayzırda frekans cevabı düz mü?  3) Vuruşlu müzikte sinyal ne kadar değişiyor?
// Not: Bluetooth codec'ini ve kulaklığı ölçmez, sadece Vortex'in kendi işlemcisini ölçer.
@UnstableApi
object AudioCheckTool {

    private const val FS = 48000
    private const val CH = 2

    // Gizli araç: Ayarlar başlığına 7 kez dokununca "Ses çıkışı testi" ile birlikte açılır
    fun entries(host: ToolHost): List<ToolEntry> = if (!AudioTestTool.unlocked(host.activity)) emptyList() else listOf(
        ToolEntry(
            tx("Ses doğrulama", "Audio check"),
            tx(
                "Saf mod bit-doğru mu, ekolayzır sesi bozuyor mu? Sayıyla ölç",
                "Is Pure mode bit-exact, does the equalizer change the sound? Measure it"
            ),
            IconDrawable.EQ
        ) { start(host) }
    )

    private fun newProc(enc: Int): VortexEqProcessor {
        val p = VortexEqProcessor()
        p.configure(AudioProcessor.AudioFormat(FS, CH, enc))
        p.flush()
        return p
    }

    private fun db(v: Double): Double = 20.0 * log10(maxOf(v, 1e-9))

    // Tek kanallı sinyali iki kanala verip sol kanal çıkışını döndürür (float)
    private fun runFloat(p: VortexEqProcessor, input: FloatArray): FloatArray {
        val out = FloatArray(input.size)
        var idx = 0
        val block = 4096
        var pos = 0
        while (pos < input.size) {
            val n = minOf(block, input.size - pos)
            val buf = ByteBuffer.allocateDirect(n * CH * 4).order(ByteOrder.nativeOrder())
            for (i in 0 until n) {
                val v = input[pos + i]
                for (c in 0 until CH) buf.putFloat(v)
            }
            buf.flip()
            p.queueInput(buf)
            val o = p.output
            while (o.remaining() >= CH * 4 && idx < out.size) {
                out[idx++] = o.getFloat()
                for (c in 1 until CH) o.getFloat()
            }
            pos += n
        }
        return out
    }

    private fun rms(a: FloatArray, from: Int, to: Int): Double {
        var s = 0.0
        for (i in from until to) s += a[i].toDouble() * a[i]
        return sqrt(s / (to - from).coerceAtLeast(1))
    }

    private fun peak(a: FloatArray, from: Int, to: Int): Double {
        var m = 0.0
        for (i in from until to) if (abs(a[i]) > m) m = abs(a[i]).toDouble()
        return m
    }

    // 1) Saf mod: rastgele 16 bit ses verip çıkışın birebir aynı olup olmadığına bakar
    private fun bitExact(): Pair<Int, Int> {
        val p = newProc(C.ENCODING_PCM_16BIT)
        p.setParams(DoubleArray(VortexEqProcessor.BANDS), false, 0f, 0f, 0f, false)
        val frames = FS
        val bytes = ByteArray(frames * CH * 2)
        var seed = 12345L
        for (i in bytes.indices) {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            bytes[i] = (seed ushr 33).toByte()
        }
        var diff = 0
        var total = 0
        var pos = 0
        val block = 4096 * CH * 2
        while (pos < bytes.size) {
            val n = minOf(block, bytes.size - pos)
            val buf = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder())
            buf.put(bytes, pos, n)
            buf.flip()
            p.queueInput(buf)
            val o = p.output
            val got = ByteArray(o.remaining())
            o.get(got)
            for (i in got.indices) {
                total++
                if (pos + i >= bytes.size || got[i] != bytes[pos + i]) diff++
            }
            pos += n
        }
        return Pair(diff, total)
    }

    // 2) Düz ekolayzır (açık, hepsi sıfır): bazı frekanslarda kazanç sapması (dB)
    private fun flatResponse(): List<Pair<Int, Double>> {
        val res = ArrayList<Pair<Int, Double>>()
        for (f in VortexEqProcessor.FREQS) {
            val n = (FS * 0.6).toInt()
            val x = FloatArray(n) { (0.25 * sin(2.0 * PI * f * it / FS)).toFloat() }
            val p = newProc(C.ENCODING_PCM_FLOAT)
            p.setParams(DoubleArray(VortexEqProcessor.BANDS), true, 0f, 0f, 0f, false)
            val y = runFloat(p, x)
            val a = n / 2
            res.add(Pair(f, db(rms(y, a, n) / rms(x, a, n))))
        }
        return res
    }

    // 3) Vuruşlu yapay müzik: bas davulu, trampet benzeri gürültü ve hafif zemin
    private fun drumSignal(seconds: Int): FloatArray {
        val n = FS * seconds
        val x = FloatArray(n)
        var seed = 987654321L
        fun noise(): Double {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            return ((seed ushr 11).toDouble() / (1L shl 53).toDouble()) * 2.0 - 1.0
        }
        val beat = FS / 2
        for (i in 0 until n) {
            val t = (i % beat).toDouble() / FS
            val kick = 0.75 * sin(2.0 * PI * 55.0 * t) * exp(-t / 0.07)
            val t2 = ((i + beat / 2) % beat).toDouble() / FS
            val snare = 0.30 * noise() * exp(-t2 / 0.05)
            val bed = 0.05 * sin(2.0 * PI * 220.0 * i / FS) + 0.03 * sin(2.0 * PI * 880.0 * i / FS)
            x[i] = (kick + snare + bed).toFloat()
        }
        return x
    }

    private class DynResult(val name: String, val levelDb: Double, val peakDb: Double, val crestDb: Double)

    private fun dynamics(): List<DynResult> {
        val x = drumSignal(12)
        val a = FS * 9
        val b = FS * 12
        val inRms = rms(x, a, b)
        val inPeak = peak(x, a, b)
        val inCrest = db(inPeak) - db(inRms)
        val out = ArrayList<DynResult>()
        val zero = DoubleArray(VortexEqProcessor.BANDS)
        fun case(name: String, loud: Float, auto: Boolean) {
            val p = newProc(C.ENCODING_PCM_FLOAT)
            p.setParams(zero, true, 0f, loud, 0f, auto)
            val y = runFloat(p, x)
            val r = rms(y, a, b)
            val pk = peak(y, a, b)
            out.add(DynResult(name, db(r) - db(inRms), db(pk) - db(inPeak), (db(pk) - db(r)) - inCrest))
        }
        case(tx("Ekolayzır açık, hepsi sıfır", "Equalizer on, all zero"), 0f, false)
        case(tx("Otomatik seviye açık", "Auto level on"), 0f, true)
        case(tx("Ses yükseltme +6 dB", "Loudness boost +6 dB"), 6f, false)
        return out
    }

    private fun f1(v: Double): String = String.format(Locale.getDefault(), "%+.1f", v)

    private fun buildReport(): String {
        val sb = StringBuilder()
        val (diff, total) = bitExact()
        sb.append(tx("1) Saf mod", "1) Pure mode")).append('\n')
        if (diff == 0) {
            sb.append(tx("✓ Bit-doğru: işlemci sesi hiç değiştirmiyor ($total bayt aynı).", "✓ Bit-exact: the processor does not change the sound ($total bytes identical)."))
        } else {
            sb.append(tx("✗ $diff / $total bayt farklı. Saf mod sinyale dokunuyor!", "✗ $diff / $total bytes differ. Pure mode is touching the signal!"))
        }
        sb.append("\n")
        val hr = Headroom.db
        sb.append(
            tx(
                "Not: Bluetooth ses payı şu an $hr dB ve Saf modda da uygulanır. Bu test işlemciyi ölçer, payı değil.",
                "Note: Bluetooth headroom is currently $hr dB and also applies in Pure mode. This test measures the processor, not the headroom."
            )
        ).append("\n\n")

        val resp = flatResponse()
        val worst = resp.maxByOrNull { abs(it.second) }!!
        sb.append(tx("2) Düz ekolayzır frekans cevabı (açık, hepsi sıfır)", "2) Flat equalizer frequency response (on, all zero)")).append('\n')
        val mark = if (abs(worst.second) <= 0.5) "✓" else "⚠"
        sb.append(mark).append(' ')
            .append(tx("En büyük sapma: ", "Largest deviation: "))
            .append(f1(worst.second)).append(" dB (").append(worst.first).append(" Hz)\n")
        sb.append(resp.joinToString(" · ") { "${it.first}: ${f1(it.second)}" }).append(" dB\n\n")

        sb.append(tx("3) Vuruşlu müzikte sinyal ne kadar değişiyor?", "3) How much does the signal change on beat-heavy music?")).append('\n')
        sb.append(tx("(Saf moda göre fark. Vuruş sertliği = tepe ile ortalama seviye arasındaki fark.)", "(Difference from Pure mode. Punch = gap between peak and average level.)")).append('\n')
        for (r in dynamics()) {
            val warn = if (r.crestDb < -1.0) "⚠" else "✓"
            sb.append(warn).append(' ').append(r.name).append('\n')
            sb.append("   ").append(tx("Seviye ", "Level ")).append(f1(r.levelDb)).append(" dB · ")
                .append(tx("Tepe ", "Peak ")).append(f1(r.peakDb)).append(" dB · ")
                .append(tx("Vuruş sertliği ", "Punch ")).append(f1(r.crestDb)).append(" dB\n")
        }
        sb.append('\n')
        sb.append(
            tx(
                "⚠ işareti: vuruş sertliği 1 dB'den fazla azalmış, yani davul vuruşları yumuşamış demektir.\n\nBu testler yapay sinyalle yapılır. Bluetooth codec'ini ve kulaklığı ölçmez, sadece Vortex'in kendi işlemcisini ölçer.",
                "⚠ mark: punch dropped by more than 1 dB, meaning drum hits got softer.\n\nThese tests use synthetic signals. They do not measure the Bluetooth codec or the headphones, only Vortex's own processor."
            )
        )
        return sb.toString()
    }

    private fun start(host: ToolHost) {
        val a = host.activity
        host.ui.toast(tx("Ölçülüyor, birkaç saniye sürer...", "Measuring, this takes a few seconds..."))
        val main = Handler(Looper.getMainLooper())
        Thread {
            val text = try {
                buildReport()
            } catch (e: Throwable) {
                tx("Ölçüm yapılamadı: ", "Measurement failed: ") + (e.message ?: e.javaClass.simpleName)
            }
            main.post { show(a, host, text) }
        }.start()
    }

    private fun show(a: android.app.Activity, host: ToolHost, text: String) {
        val tv = TextView(a).apply {
            this.text = text
            textSize = 14f
            setTextColor(host.ui.color(R.color.vortex_text))
            setPadding(host.ui.dp(22), host.ui.dp(8), host.ui.dp(22), host.ui.dp(8))
        }
        val sv = ScrollView(a)
        sv.addView(tv)
        AlertDialog.Builder(a, DialogStyle.theme())
            .setTitle(tx("Ses doğrulama", "Audio check"))
            .setView(sv)
            .setPositiveButton(tx("Tamam", "OK"), null)
            .create().also { it.show(); DialogStyle.apply(it, host.ui) }
    }
}
