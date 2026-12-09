package com.nova.gamespace

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.util.Locale

data class Stats(
    val cpu: Int, val mhz: Int, val maxMhz: Int,
    val ramUsed: Int, val ramTotal: Int, val temp: Float, val bat: Int, val ping: Int = -1,
)

fun f1(x: Float): String = String.format(Locale.US, "%.1f", x)

fun freeMb(c: Context): Int {
    val i = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(i)
    return (i.availMem / 1048576).toInt()
}

object StatsReader {
    private var pt = 0L
    private var pi = 0L
    private var cnt = 0
    private var ping = -1

    fun read(c: Context): Stats {
        val raw = Sh.run(
            "head -n1 /proc/stat; echo '#'; cat /sys/devices/system/cpu/cpu[0-9]*/cpufreq/scaling_cur_freq 2>/dev/null; " +
                "echo '#'; cat /sys/devices/system/cpu/cpu[0-9]*/cpufreq/cpuinfo_max_freq 2>/dev/null"
        ).out
        val parts = raw.split("#")
        val n = parts[0].trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        var cpu = 0
        if (n.size >= 5) {
            val tot = n.take(8).sum()
            val idle = n[3] + n[4]
            if (pt > 0 && tot > pt) cpu = (100 * ((tot - pt) - (idle - pi)) / (tot - pt)).toInt().coerceIn(0, 100)
            pt = tot; pi = idle
        }
        fun mhz(s: String?) = s?.lines()?.mapNotNull { it.trim().toLongOrNull() }?.takeIf { it.isNotEmpty() }
            ?.max()?.div(1000)?.toInt() ?: 0
        if (cnt++ % 3 == 0)
            ping = Sh.run("ping -c 1 -W 1 8.8.8.8 | grep -o 'time=[0-9.]*'").out.substringAfter("time=", "").toFloatOrNull()?.toInt() ?: -1
        val mi = ActivityManager.MemoryInfo()
        (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        val total = (mi.totalMem / 1048576).toInt()
        val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp = (b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val lv = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val sc = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return Stats(cpu, mhz(parts.getOrNull(1)), mhz(parts.getOrNull(2)),
            total - (mi.availMem / 1048576).toInt(), total, temp, lv * 100 / sc.coerceAtLeast(1), ping)
    }
}
