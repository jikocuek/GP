package com.nova.gamespace

import android.content.Context

data class GameCfg(
    val mode: Int = 1,          // 0 Standar, 1 Performa, 2 Ekstrem
    val dnd: Boolean = true,
    val anim: Boolean = true,
    val bright: Boolean = false,
    val refresh: Boolean = true,
    val clean: Boolean = true,
    val hud: Boolean = true,
    val cross: Boolean = false,
)

data class XCfg(
    val style: Int = 1, val color: Int = 0xFFFF1F3D.toInt(), val size: Int = 14, val thick: Int = 2,
    val gap: Int = 4, val alpha: Int = 100, val dot: Boolean = true, val outline: Boolean = true,
    val ox: Int = 0, val oy: Int = 0,
)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("games", Context.MODE_PRIVATE)

    fun games(c: Context): List<String> =
        p(c).getString("list", "")!!.split(",").filter { it.isNotBlank() }

    fun setGames(c: Context, l: List<String>) {
        p(c).edit().putString("list", l.joinToString(",")).apply()
    }

    fun cfg(c: Context, pkg: String): GameCfg {
        val s = p(c)
        fun b(k: String, d: Boolean) = s.getBoolean("$pkg.$k", d)
        return GameCfg(s.getInt("$pkg.mode", 1), b("dnd", true), b("anim", true), b("bright", false),
            b("refresh", true), b("clean", true), b("hud", true), b("cross", false))
    }

    fun save(c: Context, pkg: String, g: GameCfg) {
        p(c).edit().putInt("$pkg.mode", g.mode).putBoolean("$pkg.dnd", g.dnd).putBoolean("$pkg.anim", g.anim)
            .putBoolean("$pkg.bright", g.bright).putBoolean("$pkg.refresh", g.refresh)
            .putBoolean("$pkg.clean", g.clean).putBoolean("$pkg.hud", g.hud).putBoolean("$pkg.cross", g.cross).apply()
    }

    fun touch(c: Context, pkg: String) {
        val s = p(c)
        s.edit().putInt("$pkg.n", s.getInt("$pkg.n", 0) + 1).putLong("$pkg.t", System.currentTimeMillis()).apply()
    }
    fun launches(c: Context, pkg: String) = p(c).getInt("$pkg.n", 0)
    fun last(c: Context, pkg: String) = p(c).getLong("$pkg.t", 0L)

    fun xcfg(c: Context): XCfg {
        val s = p(c); val d = XCfg()
        return XCfg(s.getInt("x.style", d.style), s.getInt("x.color", d.color), s.getInt("x.size", d.size),
            s.getInt("x.thick", d.thick), s.getInt("x.gap", d.gap), s.getInt("x.alpha", d.alpha),
            s.getBoolean("x.dot", d.dot), s.getBoolean("x.outline", d.outline), s.getInt("x.ox", 0), s.getInt("x.oy", 0))
    }
    fun saveX(c: Context, x: XCfg) {
        p(c).edit().putInt("x.style", x.style).putInt("x.color", x.color).putInt("x.size", x.size)
            .putInt("x.thick", x.thick).putInt("x.gap", x.gap).putInt("x.alpha", x.alpha)
            .putBoolean("x.dot", x.dot).putBoolean("x.outline", x.outline).putInt("x.ox", x.ox).putInt("x.oy", x.oy).apply()
    }

    fun addTime(c: Context, pkg: String, ms: Long) { p(c).edit().putLong("$pkg.ms", time(c, pkg) + ms).apply() }
    fun time(c: Context, pkg: String) = p(c).getLong("$pkg.ms", 0L)
}
