package com.example.urlindir.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.urlindir.MainViewModel
import com.example.urlindir.data.DlState
import com.example.urlindir.service.DownloadManager

/** Alt gezinme çubuğu: İndir • Kuyruk • İndirilenler • Ayarlar */
@Composable
fun AppRoot(vm: MainViewModel) {
    val items by DownloadManager.items.collectAsState()
    val activeCount = items.count { it.state in listOf(DlState.RUNNING, DlState.QUEUED, DlState.PAUSED) }
    val tabs = listOf(
        "İndir" to Icons.Default.Download,
        "Kuyruk" to Icons.Default.Sync,
        "İndirilenler" to Icons.Default.VideoLibrary,
        "Ayarlar" to Icons.Default.Settings,
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = vm.tab == i,
                        onClick = { vm.tab = i },
                        label = { Text(label) },
                        icon = {
                            if (i == 1 && activeCount > 0)
                                BadgedBox(badge = { Badge { Text("$activeCount") } }) { Icon(icon, label) }
                            else Icon(icon, label)
                        },
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).statusBarsPadding()) {
            when (vm.tab) {
                0 -> DownloadScreen(vm)
                1 -> QueueScreen(items)
                2 -> LibraryScreen(doneCount = items.count { it.state == DlState.DONE })
                else -> SettingsScreen()
            }
        }
    }
}

internal fun fmtDuration(sec: Int): String {
    val h = sec / 3600; val m = (sec % 3600) / 60; val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

internal fun fmtSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / (1L shl 20).toDouble())
    else -> "%d KB".format(bytes / 1024)
}
