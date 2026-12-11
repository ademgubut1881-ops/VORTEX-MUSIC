package io.github.vortexmusic.player

import android.app.Activity
import android.content.Context

// Klasörler sayfası: sıralama ölçütü ve sabitleme.
// Sabitlenen klasörler her sıralamada en üstte kalır ve ana ekrandaki Hızlı erişim'de görünür.
object FolderOrder {

    const val M_NAME = 0
    const val M_COUNT = 1
    const val M_TIME = 2
    const val M_NEWEST = 3

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("vortex_folder_order", Context.MODE_PRIVATE)

    fun mode(ctx: Context): Int = prefs(ctx).getInt("mode", M_NAME).coerceIn(0, 3)

    private fun setMode(ctx: Context, m: Int) {
        prefs(ctx).edit().putInt("mode", m).apply()
    }

    fun labels(): Array<String> = arrayOf(
        tx("Ada göre (A-Z)", "By name (A-Z)"),
        tx("Şarkı sayısına göre", "By song count"),
        tx("Toplam süreye göre", "By total time"),
        tx("Son eklenen şarkıya göre", "By newest song")
    )

    fun modeLabel(m: Int): String = labels()[m.coerceIn(0, 3)]

    // Sabitlenen klasörler, sabitlenme sırasıyla
    fun pinned(ctx: Context): List<String> {
        val s = prefs(ctx).getString("pinned", "") ?: ""
        return s.split("\n").filter { it.isNotEmpty() }
    }

    private fun savePinned(ctx: Context, list: List<String>) {
        prefs(ctx).edit().putString("pinned", list.joinToString("\n")).apply()
    }

    fun isPinned(ctx: Context, name: String): Boolean = pinned(ctx).contains(name)

    fun togglePin(ctx: Context, name: String): Boolean {
        val list = ArrayList(pinned(ctx))
        val now = if (list.contains(name)) {
            list.remove(name)
            false
        } else {
            list.add(name)
            true
        }
        savePinned(ctx, list)
        return now
    }

    // Silinen klasörlerin sabitlemesini temizler
    fun prune(ctx: Context, existing: Set<String>) {
        val list = pinned(ctx)
        val kept = list.filter { existing.contains(it) }
        if (kept.size != list.size) savePinned(ctx, kept)
    }

    // Klasör yeniden adlandırılınca sabitleme adını da güncelle
    fun rename(ctx: Context, old: String, new: String) {
        val list = pinned(ctx).map { if (it == old) new else it }
        savePinned(ctx, list)
    }

    // Sabitlenenler önce, kalanlar seçili ölçüte göre
    fun sorted(
        ctx: Context,
        names: Collection<String>,
        count: (String) -> Int,
        duration: (String) -> Long,
        newest: (String) -> Long
    ): List<String> {
        val pins = pinned(ctx).filter { names.contains(it) }
        val rest = names.filter { !pins.contains(it) }
        val ordered = when (mode(ctx)) {
            M_COUNT -> rest.sortedWith(compareByDescending<String> { count(it) }.thenBy { it.lowercase() })
            M_TIME -> rest.sortedWith(compareByDescending<String> { duration(it) }.thenBy { it.lowercase() })
            M_NEWEST -> rest.sortedWith(compareByDescending<String> { newest(it) }.thenBy { it.lowercase() })
            else -> rest.sortedBy { it.lowercase() }
        }
        return pins + ordered
    }

    fun showSortSheet(activity: Activity, ui: Ui, onDone: () -> Unit) {
        val cur = mode(activity)
        val l = labels()
        val items = Array<CharSequence>(l.size) { (if (it == cur) "✓  " else "      ") + l[it] }
        SheetDialog.Builder(activity, ui)
            .setTitle(tx("Klasörleri sırala", "Sort folders"))
            .setItems(items) { _, i ->
                setMode(activity, i)
                onDone()
            }
            .create().also { it.show(); DialogStyle.apply(it, ui) }
    }
}
