# Changelog / Güncelleme notları

English first, Türkçe aşağıda.

## 1.1.0

### New
- **Headphone profiles:** 600 headphone and earbud models come with the app (no internet needed). Pick your model, set the correction strength and switch it on or off from quick settings
- **Sleep timer:** 15-90 minutes or "at the end of this song"; the sound fades out over the last 10 seconds
- **Lyrics:** synced lyrics from an `.lrc` file, or plain text, fully offline
- **Folder selection:** choose which folders show up in your library
- **Folders on your phone:** browse by folder, with song count, total time and sorting by file date
- **New color themes**, blurred color and neon lines (Appearance)
- Quick settings now has: scan for new songs, duplicate files, lyrics and sleep timer
- Night Black theme is now true AMOLED black
- Every row in Settings and Tools has its own icon

### Fixed
- Text was invisible on selected buttons and effect tiles in Night Black
- New songs now appear when you return to the app (Android 11 and up)
- Spectrum and Swirl animations move calmer with the music

### Credits
- Headphone profiles are based on data from the [OPRA](https://github.com/opra-project/OPRA) project, licensed CC BY-SA 4.0

---

## Beta 2

### New
- **Vortex Audio Engine:** our own audio processing with a 10-band equalizer, harmonic bass, stereo width, loudness boost, automatic volume leveling and a limiter
- **Pure mode** (bypasses all effects) and **EQ lock** (no accidental slider moves)
- **Material 3 style interface**, built without an extra library: bottom sheets instead of dialogs, rounded tonal surfaces, a new bottom bar
- **Quick settings** sheet on the player screen (gear button): playback speed, add to folder, equalizer, animation settings and all settings
- **New player screen layout:** big round play button, round shuffle and repeat buttons, like heart next to the song title; the play button and wave bar are always Vortex purple while the background follows the cover
- **Queue redesign:** cover art, swipe to remove, hold and drag to reorder, opens from the bottom of the player with a smooth slide
- **Vortex animation:** new Drop style, a spiral Swirl, rainbow color; older styles were hidden from the list to keep it short
- **Themes:** Sage, Night Black and Snow White; the light/dark/system mode choice and system colors were removed
- **Vortex folder (experimental):** your own folder, kept out of the gallery. It has its own row at the bottom of the library and no longer mixes into All songs, Artists or Albums
- **Library scan:** rescan the Vortex folder by hand or automatically when the app opens (quick settings and Settings)
- **Pure mode card** with an animated icon: a wavy line turns straight when effects are bypassed
- **EQ lock button:** a round lock on the audio screen; locking fades the screen
- New **startup animation**: the VORTEX letters are pulled into the V
- English interface (Turkish / English / System)
- Artist grouping, artist separators, smart sorting, custom covers, duplicate finder, backup and restore, listening statistics

### Improved
- The "next" button loads all songs when the queue has only one song
- Bluetooth output now has a small fixed **-2 dB headroom** (it was -5 dB in testing, which felt too quiet next to other players). Lowering it still leaves room for Bluetooth codecs
- The like heart in song lists can now be tapped to remove the like, and the heart on the player also works for songs in the Vortex folder
- Effect tiles (bass, loudness, width) are readable at low values: the text splits exactly at the fill edge
- Profile menu and sort button redesigned: the profile menu is a bottom sheet, and "Sort" is a small outlined chip on the right
- The icons at the top of the player stay Vortex purple instead of taking the cover color
- Settings screen redesigned in grouped cards; hidden developer tools (tap the "Settings" title 7 times)

### Fixed
- Cuts at the start of songs (the cause was a fader that muted the volume too late)
- Clicks and distortion when raising loudness
- Bass hitting too hard on headphones (a bass protector was added)

### Known issues
- Animations may run slightly ahead of the sound on Bluetooth headphones (the delay is estimated, not measured)
- **The sound engine is still in development.** Some listeners find it less full than other players at the same volume; we are tuning it. Your feedback helps us a lot
- Detail clarity on headphones is still being compared with other players
- The light theme (Snow White) still has a few low-contrast spots
- The Vortex folder is new and has had little testing

---

## 1.1.0

### Yeni
- **Kulaklık profilleri:** 600 kulaklık modeli uygulamayla birlikte gelir (internet gerekmez). Modelini seç, düzeltme gücünü ayarla, hızlı ayarlardan aç/kapat
- **Uyku zamanlayıcı:** 15-90 dakika ya da "bu şarkı bitince"; son 10 saniyede ses yavaşça kısılır
- **Şarkı sözleri:** `.lrc` dosyasıyla şarkıyla birlikte akan sözler ya da düz metin, tamamen çevrimdışı
- **Klasör seçimi:** hangi klasörlerdeki şarkıların kitaplıkta görüneceğini sen seç
- **Telefondaki klasörler:** klasörlere göre gez; şarkı sayısı, toplam süre, dosya tarihine göre sıralama
- **Yeni renk temaları**, bulanık renk ve neon çizgileri (Görünüm)
- Hızlı ayarlarda artık: yeni şarkıları tara, yinelenen dosyalar, şarkı sözleri ve uyku zamanlayıcı var
- Gece Siyahı teması tam AMOLED siyahı
- Ayarlar ve Araçlar'da her satırın kendi simgesi var

### Düzeltildi
- Gece Siyahı'nda seçili düğmelerde ve efekt kutularında yazı görünmüyordu
- Uygulamaya dönünce yeni şarkılar kendiliğinden listeye geliyor (Android 11 ve üstü)
- Spektrum ve Spiral animasyonları müziğe göre daha sakin hareket ediyor

### Teşekkür
- Kulaklık profilleri [OPRA](https://github.com/opra-project/OPRA) projesinin verisine dayanır, lisansı CC BY-SA 4.0

---

## Beta 2

### Yeni
- **Vortex Audio Engine:** 10 bantlı ekolayzır, harmonik bas, stereo genişlik, ses yükseltme, otomatik ses dengeleme ve sınırlayıcı içeren kendi ses işleme motorumuz
- **Saf mod** (bütün efektleri devre dışı bırakır) ve **EQ kilidi** (yanlışlıkla kaydırıcı oynatmayı engeller)
- Ek kütüphane kullanmadan yapılmış **Material 3 tarzı arayüz**: pencereler yerine alt sayfalar, yuvarlak tonlu yüzeyler, yeni alt çubuk
- Oynatıcı ekranında **hızlı ayarlar** sayfası (dişli düğmesi): oynatma hızı, klasöre ekle, ekolayzır, animasyon ayarları ve tüm ayarlar
- **Yeni oynatıcı ekranı düzeni:** büyük yuvarlak oynat düğmesi, yuvarlak Karıştır ve Döngü düğmeleri, şarkı adının yanında beğeni kalbi; oynat düğmesi ve dalga çubuğu her zaman Vortex moru, arka plan kapağa göre değişir
- **Kuyruk yenilendi:** kapaklar, yana kaydırarak kaldırma, basılı tutup sürükleyerek sıralama, oynatıcının altından yumuşak bir kayışla açılma
- **Vortex animasyonu:** yeni Damla stili, spiral Girdap, gökkuşağı rengi; listeyi kısa tutmak için eski stiller listeden gizlendi
- **Temalar:** Adaçayı, Gece Siyahı ve Kar Beyazı; açık/koyu/sistem modu seçimi ve sistem renkleri kaldırıldı
- **Vortex klasörü (deneysel):** galeriye düşmeyen kendi klasörün. Kitaplığın en altında kendi satırı var, Tüm şarkılar, Sanatçılar ve Albümler'e artık karışmaz
- **Kitaplık taraması:** Vortex klasörünü elle ya da uygulama açılınca kendiliğinden tara (hızlı ayarlar ve Ayarlar)
- **Saf mod kartı** ve hareketli simgesi: efektler atlanınca dalgalı çizgi düzleşir
- **EQ kilit düğmesi:** ses ekranında yuvarlak bir kilit; kilitleyince ekran solar
- Yeni **açılış animasyonu:** VORTEX harfleri V'nin içine çekilir
- İngilizce arayüz (Türkçe / English / Sistem)
- Sanatçı gruplama, sanatçı ayırıcıları, akıllı sıralama, özel kapaklar, yinelenen dosya bulucu, yedekleme ve geri yükleme, dinleme istatistikleri

### Geliştirildi
- Kuyrukta tek şarkı varken "ileri" düğmesi bütün şarkıları yükler
- Bluetooth çıkışta küçük, sabit **-2 dB ses payı** var (testlerde -5 dB'ydi ve diğer çalarların yanında fazla kısık geldi). Bluetooth codec'leri için yine de pay kalıyor
- Şarkı listelerindeki beğeni kalbine dokununca beğeni artık kalkıyor; oynatıcıdaki kalp Vortex klasöründeki şarkılarda da çalışıyor
- Efekt kutuları (bas, ses yükseltme, genişlik) düşük değerlerde okunaklı: yazı dolgunun sınırında tam ikiye bölünüyor
- Profil menüsü ve sıralama düğmesi yenilendi: profil menüsü alt sayfa, "Sırala" sağda küçük çerçeveli bir düğme
- Oynatıcının üstündeki simgeler kapak rengi yerine Vortex moru kalıyor
- Ayarlar ekranı gruplanmış kartlarla yeniden tasarlandı; gizli geliştirici araçları ("Ayarlar" başlığına 7 kez dokun)

### Düzeltildi
- Şarkı başındaki kesilmeler (sebep sesi geç kısan bir fader'dı)
- Ses yükseltirken tıkırtı ve bozulma
- Kulaklıkta basın fazla sert vurması (bas koruyucu eklendi)

### Bilinen sorunlar
- Bluetooth kulaklıkta animasyonlar sesten biraz önce hareket edebilir (gecikme ölçülmedi, tahmin edildi)
- **Ses motoru hâlâ geliştirilme aşamasındadır.** Bazı dinleyiciler aynı ses seviyesinde diğer çalarlara göre daha az dolgun buluyor; ayar üzerinde çalışıyoruz. Geri bildirimleriniz bize çok yardımcı olacak
- Kulaklıkta ayrıntı berraklığı diğer çalarlarla karşılaştırılmaya devam ediyor
- Açık tema (Kar Beyazı) hâlâ birkaç yerde düşük kontrastlı
- Vortex klasörü yeni, az test edildi

---

## Beta 1 (Nov 6 / 6 Kasım)
First public beta. / İlk herkese açık beta.
