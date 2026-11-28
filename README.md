# UrlIndir — Android (Kotlin + Jetpack Compose) + yt-dlp + FFmpeg

## Mimari
```
UI (Compose)  ──►  MainViewModel ──►  YtDlpEngine (analiz)
     │                                   │
     ▼                                   ▼
DownloadManager (kuyruk, durum)  ──►  YtDlpEngine.download ──► MediaStoreSaver
     ▲
DownloadService (Foreground, bildirim) izler
```
- **Motor:** `youtubedl-android` (junkfood02 fork'u) — yt-dlp + Python + FFmpeg'i APK içinde taşır, cihazda çalışır. Backend gerekmez.
- **Güncelleme:** Ayarlar > "yt-dlp'yi güncelle". Siteler sık değiştiği için bu şarttır.
- **Depolama:** Önce `cacheDir/dl/<id>`, bitince MediaStore (`Movies/UrlIndir`, `Music/UrlIndir`). Depolama izni gerekmez.

## Klasör yapısı
```
app/src/main/java/com/example/urlindir/
  App.kt                      motor başlatma
  MainActivity.kt             Paylaş (ACTION_SEND) + pano algılama
  MainViewModel.kt
  data/        Models.kt, AppSettings.kt
  engine/      YtDlpEngine.kt, UrlExtractor.kt, ErrorMapper.kt
  service/     DownloadManager.kt, DownloadService.kt
  storage/     MediaStoreSaver.kt
  ui/          AppRoot, DownloadScreen, QueueScreen, LibraryScreen, SettingsScreen, Theme
```

## Kurulum
1. Android Studio (Ladybug+) ile klasörü açın, Gradle sync yapın.
2. `app/build.gradle.kts` içindeki `ytdlVersion` değerini Maven Central'daki en güncel sürümle değiştirin.
3. Gerçek cihazda çalıştırın (arm64). Emülatörde x86 ABI'si eklemeniz gerekir.
4. Test: tarayıcı/video uygulamasında **Paylaş > UrlIndir**.

## Notlar
- Bu kod burada derlenip çalıştırılmadı; ilk sync'te küçük API/sürüm farkları çıkabilir.
- `usesCleartextTraffic`, `FOREGROUND_SERVICE_DATA_SYNC` (Android 15'te 6 saat sınırı) ve `minSdk 29` bilinçli seçimlerdir.
- Metinler pratiklik için koda gömüldü; yayın öncesi `strings.xml`'e taşıyın.
- İlerleyen adımlar: Room ile kalıcı kuyruk, tamamlanma bildirimi, WorkManager, aria2c ile hızlandırma.

## iOS
iOS'ta yt-dlp'yi (Python) uygulama içinde çalıştırmak pratik değildir ve App Store bu tür uygulamaları reddeder. iOS için seçenek kendi backend'inizdir (yt-dlp + FFmpeg sunucuda, uygulama API çağırır).

## Hukuki / mağaza uyarısı
Birçok platformun (ör. YouTube) kullanım şartları izinsiz indirmeyi yasaklar ve telif hakkı içerikleri için yasal sorumluluk kullanıcıya aittir. Google Play, YouTube içeriğini indirmeye yarayan uygulamaları yayından kaldırır; dağıtım için F-Droid/APK gibi kanallar veya yalnızca kullanıcının hak sahibi olduğu içeriklere odaklanan bir kurgu düşünün. Çerez desteği yalnızca kullanıcının kendi hesabı içindir.
