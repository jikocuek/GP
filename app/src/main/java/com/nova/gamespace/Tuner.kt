package com.nova.gamespace

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object Tuner {
    data class Step(val name: String, val ok: Boolean)

    var lastSteps by mutableStateOf<List<Step>>(emptyList())

    private const val ZEN = "global zen_mode"
    private val KEYS = listOf(
        "global window_animation_scale", "global transition_animation_scale", "global animator_duration_scale",
        "system min_refresh_rate", "system peak_refresh_rate", "system screen_brightness_mode", ZEN,
    )

    private fun pr(c: Context) = c.getSharedPreferences("orig", Context.MODE_PRIVATE)
    fun active(c: Context) = pr(c).getBoolean("active", false)

    /** Izin yang bisa diberikan Shizuku sendiri, jadi tidak ada dialog izin tambahan. */
    fun bootstrap(c: Context) {
        val p = c.packageName
        Sh.run("appops set $p SYSTEM_ALERT_WINDOW allow; pm grant $p android.permission.POST_NOTIFICATIONS; dumpsys deviceidle whitelist +$p")
    }

    fun engage(c: Context, pkg: String, g: GameCfg, hz: Int) {
        val out = mutableListOf<Step>()
        fun run(n: String, cmd: String) { out += Step(n, Sh.run(cmd).ok) }
        val sp = pr(c)
        if (!sp.getBoolean("active", false)) {
            val e = sp.edit()
            KEYS.forEach { e.putString(it, Sh.run("settings get $it").out.ifBlank { "null" }) }
            e.putBoolean("active", true).commit()
        }
        sp.edit().putString("pkg", pkg).putBoolean("extreme", sp.getBoolean("extreme", false) || g.mode == 2).commit()

        if (g.clean) run("Bersihkan RAM", "am kill-all")
        if (Build.VERSION.SDK_INT >= 31) run("Game Mode ${listOf("Standar", "Performa", "Ekstrem")[g.mode]}",
            "cmd game set --mode ${if (g.mode == 0) 1 else 2} --user 0 $pkg")
        if (g.mode == 2) {
            run("Mode performa tetap", "cmd power set-fixed-performance-mode-enabled true")
            run("Matikan hemat daya", "settings put global low_power 0")
        }
        if (g.dnd) run("Jangan ganggu", "cmd notification set_dnd priority")
        if (g.anim) run("Animasi sistem off", "settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0")
        if (g.bright) run("Kunci kecerahan manual", "settings put system screen_brightness_mode 0")
        if (g.refresh) run("Refresh rate ${hz}Hz", "settings put system min_refresh_rate $hz.0; settings put system peak_refresh_rate $hz.0")
        lastSteps = out.toList()
    }

    fun restore(c: Context) {
        val sp = pr(c)
        if (!sp.getBoolean("active", false)) return
        val out = mutableListOf<Step>()
        KEYS.forEach { k ->
            val v = sp.getString(k, "null") ?: "null"
            if (k == ZEN) {
                out += Step("Pulihkan DND", Sh.run(if (v == "null" || v == "0") "cmd notification set_dnd off" else "settings put global zen_mode $v").ok)
            } else {
                out += Step("Pulihkan ${k.substringAfter(' ')}", Sh.run(if (v == "null") "settings delete $k" else "settings put $k $v").ok)
            }
        }
        sp.getString("pkg", null)?.let { if (Build.VERSION.SDK_INT >= 31) Sh.run("cmd game reset --user 0 $it") }
        if (sp.getBoolean("extreme", false)) Sh.run("cmd power set-fixed-performance-mode-enabled false")
        sp.edit().clear().commit()
        lastSteps = out
    }
}
