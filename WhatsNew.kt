package io.github.vortexmusic.player

import android.app.AlertDialog

// Uygulama içi "Değişiklik tarihçesi": hangi sürümde ne değişti (Araçlar bölümünde)
object WhatsNewTool {

    fun entries(host: ToolHost): List<ToolEntry> = listOf(
        ToolEntry(
            tx("Değişiklik tarihçesi", "What's new"),
            tx("Hangi sürümde neler değişti", "What changed in each version"),
            IconDrawable.SCROLL
        ) { show(host) }
    )

    private fun text(): String = tx(
        // ---- Türkçe ----
        "SÜRÜM 1.1.0\n\n" +
            "Yeni\n" +
            "• Kulaklık profilleri: 600 kulaklık modeli uygulamayla birlikte gelir; modelini seç, düzeltme gücünü ayarla, hızlı ayarlardan aç/kapat (çevrimdışı)\n" +
            "• Uyku zamanlayıcı: 15-90 dakika ya da \"bu şarkı bitince\"; son 10 saniyede ses yavaşça kısılır (hızlı ayarlar)\n" +
            "• Şarkı sözleri: .lrc dosyasıyla şarkıyla birlikte akan sözler, ya da düz metin (çevrimdışı)\n" +
            "• Klasör seçimi: hangi klasörlerdeki şarkıların kitaplıkta görüneceğini sen seç (Araçlar)\n" +
            "• Telefondaki klasörler: klasörlere göre gez; şarkı sayısı, toplam süre, dosya tarihine göre sıra\n" +
            "• Yeni renk temaları, bulanık renk ve neon çizgileri (Görünüm)\n" +
            "• Hızlı ayarlarda: Yeni şarkıları tara, Yinelenen dosyalar, Şarkı sözleri, Uyku zamanlayıcı\n" +
            "• Gece Siyahı teması tam AMOLED siyahı\n" +
            "• Ayarlar ve Araçlar'da her satırın kendi simgesi var\n\n" +
            "Düzeltildi\n" +
            "• Gece Siyahı'nda seçili düğmelerde ve efekt kutularında yazı görünmüyordu\n" +
            "• Uygulamadan çıkıp yeni şarkı ekleyince liste kendiliğinden yenilenir (Android 11 ve üstü)\n" +
            "• Spektrum ve Spiral animasyonları müziğe göre daha sakin hareket eder\n\n" +
            "Kulaklık profilleri OPRA projesinin verisinden alınmıştır (CC BY-SA 4.0).\n\n" +
            "BETA 2\n\n" +
            "• Vortex Audio Engine: 10 bantlı ekolayzır, bas, genişlik, ses yükseltme, otomatik seviye, sınırlayıcı\n" +
            "• Saf mod ve EQ kilidi\n" +
            "• Material 3 tarzı arayüz, yeni oynatıcı ekranı, yenilenen kuyruk\n" +
            "• Vortex animasyonları, yeni açılış animasyonu\n" +
            "• Vortex klasörü (deneysel), kitaplık taraması\n" +
            "• Temalar: Adaçayı, Gece Siyahı, Kar Beyazı\n" +
            "• İngilizce arayüz\n\n" +
            "Ses motoru hâlâ geliştirilme aşamasında. Geri bildirimin bizim için çok değerli.\n\n" +
            "BETA 1 (6 Kasım)\n\n" +
            "İlk herkese açık sürüm.\n" +
            "• Telefondaki şarkıları listeleme ve arka planda çalma\n" +
            "• Kitaplık: Beğenilenler, sanatçılar, albümler, klasörler ve akıllı listeler\n" +
            "• Tam ekran oynatıcı: ileri, geri, karıştır, döngü, beğeni ve dalga şeklinde ilerleme çubuğu\n" +
            "• Neon mor Vortex teması, 4 sekmeli alt çubuk ve mini oynatıcı\n" +
            "• Arama ve son aramalar\n" +
            "• Dinleme sayacı ve istatistikler\n" +
            "• İnternetsiz, reklamsız, takipsiz",
        // ---- English ----
        "VERSION 1.1.0\n\n" +
            "New\n" +
            "• Headphone profiles: 600 headphone and earbud models come with the app; pick yours, set the correction strength, switch it on or off in quick settings (offline)\n" +
            "• Sleep timer: 15-90 minutes or \"at the end of this song\"; the sound fades out over the last 10 seconds (quick settings)\n" +
            "• Lyrics: synced lyrics from an .lrc file, or plain text (offline)\n" +
            "• Folder selection: choose which folders show up in the library (Tools)\n" +
            "• Folders on your phone: browse by folder; song count, total time, sorted by file date\n" +
            "• New color themes, blurred color and neon lines (Appearance)\n" +
            "• Quick settings now has: Scan for new songs, Duplicate files, Lyrics, Sleep timer\n" +
            "• Night Black theme is now true AMOLED black\n" +
            "• Every row in Settings and Tools has its own icon\n\n" +
            "Fixed\n" +
            "• Text was invisible on selected buttons and effect tiles in Night Black\n" +
            "• New songs appear when you return to the app (Android 11 and up)\n" +
            "• Spectrum and Swirl animations move calmer with the music\n\n" +
            "Headphone profiles are based on data from the OPRA project (CC BY-SA 4.0).\n\n" +
            "BETA 2\n\n" +
            "• Vortex Audio Engine: 10-band equalizer, bass, width, loudness, auto level, limiter\n" +
            "• Pure mode and EQ lock\n" +
            "• Material 3 style interface, new player screen, redesigned queue\n" +
            "• Vortex animations, new startup animation\n" +
            "• Vortex folder (experimental), library scan\n" +
            "• Themes: Sage, Night Black, Snow White\n" +
            "• English interface\n\n" +
            "The sound engine is still in development. Your feedback means a lot to us.\n\n" +
            "BETA 1 (Nov 6)\n\n" +
            "First public release.\n" +
            "• Lists and plays the songs on your phone, also in the background\n" +
            "• Library: Liked songs, artists, albums, folders and smart lists\n" +
            "• Full-screen player: next, previous, shuffle, repeat, like and a wave-shaped seek bar\n" +
            "• Neon purple Vortex theme, 4-tab bottom bar and mini player\n" +
            "• Search and recent searches\n" +
            "• Listening counter and statistics\n" +
            "• Offline, ad-free, no tracking"
    )

    fun show(host: ToolHost) {
        AlertDialog.Builder(host.activity, DialogStyle.theme())
            .setTitle(tx("Değişiklik tarihçesi", "What's new"))
            .setMessage(text())
            .setPositiveButton(tx("Tamam", "OK"), null)
            .create().also { it.show(); DialogStyle.apply(it, host.ui) }
    }
}
