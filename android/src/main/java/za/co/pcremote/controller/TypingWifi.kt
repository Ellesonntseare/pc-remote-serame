package za.co.pcremote.controller

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import java.util.concurrent.Executors

/** Request lower Wi-Fi latency only while a remote keyboard is visible.
 * Serialize system calls off the UI thread, including teardown on rapid hide/show. */
internal class TypingWifi(private val app: Context) {
    private val worker = Executors.newSingleThreadExecutor()
    private var lock: WifiManager.WifiLock? = null
    private var requested = false

    fun setActive(active: Boolean) {
        if (Build.VERSION.SDK_INT < 29 || worker.isShutdown || requested == active) return
        requested = active
        worker.execute {
            try {
                if (active) {
                    val manager = app.getSystemService(WifiManager::class.java) ?: return@execute
                    val current = lock ?: manager.createWifiLock(
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "EllesonHub:RemoteTyping"
                    ).also { it.setReferenceCounted(false); lock = it }
                    if (!current.isHeld) current.acquire()
                } else {
                    lock?.let { if (it.isHeld) it.release() }
                }
            } catch (_: RuntimeException) {
                // Optional on OEM builds. Typing must continue without this optimization.
            }
        }
    }

    fun close() {
        setActive(false)
        worker.shutdown()
    }
}
