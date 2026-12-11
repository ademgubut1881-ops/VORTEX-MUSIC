package io.github.vortexmusic.player

import android.content.Context

// Ana ekran bölümlerinin sırası ve gizleme seçimi (Araçlar > Ana ekran bölümleri)
// Bölüm numaraları: 0 hızlı erişim, 1 son çalınanlar, 2 en çok dinlenenler,
// 3 unutulanlar, 4 son eklenenler, 5 albümlerin
object HomeSections {

    const val QUICK = 0
    const val ALBUMS = 5
    private val defaultOrder = listOf(0, 1, 2, 3, 4, 5)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("vortex_home", Context.MODE_PRIVATE)

    fun order(ctx: Context): List<Int> {
        val saved = prefs(ctx).getString("order", "") ?: ""
        val list = ArrayList<Int>()
        for (p in saved.split(",")) {
            val n = p.trim().toIntOrNull() ?: continue
            if (n in defaultOrder && !list.contains(n)) list.add(n)
        }
        // Eksik kalan bölümler sona eklenir
        for (n in defaultOrder) if (!list.contains(n)) list.add(n)
        return list
    }

    fun hidden(ctx: Context): Set<Int> {
        val saved = prefs(ctx).getString("hidden", "") ?: ""
        return saved.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    private fun save(ctx: Context, order: List<Int>, hidden: Set<Int>) {
        prefs(ctx).edit()
            .putString("order", order.joinToString(","))
            .putString("hidden", hidden.joinToString(","))
            .apply()
    }

    // SmartLists türü (1-4 bölümleri için)
    fun kindOf(id: Int): Int = when (id) {
        1 -> SmartLists.RECENT
        2 -> SmartLists.MOST_PLAYED
        3 -> SmartLists.FORGOTTEN
        else -> SmartLists.RECENTLY_ADDED
    }

    fun title(id: Int): String = when (id) {
        0 -> tx("Hızlı erişim", "Quick access")
        5 -> tx("Albümlerin", "Your albums")
        else -> SmartLists.titles[kindOf(id)]
    }

    fun entries(host: ToolHost): List<ToolEntry> = listOf(
        ToolEntry(
            tx("Ana ekran bölümleri", "Home sections"),
            tx("Bölümlerin sırasını değiştir, istemediğini gizle", "Reorder sections or hide the ones you don't want"),
            IconDrawable.SORT
        ) { showList(host) }
    )

    private fun showList(host: ToolHost) {
        val a = host.activity
        val order = order(a)
        val hid = hidden(a)
        val items = ArrayList<CharSequence>()
        for (id in order) {
            items.add((if (hid.contains(id)) "✗  " else "✓  ") + title(id) + if (hid.contains(id)) tx("  (gizli)", "  (hidden)") else "")
        }
        items.add(tx("Varsayılana döndür", "Reset to default"))
        SheetDialog.Builder(a, host.ui)
            .setTitle(tx("Ana ekran bölümleri", "Home sections"))
            .setItems(Array(items.size) { items[it] }) { _, i ->
                if (i < order.size) {
                    showItem(host, order[i])
                } else {
                    save(a, defaultOrder, emptySet())
                    refresh(host)
                    showList(host)
                }
            }
            .create().also { it.show(); DialogStyle.apply(it, host.ui) }
    }

    private fun showItem(host: ToolHost, id: Int) {
        val a = host.activity
        val order = ArrayList(order(a))
        val hid = HashSet(hidden(a))
        val pos = order.indexOf(id)
        val opts = ArrayList<CharSequence>()
        val acts = ArrayList<() -> Unit>()
        if (pos > 0) {
            opts.add(tx("Yukarı al", "Move up"))
            acts.add { order.removeAt(pos); order.add(pos - 1, id) }
        }
        if (pos < order.size - 1) {
            opts.add(tx("Aşağı al", "Move down"))
            acts.add { order.removeAt(pos); order.add(pos + 1, id) }
        }
        if (hid.contains(id)) {
            opts.add(tx("Göster", "Show"))
            acts.add { hid.remove(id) }
        } else {
            opts.add(tx("Gizle", "Hide"))
            acts.add { hid.add(id) }
        }
        SheetDialog.Builder(a, host.ui)
            .setTitle(title(id))
            .setItems(Array(opts.size) { opts[it] }) { _, i ->
                acts[i]()
                save(a, order, hid)
                refresh(host)
                showList(host)
            }
            .create().also { it.show(); DialogStyle.apply(it, host.ui) }
    }

    // Ana ekranı yeniden çizdir
    private fun refresh(host: ToolHost) {
        try {
            host.reloadData()
        } catch (e: Exception) {
        }
    }
}
