package com.example.urlindir.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.urlindir.MainActivity
import com.example.urlindir.data.DlState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground Service: indirme sürerken süreci canlı tutar ve bildirim çubuğunda
 * canlı ilerleme gösterir. Aktif/kuyruktaki iş kalmayınca kendini durdurur.
 *
 * Not (Android 15): dataSync türü 6 saatlik zaman aşımına sahiptir; çok uzun
 * kuyruklar için WorkManager + setForeground() düşünün.
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val channelId = "downloads"
    private val notifId = 1001

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "İndirmeler", NotificationManager.IMPORTANCE_LOW)
        )
        ServiceCompat.startForeground(
            this, notifId, build("Hazırlanıyor…", 0, true),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        scope.launch {
            DownloadManager.items.collect { list ->
                val active = list.filter { it.state == DlState.RUNNING || it.state == DlState.QUEUED }
                if (active.isEmpty()) { stopSelf(); return@collect }
                val running = active.filter { it.state == DlState.RUNNING }
                val avg = if (running.isEmpty()) 0f else running.map { it.progress }.average().toFloat()
                val text = "${running.size} aktif • ${active.size - running.size} sırada"
                nm.notify(notifId, build(text, (avg * 100).toInt(), running.isEmpty()))
            }
        }
    }

    private fun build(text: String, percent: Int, indeterminate: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Videolar indiriliyor")
            .setContentText(text)
            .setProgress(100, percent, indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_NOT_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
