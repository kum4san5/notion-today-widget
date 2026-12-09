package com.notionwidget.data

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnostic log kept in a small file (no tokens or task titles) so a failure can be copied from the app
 * and read later. [snapshot] records the device state that usually explains network errors.
 */
object DiagLog {
    private const val MAX_BYTES = 64 * 1024
    private val lock = Any()

    private fun file(context: Context) = File(context.applicationContext.filesDir, "diag.log")

    fun log(context: Context, message: String) {
        Log.w("NotionWidget", message)
        val line = "${SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date())} $message\n"
        synchronized(lock) {
            runCatching {
                val f = file(context)
                f.appendText(line)
                // Keep the newest half when the file gets too big.
                if (f.length() > MAX_BYTES) f.writeText(f.readText().takeLast(MAX_BYTES / 2))
            }
        }
    }

    fun dump(context: Context): String = synchronized(lock) {
        "== ${header(context)} ==\n" + (runCatching { file(context).readText() }.getOrNull() ?: "(empty)")
    }

    fun clear(context: Context) = synchronized(lock) { runCatching { file(context).delete() }; Unit }

    /** Exception and its causes, with the top stack frames of the root one. */
    fun describe(e: Throwable): String {
        val chain = generateSequence(e) { it.cause }.take(5).joinToString(" <- ") { "${it.javaClass.name}: ${it.message}" }
        val frames = e.stackTrace.take(6).joinToString(" | ")
        return "$chain [$frames]"
    }

    fun snapshot(context: Context): String {
        val c = context.applicationContext
        fun <T> safe(block: () -> T): String = runCatching { block().toString() }.getOrElse { "?(${it.javaClass.simpleName})" }
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val pm = c.getSystemService(PowerManager::class.java)
        val net = safe {
            val n = cm.activeNetwork
            val caps = n?.let { cm.getNetworkCapabilities(it) }
            if (n == null || caps == null) "none" else buildString {
                listOf("WIFI" to NetworkCapabilities.TRANSPORT_WIFI, "CELL" to NetworkCapabilities.TRANSPORT_CELLULAR,
                    "VPN" to NetworkCapabilities.TRANSPORT_VPN, "ETH" to NetworkCapabilities.TRANSPORT_ETHERNET)
                    .filter { caps.hasTransport(it.second) }.forEach { append(it.first).append(' ') }
                append("internet=").append(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                append(" validated=").append(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                append(" metered=").append(!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
            }
        }
        return "net[$net] dataSaver=${safe { cm.restrictBackgroundStatus }} " +
            "powerSave=${safe { pm.isPowerSaveMode }} doze=${safe { pm.isDeviceIdleMode }} interactive=${safe { pm.isInteractive }} " +
            "bgRestricted=${safe { c.getSystemService(ActivityManager::class.java).isBackgroundRestricted }} " +
            "standbyBucket=${safe { c.getSystemService(UsageStatsManager::class.java).appStandbyBucket }}"
    }

    private fun header(context: Context): String {
        val v = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        return "app ${v?.versionName} (${v?.longVersionCode}) / ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    }
}
