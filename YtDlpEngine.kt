package com.example.urlindir.engine

import android.content.Context
import com.example.urlindir.data.AppSettings
import com.example.urlindir.data.DownloadItem
import com.example.urlindir.data.MediaInfo
import com.example.urlindir.data.PlaylistEntry
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/**
 * yt-dlp çalıştıran ince katman. UI ve servis yalnızca bu nesneyle konuşur;
 * yt-dlp'nin komut satırı seçenekleri başka yerde bilinmez.
 */
object YtDlpEngine {
    val ready = MutableStateFlow(false)
    val initError = MutableStateFlow<String?>(null)

    private suspend fun awaitReady() {
        initError.value?.let { throw IllegalStateException("Motor başlatılamadı: $it") }
        ready.first { it }
    }

    /** Her istekte ortak ayarlar: çerez dosyası, sessiz mod. */
    private fun common(req: YoutubeDLRequest) {
        req.addOption("--no-warnings")
        if (AppSettings.hasCookies) req.addOption("--cookies", AppSettings.cookiesFile.absolutePath)
    }

    /** Tek bir bağlantının başlık/kapak/süre/kalite bilgisini getirir. */
    suspend fun fetchInfo(url: String): MediaInfo = withContext(Dispatchers.IO) {
        awaitReady()
        val req = YoutubeDLRequest(url).apply { addOption("--no-playlist"); common(this) }
        val info = YoutubeDL.getInstance().getInfo(req)
        val heights = info.formats?.map { it.height }?.filter { it > 0 }?.distinct()?.sortedDescending()
            ?: emptyList()
        MediaInfo(
            url = url,
            title = info.title ?: url,
            thumbnail = info.thumbnail,
            durationSec = info.duration,
            uploader = info.uploader,
            heights = heights,
        )
    }

    /** Oynatma listesinin öğelerini (indirmeden, hızlıca) listeler. */
    suspend fun fetchPlaylist(url: String): List<PlaylistEntry> = withContext(Dispatchers.IO) {
        awaitReady()
        val req = YoutubeDLRequest(url).apply {
            addOption("--flat-playlist")
            addOption("--print", "%(url)s\t%(title)s")
            common(this)
        }
        YoutubeDL.getInstance().execute(req).out.lines()
            .mapNotNull { line ->
                val p = line.split('\t', limit = 2)
                if (p.isNotEmpty() && p[0].startsWith("http")) PlaylistEntry(p[0], p.getOrNull(1) ?: p[0]) else null
            }
    }

    /**
     * İndirmeyi çalıştırır (bloklayıcı). [item.id] yt-dlp süreç kimliğidir:
     * [cancelProcess] ile aynı id'yi vererek süreci öldürürsünüz.
     * --continue sayesinde yarım kalan .part dosyasından devam edilir (duraklat/devam et).
     */
    suspend fun download(
        item: DownloadItem,
        outDir: File,
        onProgress: (percent: Float, etaSec: Long) -> Unit,
    ) = withContext(Dispatchers.IO) {
        awaitReady()
        val p = item.preset
        val req = YoutubeDLRequest(item.url).apply {
            addOption("--no-playlist")
            addOption("--continue")
            addOption("--no-mtime")
            addOption("-o", "${outDir.absolutePath}/%(title).100B.%(ext)s")
            if (p.audio) {
                addOption("-f", "bestaudio/best")
                addOption("-x")                                 // sesi ayıkla
                addOption("--audio-format", p.audioFmt)
                if (p.abr != "0") addOption("--audio-quality", p.abr)
                if (p.audioFmt != "wav") {
                    addOption("--embed-thumbnail")              // kapak gömme (FFmpeg gerekir)
                    addOption("--embed-metadata")
                }
            } else {
                val h = p.height
                // En iyi video + en iyi ses; olmazsa tek parça en iyisi
                addOption("-f", "bv*[height<=$h]+ba/b[height<=$h]/b")
                addOption("--merge-output-format", p.container)  // FFmpeg ile birleştir
                addOption("--embed-metadata")
            }
            common(this)
        }
        YoutubeDL.getInstance().execute(req, item.id) { percent, eta, _ -> onProgress(percent, eta) }
    }

    /** Çalışan indirme sürecini sonlandırır (duraklat / iptal). */
    fun cancelProcess(id: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(id) }
    }

    /** yt-dlp'yi kendi kendine günceller — site değişiklikleri için kritik. */
    suspend fun update(ctx: Context): String = withContext(Dispatchers.IO) {
        awaitReady()
        val status = YoutubeDL.getInstance().updateYoutubeDL(ctx, YoutubeDL.UpdateChannel.STABLE)
        status?.name ?: "Güncel"
    }
}
