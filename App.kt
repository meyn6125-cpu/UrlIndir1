package com.example.urlindir

import android.app.Application
import com.example.urlindir.data.AppSettings
import com.example.urlindir.engine.YtDlpEngine
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Uygulama başlarken ayarları ve yt-dlp/FFmpeg motorunu arka planda hazırlar. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                YoutubeDL.getInstance().init(this@App)   // python + yt-dlp'yi açar
                FFmpeg.getInstance().init(this@App)      // ffmpeg binary'sini açar
                YtDlpEngine.ready.value = true
            } catch (e: Exception) {
                YtDlpEngine.initError.value = e.message
            }
        }
    }
}
