package com.example.urlindir.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.urlindir.data.AppSettings
import com.example.urlindir.engine.ErrorMapper
import com.example.urlindir.engine.YtDlpEngine
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var hasCookies by remember { mutableStateOf(AppSettings.hasCookies) }

    // cookies.txt (Netscape formatı) içe aktar — kullanıcının KENDİ hesabı için
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openInputStream(uri)!!.use { i -> AppSettings.cookiesFile.outputStream().use { i.copyTo(it) } }
            }.onSuccess { hasCookies = true; status = "Çerez dosyası eklendi." }
             .onFailure { status = "Dosya okunamadı." }
        }
    }

    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineSmall)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Yalnızca Wi-Fi üzerinden indir", Modifier.weight(1f))
            Switch(AppSettings.wifiOnly, { AppSettings.setWifiOnly(it) })
        }

        Column {
            Text("Eşzamanlı indirme sayısı: ${AppSettings.maxConcurrent}")
            Slider(
                value = AppSettings.maxConcurrent.toFloat(),
                onValueChange = { AppSettings.setMaxConcurrent(it.toInt()) },
                valueRange = 1f..4f, steps = 2,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Çerezler (yaş sınırı / giriş gerektiren içerik)", style = MaterialTheme.typography.titleSmall)
            Text(if (hasCookies) "cookies.txt yüklü" else "Yüklü değil", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ picker.launch(arrayOf("text/plain", "*/*")) }) { Text("cookies.txt seç") }
                if (hasCookies) OutlinedButton({ AppSettings.cookiesFile.delete(); hasCookies = false }) { Text("Kaldır") }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("yt-dlp motoru", style = MaterialTheme.typography.titleSmall)
            Button({
                status = "Güncelleniyor…"
                scope.launch {
                    status = try { "yt-dlp: ${YtDlpEngine.update(ctx)}" } catch (e: Exception) { ErrorMapper.toTurkish(e) }
                }
            }) { Text("yt-dlp'yi güncelle") }
        }

        status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
