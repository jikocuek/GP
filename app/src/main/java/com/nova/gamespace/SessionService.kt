package com.nova.gamespace

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.*

/** Menjaga sesi game: HUD + crosshair overlay, dan memulihkan pengaturan saat game ditutup. */
class SessionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        val act = i?.getStringExtra("act")
        if (act != null) {
            scope.launch { when (act) { "shot" -> Tools.screenshot(); "rec" -> Tools.toggleRec() } }
            if (job == null) stopSelf()
            return START_NOT_STICKY
        }
        val pkg = i?.getStringExtra("pkg")
        if (pkg == null) { stopSelf(); return START_NOT_STICKY }
        val showHud = i.getBooleanExtra("hud", true)
        val showCross = i.getBooleanExtra("cross", false)
        val ch = "session"
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(ch, "Sesi game", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, ch).setSmallIcon(R.drawable.ic_fg)
            .setContentTitle("Game Space aktif").setContentText(pkg).setOngoing(true)
            .addAction(act("Screenshot", "shot", 11)).addAction(act("Rekam / Stop", "rec", 12)).build()
        ServiceCompat.startForeground(this, 1, n,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        job?.cancel()
        job = scope.launch { loop(pkg, showHud, showCross) }
        return START_NOT_STICKY
    }

    private fun act(title: String, a: String, code: Int): Notification.Action {
        val pi = PendingIntent.getService(this, code, Intent(this, SessionService::class.java).putExtra("act", a),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_fg), title, pi).build()
    }

    private suspend fun loop(pkg: String, showHud: Boolean, showCross: Boolean) {
        val app = applicationContext
        if (Settings.canDrawOverlays(this)) withContext(Dispatchers.Main) {
            if (showHud) Overlays.showHud(app)
            if (showCross) Overlays.showCrosshair(app)
        }
        val start = System.currentTimeMillis()
        var miss = 0
        var tick = 0
        while (currentCoroutineContext().isActive) {
            val s = StatsReader.read(this)
            if (showHud) withContext(Dispatchers.Main) { Overlays.updateHud(s) }
            if (System.currentTimeMillis() - start > 6000 && tick++ % 2 == 0) { // beri waktu game terbuka
                val top = Sh.run("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity' | head -n 2").out
                if (top.contains("$pkg/")) miss = 0 else if (++miss >= 3) break
            }
            delay(1500)
        }
        Store.addTime(app, pkg, System.currentTimeMillis() - start)
        Tuner.restore(this)
        withContext(Dispatchers.Main) { Overlays.hideAll(app) }
        stopSelf()
    }

    override fun onDestroy() {
        job?.cancel()
        Overlays.hideAll(applicationContext)
        super.onDestroy()
    }
}
