package com.example.urlindir.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Basit ayar deposu. Compose state olduğu için UI otomatik güncellenir. */
object AppSettings {
    private lateinit var prefs: SharedPreferences
    private lateinit var appCtx: Context

    var wifiOnly by mutableStateOf(false); private set
    var maxConcurrent by mutableStateOf(2); private set

    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
        prefs = appCtx.getSharedPreferences("settings", Context.MODE_PRIVATE)
        wifiOnly = prefs.getBoolean("wifiOnly", false)
        maxConcurrent = prefs.getInt("maxConcurrent", 2)
    }

    fun setWifiOnly(v: Boolean) { wifiOnly = v; prefs.edit().putBoolean("wifiOnly", v).apply() }
    fun setMaxConcurrent(v: Int) { maxConcurrent = v.coerceIn(1, 4); prefs.edit().putInt("maxConcurrent", maxConcurrent).apply() }

    /** Yaş sınırı / giriş gerektiren içerikler için kullanıcının kendi hesabından aldığı cookies.txt */
    val cookiesFile: File get() = File(appCtx.filesDir, "cookies.txt")
    val hasCookies: Boolean get() = cookiesFile.exists()
}
