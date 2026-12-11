package io.github.vortexmusic.player

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.util.Locale

// Ekolayzır ekranı > Kulaklık düzeltme > "Kulaklık modelini seç"
// Arama çubuğu olan tek bir liste: marka ya da model yaz, profili aç, "Benim kulaklığım" olarak sakla.
// "Uygula" seçili profili Vortex ses motoruna gönderir (düzeltme gücüyle). Ses motoru: VortexEq.kt / Engine.kt.
// Veri: HeadphoneData.kt, HeadphoneData2.kt, HeadphoneData3.kt (OPRA, CC BY-SA 4.0; AutoEQ ve ölçüm kaynaklarına dayanır).
object HeadphoneTool {

    class Band(val type: String, val freq: Double, val gain: Double, val q: Double)

    class Profile(
        val id: String,
        val vendor: String,
        val name: String,
        val kind: String,
        val author: String,
        val details: String,
        val preamp: Double,
        val bands: List<Band>
    ) {
        // Arama için: harf ve rakam dışındakiler atılır ("wh ch720n" = "WH-CH720N")
        val key: String = norm(vendor + " " + name)
    }

    private fun norm(s: String): String = s.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    private val profiles: List<Profile> by lazy { parseAll() }

    private fun parseAll(): List<Profile> {
        val out = ArrayList<Profile>()
        for (line in HeadphoneData.lines + HeadphoneData2.lines + HeadphoneData3.lines) {
            try {
                val p = line.split("|")
                if (p.size < 8) continue
                val bands = ArrayList<Band>()
                for (b in p[7].split(";")) {
                    val f = b.split(",")
                    if (f.size < 4) continue
                    bands.add(Band(f[0], f[1].toDouble(), f[2].toDouble(), f[3].toDouble()))
                }
                out.add(Profile(p[0], p[1], p[2], p[3], p[4], p[5], p[6].toDoubleOrNull() ?: 0.0, bands))
            } catch (e: Exception) {
                // Bozuk satır atlanır
            }
        }
        out.sortWith(compareBy({ it.vendor.lowercase(Locale.ROOT) }, { it.name.lowercase(Locale.ROOT) }))
        return out
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("vortex_headphones", Context.MODE_PRIVATE)

    private fun selected(ctx: Context): Profile? {
        val id = prefs(ctx).getString("selected", "") ?: ""
        if (id.isEmpty()) return null
        return profiles.firstOrNull { it.id == id }
    }

    // Seçili profil gerçekten sese uygulanıyor mu?
    private fun isApplied(ctx: Context): Boolean {
        val fx = AudioFxController.current
        return fx != null && fx.profileOn && selected(ctx) != null
    }

    // Profilin süzgeçlerini ses motorunun anladığı metne çevirir: "tür,frekans,dB,Q;..." (0 tepe, 1 alçak raf, 2 yüksek raf)
    private fun bandsText(p: Profile): String =
        p.bands.joinToString(";") { b ->
            val kind = when (b.type) { "ls" -> 1; "hs" -> 2; else -> 0 }
            String.format(Locale.US, "%d,%.2f,%.2f,%.3f", kind, b.freq, b.gain, b.q)
        }

    // Hızlı ayarlar satırı: "Kulaklık profili: açık/kapalı" (seçili profil yoksa listeyi açar)
    fun quickLabel(ctx: Context): String {
        val cur = selected(ctx) ?: return tx("Kulaklık profili: seç", "Headphone profile: choose")
        return tx("Kulaklık profili: ", "Headphone profile: ") +
            (if (isApplied(ctx)) tx("açık", "on") else tx("kapalı", "off")) + " · " + cur.name
    }

    fun quickToggle(activity: Activity, ui: Ui) {
        val cur = selected(activity)
        val fx = AudioFxController.current
        if (cur == null) {
            open(activity, ui) { }
            return
        }
        if (fx == null) {
            android.widget.Toast.makeText(
                activity,
                tx("Ses motoru henüz hazır değil, birkaç saniye sonra tekrar dene.", "The audio engine is not ready yet, try again in a few seconds."),
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        val turnOn = !fx.profileOn
        fx.setHeadphoneProfile(bandsText(cur), turnOn)
        android.widget.Toast.makeText(
            activity,
            if (turnOn) tx("Kulaklık profili açık: ", "Headphone profile on: ") + cur.vendor + " " + cur.name
            else tx("Kulaklık profili kapalı", "Headphone profile off"),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    // Ekolayzır ekranındaki düğmenin yazısı
    fun pillLabel(ctx: Context): String {
        val cur = selected(ctx)
        return if (cur != null) (if (isApplied(ctx)) tx("Uygulanıyor: ", "Applied: ") else tx("Kulaklığım: ", "My headphones: ")) + cur.vendor + " " + cur.name
        else tx("Kulaklık modelini seç", "Pick your headphone model")
    }

    // Ayarlar ekranındaki satırın alt yazısı
    fun settingsSubtitle(ctx: Context): String {
        val cur = selected(ctx)
        return if (cur != null) {
            (if (isApplied(ctx)) tx("Uygulanıyor: ", "Applied: ") else tx("Seçili: ", "Selected: ")) + cur.vendor + " " + cur.name
        } else tx("Modelini seç ve sese uygula", "Pick your model and apply it to the sound")
    }

    private fun kindText(k: String): String = when (k) {
        "over_the_ear" -> tx("Kulak üstü (over-ear)", "Over-ear")
        "on_ear" -> tx("Kulak üstü (on-ear)", "On-ear")
        "in_ear" -> tx("Kulak içi", "In-ear")
        "earbuds" -> tx("Kulak içi (earbud)", "Earbuds")
        else -> k
    }

    private fun typeText(t: String): String = when (t) {
        "ls" -> tx("alçak raf", "low shelf")
        "hs" -> tx("yüksek raf", "high shelf")
        "lp" -> tx("alçak geçiren", "low pass")
        else -> tx("tepe/çukur", "peak/dip")
    }

    private fun db(v: Double): String = String.format(Locale.getDefault(), "%+.1f dB", v)

    // Kart satırlı, arama çubuklu liste. Üstteki üç kart hem sayı gösterir hem filtre olur.
    private fun isInEar(p: Profile) = p.kind == "in_ear" || p.kind == "earbuds"

    private fun shortKind(p: Profile): String =
        if (isInEar(p)) tx("Kulak içi", "In-ear") else tx("Kulak üstü", "Over-ear")

    private fun card(ui: Ui, active: Boolean): GradientDrawable = GradientDrawable().apply {
        cornerRadius = ui.dp(14).toFloat()
        setColor(ui.color(R.color.vortex_surface))
        setStroke(ui.dp(if (active) 2 else 1), if (active) ui.color(R.color.vortex_purple) else ui.mix(ui.color(R.color.vortex_surface), ui.color(R.color.vortex_text), 0.12f))
    }

    fun open(activity: Activity, ui: Ui, onChange: () -> Unit) {
        val shown = ArrayList<Profile>(profiles)
        var dlg: AlertDialog? = null
        var filter = 0   // 0 tümü, 1 kulak içi, 2 kulak üstü
        var query = ""
        val mine = selected(activity)

        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(4))
        }

        // Üç sayı kartı = filtre
        val counts = intArrayOf(profiles.size, profiles.count { isInEar(it) }, profiles.count { !isInEar(it) })
        val labels = arrayOf(tx("Tümü", "All"), tx("Kulak içi", "In-ear"), tx("Kulak üstü", "Over-ear"))
        val statRow = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        val statViews = ArrayList<LinearLayout>()
        lateinit var refresh: () -> Unit
        for (i in 0..2) {
            val c = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(ui.dp(6), ui.dp(10), ui.dp(6), ui.dp(10))
                background = card(ui, i == 0)
                setOnClickListener {
                    filter = i
                    for (j in statViews.indices) statViews[j].background = card(ui, j == filter)
                    refresh()
                }
            }
            c.addView(TextView(activity).apply {
                text = counts[i].toString()
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(ui.color(R.color.vortex_text))
            })
            c.addView(TextView(activity).apply {
                text = labels[i]
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(ui.color(R.color.vortex_text_secondary))
            })
            statViews.add(c)
            statRow.addView(c, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i > 0) leftMargin = ui.dp(8)
            })
        }
        box.addView(statRow)

        if (mine != null) {
            box.addView(TextView(activity).apply {
                text = tx("Uygulanıyor: ", "Applied: ") + mine.vendor + " " + mine.name
                textSize = 14f
                setTextColor(ui.color(R.color.vortex_purple))
                setPadding(ui.dp(4), ui.dp(12), ui.dp(4), ui.dp(2))
                setCompoundDrawablesRelativeWithIntrinsicBounds(
                    IconDrawable(IconDrawable.PIN, ui.color(R.color.vortex_purple), ui.dp(18)), null, null, null
                )
                compoundDrawablePadding = ui.dp(8)
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener {
                    dlg?.dismiss()
                    showDetail(activity, ui, mine, onChange)
                }
            })
        }

        val search = EditText(activity).apply {
            hint = tx("Marka veya model ara", "Search brand or model")
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setTextColor(ui.color(R.color.vortex_text))
            setHintTextColor(ui.color(R.color.vortex_text_secondary))
        }
        box.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = ui.dp(6)
        })

        val empty = TextView(activity).apply {
            text = tx("Sonuç yok. Başka bir yazılışla dene.", "No results. Try another spelling.")
            textSize = 14f
            setTextColor(ui.color(R.color.vortex_text_secondary))
            setPadding(ui.dp(4), ui.dp(14), ui.dp(4), ui.dp(14))
            visibility = View.GONE
        }
        box.addView(empty)

        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = shown.size
            override fun getItem(position: Int): Any = shown[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val p = shown[position]
                val wrap = FrameLayout(activity).apply { setPadding(0, ui.dp(4), 0, ui.dp(4)) }
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
                    background = card(ui, mine != null && mine.id == p.id)
                }
                val left = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
                left.addView(TextView(activity).apply {
                    text = p.name
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(ui.color(R.color.vortex_text))
                    if (mine != null && mine.id == p.id) {
                        setCompoundDrawablesRelativeWithIntrinsicBounds(
                            IconDrawable(IconDrawable.PIN, ui.color(R.color.vortex_purple), ui.dp(16)), null, null, null
                        )
                        compoundDrawablePadding = ui.dp(6)
                    }
                })
                left.addView(TextView(activity).apply {
                    text = p.vendor
                    textSize = 12f
                    setTextColor(ui.color(R.color.vortex_text_secondary))
                })
                row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                val right = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.END
                }
                right.addView(TextView(activity).apply {
                    text = shortKind(p)
                    textSize = 11f
                    setTextColor(ui.color(R.color.vortex_text))
                    background = ui.pillBackground(false)
                    setPadding(ui.dp(10), ui.dp(3), ui.dp(10), ui.dp(3))
                })
                right.addView(TextView(activity).apply {
                    text = db(p.preamp)
                    textSize = 11f
                    gravity = Gravity.END
                    setTextColor(ui.color(R.color.vortex_text_secondary))
                    setPadding(0, ui.dp(4), 0, 0)
                })
                row.addView(right)
                wrap.addView(row, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                return wrap
            }
        }
        val list = ListView(activity).apply {
            this.adapter = adapter
            divider = null
            isVerticalScrollBarEnabled = false
            setOnItemClickListener { _, _, pos, _ ->
                val p = shown[pos]
                dlg?.dismiss()
                showDetail(activity, ui, p, onChange)
            }
        }
        box.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(300)))

        box.addView(TextView(activity).apply {
            text = tx("Kaynak ve lisans", "Source and license")
            textSize = 13f
            setTextColor(ui.color(R.color.vortex_text_secondary))
            setPadding(ui.dp(4), ui.dp(12), ui.dp(4), ui.dp(4))
            setOnClickListener { showSource(activity, ui) }
        })

        refresh = {
            val words = query.trim().split(Regex("\\s+")).map { norm(it) }.filter { it.isNotEmpty() }
            shown.clear()
            for (p in profiles) {
                val okKind = filter == 0 || (filter == 1 && isInEar(p)) || (filter == 2 && !isInEar(p))
                if (okKind && words.all { p.key.contains(it) }) shown.add(p)
            }
            adapter.notifyDataSetChanged()
            empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString() ?: ""
                refresh()
            }
        })

        dlg = AlertDialog.Builder(activity, DialogStyle.theme())
            .setTitle(tx("Kulaklık modelini seç", "Pick your headphone model"))
            .setView(box)
            .setNegativeButton(tx("Kapat", "Close"), null)
            .create().also { it.show(); DialogStyle.apply(it, ui) }
    }

    // Profil ayrıntısı: üstte sade bilgi, "Ayrıntıları göster" anahtarıyla filtre tablosu açılır
    private fun showDetail(activity: Activity, ui: Ui, p: Profile, onChange: () -> Unit) {
        val fxNow = AudioFxController.current
        val isMine = (prefs(activity).getString("selected", "") ?: "") == p.id && fxNow != null && fxNow.profileOn
        val colText = ui.color(R.color.vortex_text)
        val colSub = ui.color(R.color.vortex_text_secondary)

        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(22), ui.dp(8), ui.dp(22), ui.dp(8))
        }

        fun line(text: String, sub: Boolean = false, size: Float = 14f): TextView = TextView(activity).apply {
            this.text = text
            textSize = size
            setTextColor(if (sub) colSub else colText)
            setPadding(0, ui.dp(2), 0, ui.dp(2))
        }

        box.addView(line(tx("Üretici: ", "Maker: ") + p.vendor))
        box.addView(line(tx("Tür: ", "Type: ") + kindText(p.kind)))
        box.addView(
            line(
                tx("Profili hazırlayan: ", "Profile by: ") + p.author +
                    (if (p.details.isNotEmpty()) " · " + p.details else "")
            )
        )

        // Filtre tablosu (varsayılan kapalı)
        val details = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, ui.dp(6), 0, 0)
        }

        fun cell(text: String, w: Float, head: Boolean, end: Boolean = false): TextView = TextView(activity).apply {
            this.text = text
            textSize = 13f
            setTextColor(if (head) colSub else colText)
            if (end) gravity = Gravity.END
            setPadding(0, ui.dp(3), 0, ui.dp(3))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w)
        }

        fun tableRow(a: String, b: String, c: String, d: String, head: Boolean): LinearLayout =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(cell(a, 1.0f, head))
                addView(cell(b, 1.1f, head, true))
                addView(cell(c, 0.7f, head, true))
                addView(cell(d, 1.5f, head, true))
            }

        details.addView(
            CurveView(activity, p.bands, ui.color(R.color.vortex_purple), ui.color(R.color.vortex_text_secondary), ui.density),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(150))
        )
        details.addView(line(tx("Ön kazanç: ", "Preamp: ") + db(p.preamp)))
        details.addView(line(tx("Filtre sayısı: ", "Filters: ") + p.bands.size))
        details.addView(
            tableRow(tx("Frekans", "Freq"), tx("Kazanç", "Gain"), "Q", tx("Tür", "Type"), true).apply {
                setPadding(0, ui.dp(8), 0, 0)
            }
        )
        for (b in p.bands.sortedBy { it.freq }) {
            details.addView(
                tableRow(
                    String.format(Locale.getDefault(), "%.0f Hz", b.freq),
                    db(b.gain),
                    String.format(Locale.getDefault(), "%.2f", b.q),
                    typeText(b.type),
                    false
                )
            )
        }

        val showDetails = prefs(activity).getBoolean("details", false)
        details.visibility = if (showDetails) View.VISIBLE else View.GONE

        val sw = Switch(activity).apply {
            text = tx("Ayrıntıları göster", "Show details")
            textSize = 14f
            setTextColor(colText)
            setPadding(0, ui.dp(14), 0, ui.dp(6))
            isChecked = showDetails
            setOnCheckedChangeListener { _, on ->
                details.visibility = if (on) View.VISIBLE else View.GONE
                prefs(activity).edit().putBoolean("details", on).apply()
            }
        }
        box.addView(sw)
        box.addView(details)

        // Düzeltme gücü: profilin ne kadarının uygulanacağı (%50 ile başlar, kulağına göre ayarla)
        val strengthLabel = line("", false, 14f).apply { setPadding(0, ui.dp(16), 0, 0) }
        val startStrength = fxNow?.profileStrength ?: 50
        fun strengthText(v: Int): String = tx("Düzeltme gücü: %" + v, "Correction strength: " + v + "%")
        strengthLabel.text = strengthText(startStrength)
        box.addView(strengthLabel)
        val seek = SeekBar(activity).apply {
            max = 100
            progress = startStrength
            setPadding(ui.dp(4), ui.dp(6), ui.dp(4), ui.dp(6))
            // Oynatıcıdaki dalga çubuklu ilerleme çubuğuyla aynı stil (sabit desen, müziğe tepki vermez)
            val wave = WaveBarsDrawable(
                ui.color(R.color.vortex_purple), ui.color(R.color.vortex_surface_light),
                ui.dp(3).toFloat(), ui.dp(2).toFloat(), ui.dp(36)
            )
            wave.seed = 7
            progressDrawable = wave
            progressTintList = android.content.res.ColorStateList.valueOf(ui.color(R.color.vortex_purple))
            thumbTintList = android.content.res.ColorStateList.valueOf(ui.color(R.color.vortex_blue))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    strengthLabel.text = strengthText(value)
                    if (fromUser) AudioFxController.current?.changeProfileStrength(value)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(seek)
        box.addView(
            line(
                tx(
                    "Profil, kulaklığının sesini dengeli bir hedefe yaklaştırır. %50 ile başla, ses fazla değişirse azalt. Ekolayzır kapalıyken de çalışır, Saf modda kapalıdır.",
                    "The profile moves your headphones' sound toward a balanced target. Start at 50%, lower it if the sound changes too much. It works with the equalizer off and is off in Pure mode."
                ),
                true, 13f
            ).apply { setPadding(0, ui.dp(8), 0, 0) }
        )

        val sv = ScrollView(activity)
        sv.addView(box)
        AlertDialog.Builder(activity, DialogStyle.theme())
            .setTitle(p.vendor + " " + p.name)
            .setView(sv)
            .setPositiveButton(
                if (isMine) tx("Kaldır", "Remove") else tx("Uygula", "Apply")
            ) { _, _ ->
                val fx = AudioFxController.current
                if (fx == null) {
                    android.widget.Toast.makeText(
                        activity,
                        tx("Ses motoru henüz hazır değil, birkaç saniye sonra tekrar dene.", "The audio engine is not ready yet, try again in a few seconds."),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                } else if (isMine) {
                    prefs(activity).edit().putString("selected", "").apply()
                    fx.setHeadphoneProfile("", false)
                    android.widget.Toast.makeText(
                        activity, tx("Profil kaldırıldı", "Profile removed"), android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    prefs(activity).edit().putString("selected", p.id).apply()
                    fx.setHeadphoneProfile(bandsText(p), true)
                    android.widget.Toast.makeText(
                        activity,
                        tx("Uygulandı: ", "Applied: ") + p.vendor + " " + p.name + " · " +
                            tx("güç %" + fx.profileStrength, "strength " + fx.profileStrength + "%"),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                onChange()
            }
            .setNeutralButton(tx("Liste", "List")) { _, _ -> open(activity, ui, onChange) }
            .setNegativeButton(tx("Kapat", "Close"), null)
            .create().also { it.show(); DialogStyle.apply(it, ui) }
    }

    // Kaynak ve lisans
    private fun showSource(activity: Activity, ui: Ui) {
        val tv = TextView(activity).apply {
            text = tx(
                "Kulaklık profilleri OPRA veritabanından alınmıştır (opra-project, github.com/opra-project/OPRA).\n\n" +
                    "OPRA verileri CC BY-SA 4.0 lisanslıdır. Veriler AutoEQ projesine ve ölçüm kaynaklarına (ör. RTINGS) dayanır. " +
                    "Her profilin hazırlayanı, profilin ayrıntı ekranında yazar.\n\n" +
                    "Bu uygulamadaki liste OPRA'nın küçük bir seçimidir. Profiller bir tavsiyedir; son karar kulağındadır.",
                "Headphone profiles come from the OPRA database (opra-project, github.com/opra-project/OPRA).\n\n" +
                    "OPRA data is licensed under CC BY-SA 4.0. The data is based on the AutoEQ project and measurement sources (e.g. RTINGS). " +
                    "The author of each profile is shown on its detail screen.\n\n" +
                    "The list in this app is a small selection from OPRA. Profiles are a suggestion; your ears decide."
            )
            textSize = 14f
            setTextColor(ui.color(R.color.vortex_text))
            setPadding(ui.dp(22), ui.dp(8), ui.dp(22), ui.dp(8))
        }
        val sv = ScrollView(activity)
        sv.addView(tv)
        AlertDialog.Builder(activity, DialogStyle.theme())
            .setTitle(tx("Kaynak ve lisans", "Source and license"))
            .setView(sv)
            .setPositiveButton(tx("Tamam", "OK"), null)
            .create().also { it.show(); DialogStyle.apply(it, ui) }
    }
}


// Profilin düzeltme eğrisi: 20 Hz - 20 kHz, dB cinsinden (RBJ ikinci derece filtre formülleri)
class CurveView(
    ctx: Context,
    private val bands: List<HeadphoneTool.Band>,
    private val lineColor: Int,
    private val gridColor: Int,
    private val d: Float
) : View(ctx) {

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * d
        color = lineColor
        strokeJoin = Paint.Join.ROUND
    }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
        color = gridColor
        alpha = 70
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = gridColor
        textSize = 10f * d
    }
    private val path = Path()

    private fun bandDb(b: HeadphoneTool.Band, f: Double): Double {
        val fs = 48000.0
        if (b.type == "lp") return 0.0
        val a = Math.pow(10.0, b.gain / 40.0)
        val w0 = 2.0 * Math.PI * b.freq / fs
        val cw = Math.cos(w0)
        val alpha = Math.sin(w0) / (2.0 * b.q)
        val sq = 2.0 * Math.sqrt(a) * alpha
        val b0: Double; val b1: Double; val b2: Double
        val a0: Double; val a1: Double; val a2: Double
        when (b.type) {
            "ls" -> {
                b0 = a * ((a + 1) - (a - 1) * cw + sq)
                b1 = 2 * a * ((a - 1) - (a + 1) * cw)
                b2 = a * ((a + 1) - (a - 1) * cw - sq)
                a0 = (a + 1) + (a - 1) * cw + sq
                a1 = -2 * ((a - 1) + (a + 1) * cw)
                a2 = (a + 1) + (a - 1) * cw - sq
            }
            "hs" -> {
                b0 = a * ((a + 1) + (a - 1) * cw + sq)
                b1 = -2 * a * ((a - 1) + (a + 1) * cw)
                b2 = a * ((a + 1) + (a - 1) * cw - sq)
                a0 = (a + 1) - (a - 1) * cw + sq
                a1 = 2 * ((a - 1) - (a + 1) * cw)
                a2 = (a + 1) - (a - 1) * cw - sq
            }
            else -> {
                b0 = 1 + alpha * a
                b1 = -2 * cw
                b2 = 1 - alpha * a
                a0 = 1 + alpha / a
                a1 = -2 * cw
                a2 = 1 - alpha / a
            }
        }
        val w = 2.0 * Math.PI * f / fs
        val c1 = Math.cos(w)
        val c2 = Math.cos(2 * w)
        val num = b0 * b0 + b1 * b1 + b2 * b2 + 2 * (b0 * b1 + b1 * b2) * c1 + 2 * b0 * b2 * c2
        val den = a0 * a0 + a1 * a1 + a2 * a2 + 2 * (a0 * a1 + a1 * a2) * c1 + 2 * a0 * a2 * c2
        if (num <= 0.0 || den <= 0.0) return 0.0
        return 10.0 * Math.log10(num / den)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val padL = 30f * d
        val padR = 10f * d
        val padT = 10f * d
        val padB = 20f * d
        val pw = w - padL - padR
        val ph = h - padT - padB

        val n = 120
        val ys = DoubleArray(n + 1)
        var maxAbs = 0.0
        for (i in 0..n) {
            val f = 20.0 * Math.pow(1000.0, i.toDouble() / n)   // 20 Hz ... 20 kHz
            var s = 0.0
            for (b in bands) s += bandDb(b, f)
            ys[i] = s
            if (Math.abs(s) > maxAbs) maxAbs = Math.abs(s)
        }
        val range = Math.min(18.0, Math.max(6.0, Math.ceil(maxAbs / 3.0) * 3.0))

        fun yOf(db: Double): Float = (padT + ph * (0.5 - db / (2 * range))).toFloat()
        fun xOf(f: Double): Float = (padL + pw * (Math.log10(f / 20.0) / 3.0)).toFloat()

        // Izgara: 0 dB, üst ve alt sınır, 100 Hz / 1 kHz / 10 kHz
        canvas.drawLine(padL, yOf(0.0), padL + pw, yOf(0.0), grid)
        canvas.drawLine(padL, yOf(range), padL + pw, yOf(range), grid)
        canvas.drawLine(padL, yOf(-range), padL + pw, yOf(-range), grid)
        for (f in doubleArrayOf(100.0, 1000.0, 10000.0)) {
            canvas.drawLine(xOf(f), padT, xOf(f), padT + ph, grid)
        }
        canvas.drawText("+" + range.toInt(), 4f * d, yOf(range) + 4f * d, label)
        canvas.drawText("0", 4f * d, yOf(0.0) + 4f * d, label)
        canvas.drawText("-" + range.toInt(), 4f * d, yOf(-range) + 4f * d, label)
        canvas.drawText("100", xOf(100.0) - 8f * d, h - 5f * d, label)
        canvas.drawText("1k", xOf(1000.0) - 5f * d, h - 5f * d, label)
        canvas.drawText("10k", xOf(10000.0) - 8f * d, h - 5f * d, label)

        path.reset()
        for (i in 0..n) {
            val f = 20.0 * Math.pow(1000.0, i.toDouble() / n)
            val x = xOf(f)
            val y = yOf(Math.max(-range, Math.min(range, ys[i])))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, line)
    }
}
