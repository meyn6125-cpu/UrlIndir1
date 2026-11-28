package com.example.urlindir.ui

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.urlindir.storage.MediaStoreSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LibItem(val uri: Uri, val name: String, val audio: Boolean, val size: Long)

/** MediaStore'dan yalnızca bizim klasörümüzdeki (UrlIndir) video ve sesleri listeler. */
private fun queryLibrary(ctx: Context): List<LibItem> {
    val out = mutableListOf<LibItem>()
    listOf(
        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to false,
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to true,
    ).forEach { (collection, audio) ->
        ctx.contentResolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE),
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf("%${MediaStoreSaver.FOLDER}%"),
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
        )?.use { c ->
            while (c.moveToNext()) out += LibItem(ContentUris.withAppendedId(collection, c.getLong(0)), c.getString(1), audio, c.getLong(2))
        }
    }
    return out
}

/** İndirilenler: uygulama içi oynat, paylaş, sil. */
@Composable
fun LibraryScreen(doneCount: Int) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<LibItem>>(emptyList()) }
    var playing by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(doneCount) { list = withContext(Dispatchers.IO) { queryLibrary(ctx) } }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("İndirilenler", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Henüz indirilen dosya yok") }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.uri.toString() }) { f ->
                Card(Modifier.fillMaxWidth(), onClick = { playing = f.uri }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (f.audio) Icons.Default.Audiotrack else Icons.Default.Movie, null)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(f.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(fmtSize(f.size), style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton({
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = if (f.audio) "audio/*" else "video/*"
                                putExtra(Intent.EXTRA_STREAM, f.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            ctx.startActivity(Intent.createChooser(send, "Paylaş"))
                        }) { Icon(Icons.Default.Share, "Paylaş") }
                        IconButton({
                            // Kendi oluşturduğumuz dosyayı silmek için ek izin gerekmez
                            runCatching { ctx.contentResolver.delete(f.uri, null, null) }
                            list = list.filter { it.uri != f.uri }
                        }) { Icon(Icons.Default.Delete, "Sil") }
                    }
                }
            }
        }
    }
    playing?.let { PlayerDialog(it) { playing = null } }
}

/** Media3 ExoPlayer ile uygulama içi oynatma (ses dosyaları için de çalışır). */
@Composable
private fun PlayerDialog(uri: Uri, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(ctx).build().apply { setMediaItem(MediaItem.fromUri(uri)); prepare(); playWhenReady = true }
    }
    DisposableEffect(Unit) { onDispose { player.release() } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AndroidView(
            factory = { PlayerView(it).apply { this.player = player } },
            modifier = Modifier.fillMaxWidth().aspectRatio(16 / 9f),
        )
    }
}
