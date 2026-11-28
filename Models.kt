package com.example.urlindir.data

/** Kalite/format ön ayarı. Video için yükseklik+kapsayıcı, ses için biçim+bitrate. */
data class Preset(
    val label: String,
    val audio: Boolean,
    val height: Int = 0,
    val container: String = "mp4",   // mp4 | mkv | webm
    val audioFmt: String = "mp3",    // mp3 | m4a | wav
    val abr: String = "320K",
)

object Presets {
    val video = listOf(
        Preset("4K MP4", false, 2160),
        Preset("1440p MP4", false, 1440),
        Preset("1080p MP4", false, 1080),
        Preset("720p MP4", false, 720),
        Preset("480p MP4", false, 480),
        Preset("360p MP4", false, 360),
        Preset("1080p MKV", false, 1080, "mkv"),
        Preset("1080p WEBM", false, 1080, "webm"),
    )
    val audio = listOf(
        Preset("MP3 320k", true, audioFmt = "mp3", abr = "320K"),
        Preset("MP3 192k", true, audioFmt = "mp3", abr = "192K"),
        Preset("M4A", true, audioFmt = "m4a", abr = "0"),
        Preset("WAV", true, audioFmt = "wav", abr = "0"),
    )
    val all = video + audio
}

data class MediaInfo(
    val url: String,
    val title: String,
    val thumbnail: String?,
    val durationSec: Int,
    val uploader: String?,
    val heights: List<Int>,          // kaynakta mevcut yükseklikler (boşsa bilinmiyor)
)

data class PlaylistEntry(val url: String, val title: String, val selected: Boolean = true)

enum class DlState { QUEUED, RUNNING, PAUSED, DONE, FAILED, CANCELED }

data class DownloadItem(
    val id: String,
    val url: String,
    val title: String,
    val thumbnail: String?,
    val preset: Preset,
    val state: DlState = DlState.QUEUED,
    val progress: Float = 0f,        // 0..1
    val etaSec: Long = 0,
    val error: String? = null,
    val outputUri: String? = null,
)
