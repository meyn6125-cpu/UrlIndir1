package com.example.urlindir.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.urlindir.data.DlState
import com.example.urlindir.data.DownloadItem
import com.example.urlindir.service.DownloadManager

/** Kuyruk / Aktif: ilerleme, duraklat-devam, iptal, yeniden dene. */
@Composable
fun QueueScreen(all: List<DownloadItem>) {
    val items = all.filter { it.state != DlState.DONE }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Kuyruk", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { DownloadManager.clearFinished() }) { Text("Bitenleri temizle") }
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Aktif indirme yok") }
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.id }) { QueueRow(it) }
        }
    }
}

@Composable
private fun QueueRow(it: DownloadItem) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = it.thumbnail, contentDescription = null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(it.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                if (it.state == DlState.RUNNING) LinearProgressIndicator(progress = { it.progress }, modifier = Modifier.fillMaxWidth())
                val status = when (it.state) {
                    DlState.QUEUED -> "Sırada • ${it.preset.label}"
                    DlState.RUNNING -> "%${(it.progress * 100).toInt()} • ${it.etaSec} sn kaldı • ${it.preset.label}"
                    DlState.PAUSED -> "Duraklatıldı"
                    DlState.FAILED -> it.error ?: "Hata"
                    DlState.CANCELED -> "İptal edildi"
                    DlState.DONE -> "Tamamlandı"
                }
                Text(
                    status, style = MaterialTheme.typography.bodySmall,
                    color = if (it.state == DlState.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (it.state) {
                DlState.RUNNING -> IconButton({ DownloadManager.pause(it.id) }) { Icon(Icons.Default.Pause, "Duraklat") }
                DlState.PAUSED -> IconButton({ DownloadManager.resume(it.id) }) { Icon(Icons.Default.PlayArrow, "Devam") }
                DlState.FAILED, DlState.CANCELED -> IconButton({ DownloadManager.retry(it.id) }) { Icon(Icons.Default.Refresh, "Tekrar dene") }
                else -> {}
            }
            if (it.state != DlState.CANCELED)
                IconButton({ DownloadManager.cancel(it.id) }) { Icon(Icons.Default.Close, "İptal") }
        }
    }
}
