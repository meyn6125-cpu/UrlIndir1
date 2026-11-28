package com.example.urlindir.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File

/**
 * Scoped Storage uyumlu kayıt: indirme önce uygulamanın özel cache klasörüne yapılır,
 * bitince MediaStore üzerinden Galeri'ye (Movies/UrlIndir) veya Müzik'e (Music/UrlIndir) kopyalanır.
 * Depolama izni gerekmez.
 */
object MediaStoreSaver {
    const val FOLDER = "UrlIndir"

    fun save(ctx: Context, file: File, audio: Boolean): Uri {
        val ext = file.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) { "mkv" -> "video/x-matroska"; "m4a" -> "audio/mp4"; else -> if (audio) "audio/mpeg" else "video/mp4" }

        val collection = if (audio)
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        else
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, (if (audio) "Music/" else "Movies/") + FOLDER)
            put(MediaStore.MediaColumns.IS_PENDING, 1)   // kopyalama bitene kadar görünmesin
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(collection, values) ?: error("MediaStore kaydı oluşturulamadı")
        try {
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }
}
