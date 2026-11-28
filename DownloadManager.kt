package com.example.urlindir.service

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.ContextCompat
import com.example.urlindir.data.AppSettings
import com.example.urlindir.data.DlState
import com.example.urlindir.data.DownloadItem
import com.example.urlindir.data.Preset
import com.example.urlindir.engine.ErrorMapper
import com.example.urlindir.engine.YtDlpEngine
import com.example.urlindir.storage.MediaStoreSaver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/**
 * İndirme kuyruğunun tek sahibi (singleton). UI ve DownloadService yalnızca [items]'ı izler.
 * - Eşzamanlı indirme sınırı: AppSettings.maxConcurrent
 * - "Yalnızca Wi-Fi": uygunsa kuyrukta bekletir
 * - Duraklat = süreci öldür (.part dosyası kalır), Devam = --continue ile aynı klasörden sürdür
 * - Ağ hatalarında otomatik 2 kez yeniden dener
 */
object DownloadManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableMapOf<String, Job>()
    private lateinit var appCtx: Context

    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items.asStateFlow()

    fun enqueue(ctx: Context, url: String, title: String, thumb: String?, preset: Preset) {
        appCtx = ctx.applicationContext
        val item = DownloadItem(UUID.randomUUID().toString(), url, title, thumb, preset)
        _items.update { it + item }
        // Önce servisi başlat ki uygulama arka plana geçse de süreç canlı kalsın
        ContextCompat.startForegroundService(appCtx, Intent(appCtx, DownloadService::class.java))
        pump()
    }

    fun pause(id: String) {
        setState(id, DlState.PAUSED)
        YtDlpEngine.cancelProcess(id)
    }

    fun resume(id: String) { setState(id, DlState.QUEUED); pump() }

    fun retry(id: String) { patch(id) { it.copy(state = DlState.QUEUED, error = null) }; pump() }

    fun cancel(id: String) {
        setState(id, DlState.CANCELED)
        YtDlpEngine.cancelProcess(id)
        File(appCtx.cacheDir, "dl/$id").deleteRecursively()
        pump()
    }

    fun clearFinished() = _items.update { l -> l.filter { it.state in listOf(DlState.QUEUED, DlState.RUNNING, DlState.PAUSED) } }

    // ---- Kuyruk planlayıcı -------------------------------------------------
    @Synchronized
    fun pump() {
        if (AppSettings.wifiOnly && !onWifi()) return          // Wi-Fi yoksa bekle
        val running = _items.value.count { it.state == DlState.RUNNING }
        val free = AppSettings.maxConcurrent - running
        if (free <= 0) return
        _items.value.filter { it.state == DlState.QUEUED }.take(free).forEach { start(it.id) }
    }

    private fun start(id: String) {
        setState(id, DlState.RUNNING)                           // aynı öğe iki kez başlamasın
        jobs[id] = scope.launch {
            try { run(id) } finally { jobs.remove(id); pump() }
        }
    }

    private suspend fun run(id: String) {
        val item = _items.value.firstOrNull { it.id == id } ?: return
        val dir = File(appCtx.cacheDir, "dl/$id").apply { mkdirs() }
        var attempt = 0
        while (true) {
            try {
                YtDlpEngine.download(item, dir) { pct, eta ->
                    patch(id) { it.copy(progress = (pct / 100f).coerceIn(0f, 1f), etaSec = eta) }
                }
                // Çıktıyı bul: .part/.ytdl/küçük resim olmayan en büyük dosya
                val out = dir.listFiles()
                    ?.filter { it.isFile && it.extension.lowercase() !in listOf("part", "ytdl", "jpg", "webp", "png", "temp") }
                    ?.maxByOrNull { it.length() } ?: error("İndirilen dosya bulunamadı")
                val uri = MediaStoreSaver.save(appCtx, out, item.preset.audio)
                dir.deleteRecursively()
                patch(id) { it.copy(state = DlState.DONE, progress = 1f, outputUri = uri.toString()) }
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val st = _items.value.firstOrNull { it.id == id }?.state
                if (st == DlState.PAUSED || st == DlState.CANCELED) return   // kullanıcı durdurdu
                attempt++
                if (attempt <= 2 && ErrorMapper.isRetryable(e)) { delay(3000L * attempt); continue }
                patch(id) { it.copy(state = DlState.FAILED, error = ErrorMapper.toTurkish(e)) }
                return
            }
        }
    }

    // ---- Yardımcılar ------------------------------------------------------
    private fun setState(id: String, s: DlState) = patch(id) { it.copy(state = s) }
    private fun patch(id: String, f: (DownloadItem) -> DownloadItem) =
        _items.update { l -> l.map { if (it.id == id) f(it) else it } }

    private fun onWifi(): Boolean {
        val cm = appCtx.getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
