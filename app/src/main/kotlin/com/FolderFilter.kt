package io.github.vortexmusic.player

import android.content.Context
import android.os.Build
import android.provider.MediaStore

// Klasör seçimi: hangi klasörlerdeki şarkıların kitaplıkta görüneceğini seçersin.
// (WhatsApp sesleri, zil sesleri, bildirim sesleri karışmasın diye.)
// Dosyalar silinmez ya da taşınmaz, sadece kitaplıkta gizlenir. Seçim geri alınabilir.
object FolderFilter {

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("vortex_folders_filter", Context.MODE_PRIVATE)

    // Gizlenen klasörlerin yolları
    fun excluded(ctx: Context): Set<String> =
        prefs(ctx).getStringSet("excluded", emptySet())?.toSet() ?: emptySet()

    private fun save(ctx: Context, set: Set<String>) {
        prefs(ctx).edit().putStringSet("excluded", HashSet(set)).apply()
    }

    // Android 10 ve üstünde yol zaten klasördür ("Music/Albüm/"), eski sürümlerde dosya yoludur
    fun folderOf(path: String): String =
        if (path.endsWith("/")) path else path.substringBeforeLast('/', "")

    fun entries(host: ToolHost): List<ToolEntry> = listOf(
        ToolEntry(
            tx("Klasör seçimi", "Folder selection"),
            tx(
                "Hangi klasörlerin kitaplıkta görüneceğini seç",
                "Choose which folders show up in your library"
            ),
            IconDrawable.FOLDER
        ) { showSheet(host) }
    )

    // Telefondaki bütün müzik klasörleri ve içlerindeki şarkı sayısı
    private fun scanFolders(ctx: Context): Map<String, Int> {
        val out = java.util.TreeMap<String, Int>(String.CASE_INSENSITIVE_ORDER)
        val col = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }
        try {
            ctx.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(col),
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                null
            )?.use {
                while (it.moveToNext()) {
                    val f = folderOf(it.getString(0) ?: "")
                    out[f] = (out[f] ?: 0) + 1
                }
            }
        } catch (e: Exception) {
        }
        return out
    }

    fun showSheet(host: ToolHost) {
        val a = host.activity
        val ui = host.ui
        val folders = scanFolders(a)
        if (folders.isEmpty()) {
            ui.toast(tx("Müzik klasörü bulunamadı. Müzik iznini kontrol et.", "No music folders found. Check the music permission."))
            return
        }
        val hidden = excluded(a)
        val keys = ArrayList(folders.keys)
        val labels = Array<CharSequence>(keys.size) { i ->
            val name = if (keys[i].isEmpty()) tx("(Ana klasör)", "(Root)") else keys[i].trimEnd('/')
            val n = folders[keys[i]] ?: 0
            "$name · " + tx("$n şarkı", "$n songs")
        }
        val checked = BooleanArray(keys.size) { !hidden.contains(keys[it]) }
        SheetDialog.Builder(a, ui)
            .setTitle(tx("Kitaplıkta görünecek klasörler", "Folders shown in the library"))
            .setMultiChoiceItems(labels, checked, null)
            .setPositiveButton(tx("Kaydet", "Save")) { _, _ ->
                val nh = HashSet<String>()
                // Listede olmayan eski seçimler korunur
                for (h in hidden) if (!folders.containsKey(h)) nh.add(h)
                for (i in keys.indices) if (!checked[i]) nh.add(keys[i])
                save(a, nh)
                ui.toast(tx("Kaydedildi", "Saved"))
                PrivateLibrary.onChanged()
            }
            .setNegativeButton(tx("Vazgeç", "Cancel"), null)
            .create().also { it.show(); DialogStyle.apply(it, ui) }
    }
}
