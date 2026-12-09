package com.nova.gamespace

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.*

/** Menjaga sesi game: HUD overlay + memulihkan pengaturan saat game ditutup. */
class SessionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var hud: TextView? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        val pkg = i?.getStringExtra("pkg")
        if (pkg == null) { stopSelf(); return START_NOT_STICKY }
        val showHud = i.getBooleanExtra("hud", true)
        val ch = "session"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(ch, "Sesi game", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, ch).setSmallIcon(R.drawable.ic_fg)
            .setContentTitle("Game Space aktif").setContentText(pkg).setOngoing(true).build()
        ServiceCompat.startForeground(this, 1, n,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        job?.cancel()
        job = scope.launch { loop(pkg, showHud) }
        return START_NOT_STICKY
    }

    private suspend fun loop(pkg: String, showHud: Boolean) {
        if (showHud && Settings.canDrawOverlays(this)) withContext(Dispatchers.Main) { addHud() }
        delay(6000) // beri waktu game terbuka
        var miss = 0
        var tick = 0
        while (currentCoroutineContext().isActive) {
            val s = StatsReader.read(this)
            if (showHud) withContext(Dispatchers.Main) {
                hud?.text = "CPU ${s.cpu}%  ${s.mhz}MHz\nRAM ${f1(s.ramUsed / 1024f)}/${f1(s.ramTotal / 1024f)} GB\nTMP ${f1(s.temp)}°C  BAT ${s.bat}%"
            }
            if (tick++ % 2 == 0) {
                val top = Sh.run("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity' | head -n 2").out
                if (top.contains("$pkg/")) miss = 0 else if (++miss >= 3) break
            }
            delay(1500)
        }
        Tuner.restore(this)
        withContext(Dispatchers.Main) { removeHud() }
        stopSelf()
    }

    private fun addHud() {
        val d = resources.displayMetrics.density
        val tv = TextView(this).apply {
            typeface = Typeface.MONOSPACE; textSize = 11f; setTextColor(Color.parseColor("#E8EAEE"))
            setPadding((8 * d).toInt(), (6 * d).toInt(), (8 * d).toInt(), (6 * d).toInt())
            background = GradientDrawable().apply { setColor(Color.parseColor("#CC0B0C0F")); setStroke(d.toInt().coerceAtLeast(1), Color.parseColor("#FF5B2E")) }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = (24 * d).toInt(); y = (10 * d).toInt() }
        runCatching { getSystemService(WindowManager::class.java).addView(tv, lp); hud = tv }
    }

    private fun removeHud() {
        hud?.let { runCatching { getSystemService(WindowManager::class.java).removeView(it) } }
        hud = null
    }

    override fun onDestroy() {
        job?.cancel()
        removeHud()
        super.onDestroy()
    }
}
