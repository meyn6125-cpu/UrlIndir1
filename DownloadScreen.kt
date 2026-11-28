package com.example.urlindir.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.urlindir.MainViewModel
import com.example.urlindir.data.Presets
import com.example.urlindir.engine.UrlExtractor
import com.example.urlindir.engine.YtDlpEngine

/** Ana ekran: bağlantı yapıştır → çözümle → kalite seç → indir. */
@Composable
fun DownloadScreen(vm: MainViewModel) {
    val ready by YtDlpEngine.ready.collectAsState()
    val initError by YtDlpEngine.initError.collectAsState()
    val info = vm.info

    LazyColumn(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Video / ses indir", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp)) }

        if (!ready) item {
            Column {
                Text(initError ?: "Motor hazırlanıyor… (ilk açılışta birkaç saniye sürer)", style = MaterialTheme.typography.bodySmall)
                if (initError == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }

        // Pano önerisi çipi
        vm.clipboardUrl?.let { clip ->
            item {
                AssistChip(
                    onClick = { vm.useClipboard() },
                    label = { Text("Bu linki indir: ${clip.take(40)}…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.ContentPaste, null, Modifier.size(18.dp)) },
                )
            }
        }

        item {
            OutlinedTextField(
                value = vm.input,
                onValueChange = { vm.input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Bağlantı (birden fazla link yapıştırabilirsiniz)") },
                minLines = 1, maxLines = 4,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.analyze() }, enabled = ready && !vm.loading && vm.input.isNotBlank()) { Text("Çözümle") }
                if (UrlExtractor.looksLikePlaylist(vm.input))
                    OutlinedButton(onClick = { vm.analyzePlaylist() }, enabled = ready && !vm.loading) { Text("Liste olarak aç") }
            }
        }

        if (vm.loading) item { CircularProgressIndicator() }
        vm.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        // Tek video sonucu
        if (info != null) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AsyncImage(
                            model = info.thumbnail, contentDescription = null,
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Text(info.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(info.uploader, if (info.durationSec > 0) fmtDuration(info.durationSec) else null).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        // Kalite seçimi (video veya liste sonucu varken)
        if (info != null || vm.playlist.isNotEmpty()) {
            val maxH = info?.heights?.maxOrNull()
            val videoPresets = Presets.video.filter { maxH == null || it.height <= maxH }.ifEmpty { Presets.video }
            item { Text("Video", style = MaterialTheme.typography.labelLarge) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(videoPresets) { _, p ->
                        FilterChip(selected = vm.preset == p, onClick = { vm.preset = p }, label = { Text(p.label) })
                    }
                }
            }
            item { Text("Yalnızca ses", style = MaterialTheme.typography.labelLarge) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(Presets.audio) { _, p ->
                        FilterChip(selected = vm.preset == p, onClick = { vm.preset = p }, label = { Text(p.label) })
                    }
                }
            }
        }

        // Playlist / çoklu link seçimi
        itemsIndexed(vm.playlist) { i, e ->
            Row(Modifier.fillMaxWidth().clickable { vm.toggleEntry(i) }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = e.selected, onCheckedChange = { vm.toggleEntry(i) })
                Text(e.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }

        if (info != null || vm.playlist.any { it.selected }) {
            item {
                val n = if (info != null) 1 else vm.playlist.count { it.selected }
                Button(onClick = { vm.startDownload() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("İndir ($n) • ${vm.preset.label}")
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp)) }
    }
}
