package com.example.urlindir

import android.app.Application
import android.content.ClipboardManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.urlindir.data.MediaInfo
import com.example.urlindir.data.PlaylistEntry
import com.example.urlindir.data.Preset
import com.example.urlindir.data.Presets
import com.example.urlindir.engine.ErrorMapper
import com.example.urlindir.engine.UrlExtractor
import com.example.urlindir.engine.YtDlpEngine
import com.example.urlindir.service.DownloadManager
import kotlinx.coroutines.launch

/** "İndir" sekmesinin durumu: URL girişi, çözümleme sonucu, seçili kalite, pano önerisi. */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    var tab by mutableIntStateOf(0)
    var input by mutableStateOf("")
    var info by mutableStateOf<MediaInfo?>(null)
    var playlist by mutableStateOf<List<PlaylistEntry>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var preset by mutableStateOf<Preset>(Presets.video[2])
    var clipboardUrl by mutableStateOf<String?>(null)
    private var dismissedClip: String? = null

    /** Paylaş menüsünden gelen metin: sekmeye geç, URL'yi yaz ve otomatik çözümle. */
    fun onSharedText(text: String) {
        tab = 0
        input = UrlExtractor.first(text) ?: text
        analyze()
    }

    /** Pano algılama: uygulama odak kazandığında geçerli URL varsa çip göster. */
    fun checkClipboard() {
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        val clip = cm.primaryClip?.takeIf { it.itemCount > 0 } ?: return
        val text = clip.getItemAt(0).coerceToText(getApplication()).toString()
        val url = UrlExtractor.first(text)
        clipboardUrl = if (url != null && url != input && url != dismissedClip) url else null
    }

    fun useClipboard() { clipboardUrl?.let { input = it; clipboardUrl = null; analyze() } }
    fun dismissClipboard() { dismissedClip = clipboardUrl; clipboardUrl = null }

    fun analyze() {
        val urls = UrlExtractor.all(input)
        info = null; playlist = emptyList(); error = null
        if (urls.isEmpty()) { error = "Geçerli bir bağlantı bulunamadı."; return }
        if (urls.size > 1) {                       // çoklu link yapıştırıldı → toplu mod
            playlist = urls.map { PlaylistEntry(it, it) }
            return
        }
        loading = true
        viewModelScope.launch {
            try { info = YtDlpEngine.fetchInfo(urls[0]) }
            catch (e: Exception) { error = ErrorMapper.toTurkish(e) }
            finally { loading = false }
        }
    }

    fun analyzePlaylist() {
        val url = UrlExtractor.first(input) ?: return
        info = null; error = null; loading = true
        viewModelScope.launch {
            try {
                playlist = YtDlpEngine.fetchPlaylist(url)
                if (playlist.isEmpty()) error = "Listede video bulunamadı."
            } catch (e: Exception) { error = ErrorMapper.toTurkish(e) }
            finally { loading = false }
        }
    }

    fun toggleEntry(i: Int) {
        playlist = playlist.mapIndexed { idx, e -> if (idx == i) e.copy(selected = !e.selected) else e }
    }

    fun startDownload() {
        val ctx = getApplication<Application>()
        info?.let { DownloadManager.enqueue(ctx, it.url, it.title, it.thumbnail, preset) }
        playlist.filter { it.selected }.forEach {
            DownloadManager.enqueue(ctx, it.url, it.title, null, preset)
        }
        input = ""; info = null; playlist = emptyList()
        tab = 1                                    // Kuyruk sekmesine geç
    }
}
