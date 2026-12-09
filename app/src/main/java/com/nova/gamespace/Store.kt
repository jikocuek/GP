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
            b("refresh", true), b("clean", true), b("hud", true))
    }

    fun save(c: Context, pkg: String, g: GameCfg) {
        p(c).edit().putInt("$pkg.mode", g.mode).putBoolean("$pkg.dnd", g.dnd).putBoolean("$pkg.anim", g.anim)
            .putBoolean("$pkg.bright", g.bright).putBoolean("$pkg.refresh", g.refresh)
            .putBoolean("$pkg.clean", g.clean).putBoolean("$pkg.hud", g.hud).apply()
    }
}
