package com.nova.gamespace

import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Crosshair ala ROG: titik, plus, T, cincin, X, dan siku (bracket). */
class CrosshairView(c: Context) : View(c) {
    var cfg = XCfg()
        set(v) { field = v; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(cv: Canvas) {
        val d = resources.displayMetrics.density
        val cx = width / 2f; val cy = height / 2f
        val sz = cfg.size * d; val th = cfg.thick * d; val gp = cfg.gap * d
        val a = cfg.alpha * 255 / 100
        if (cfg.outline) { p.color = Color.BLACK; p.alpha = a; shape(cv, cx, cy, sz, th, gp, 2f * d) }
        p.color = cfg.color; p.alpha = a
        shape(cv, cx, cy, sz, th, gp, 0f)
    }

    private fun shape(cv: Canvas, cx: Float, cy: Float, sz: Float, th: Float, gp: Float, x: Float) {
        p.style = Paint.Style.STROKE; p.strokeWidth = th + x; p.strokeCap = Paint.Cap.BUTT
        val o = x / 2f
        when (cfg.style) {
            1 -> {
                cv.drawLine(cx - gp - sz - o, cy, cx - gp + o, cy, p); cv.drawLine(cx + gp - o, cy, cx + gp + sz + o, cy, p)
                cv.drawLine(cx, cy - gp - sz - o, cx, cy - gp + o, p); cv.drawLine(cx, cy + gp - o, cx, cy + gp + sz + o, p)
            }
            2 -> {
                cv.drawLine(cx - gp - sz - o, cy, cx - gp + o, cy, p); cv.drawLine(cx + gp - o, cy, cx + gp + sz + o, cy, p)
                cv.drawLine(cx, cy + gp - o, cx, cy + gp + sz + o, p)
            }
            3 -> cv.drawCircle(cx, cy, sz, p)
            4 -> {
                val k = 0.7071f
                for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f))
                    cv.drawLine(cx + sx * gp * k, cy + sy * gp * k, cx + sx * (gp + sz) * k, cy + sy * (gp + sz) * k, p)
            }
            5 -> {
                val r = sz; val l = sz * 0.5f
                for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) {
                    val px = cx + sx * r; val py = cy + sy * r
                    cv.drawLine(px + sx * o, py, px - sx * l, py, p); cv.drawLine(px, py + sy * o, px, py - sy * l, p)
                }
            }
        }
        if (cfg.dot || cfg.style == 0) { p.style = Paint.Style.FILL; cv.drawCircle(cx, cy, th * 1.1f + x / 2f, p) }
    }
}

/** HUD miring ala ROG: tag merah + sel CPU / CLOCK / RAM / TEMP / BATT. */
class HudView(c: Context) : View(c) {
    var stats: Stats? = null
        set(v) { field = v; invalidate() }
    private val d = resources.displayMetrics.density
    private val red = Color.parseColor("#FF1F3D")
    private val cond = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9090A0D") }
    private val pr = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red }
    private val sep = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#44FFFFFF"); strokeWidth = 1f * d }
    private val lab = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8A90A0"); textSize = 7f * d; typeface = cond; letterSpacing = 0.12f }
    private val value = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 13f * d; typeface = cond }
    private val tagP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 11f * d; typeface = cond; textAlign = Paint.Align.CENTER }
    private val tag = 40f * d; private val cell = 54f * d; private val h = 30f * d; private val cut = 8f * d
    private val n = 6

    override fun onMeasure(w: Int, hh: Int) = setMeasuredDimension((tag + cell * n + 14 * d).toInt(), h.toInt())

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        c.drawPath(Path().apply { moveTo(cut, 0f); lineTo(w, 0f); lineTo(w - cut, h); lineTo(0f, h); close() }, bg)
        c.drawPath(Path().apply { moveTo(cut, 0f); lineTo(tag + cut, 0f); lineTo(tag, h); lineTo(0f, h); close() }, pr)
        c.drawText("GS", tag / 2f + 2 * d, h / 2f + 4 * d, tagP)
        c.drawRect(tag, h - 1.5f * d, w - cut, h, pr)
        val s = stats
        val items = listOf(
            Triple("CPU", s?.let { "${it.cpu}%" } ?: "--", (s?.cpu ?: 0) >= 85),
            Triple("CLOCK", s?.let { f1(it.mhz / 1000f) + "G" } ?: "--", false),
            Triple("RAM", s?.let { "${it.ramUsed * 100 / it.ramTotal.coerceAtLeast(1)}%" } ?: "--", false),
            Triple("TEMP", s?.let { f1(it.temp) + "°" } ?: "--", (s?.temp ?: 0f) >= 42f),
            Triple("BATT", s?.let { "${it.bat}%" } ?: "--", false),
            Triple("PING", s?.let { if (it.ping < 0) "--" else "${it.ping}ms" } ?: "--", (s?.ping ?: 0) > 100),
        )
        items.forEachIndexed { i, (l, v, warn) ->
            val x = tag + 12 * d + i * cell
            c.drawText(l, x, 11 * d, lab)
            value.color = if (warn) red else Color.WHITE
            c.drawText(v, x, 24 * d, value)
            if (i < n - 1) c.drawLine(x + cell - 8 * d, h - 6 * d, x + cell - 4 * d, 6 * d, sep)
        }
    }
}

object Overlays {
    var crossOn by mutableStateOf(false)
        private set
    private var hud: HudView? = null
    private var cross: CrosshairView? = null
    private var crossLp: WindowManager.LayoutParams? = null

    private fun wm(c: Context) = c.getSystemService(WindowManager::class.java)
    private fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    private fun lp(w: Int, h: Int, gravity: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        this.gravity = gravity
        if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    fun showHud(c: Context) {
        if (hud != null) return
        val v = HudView(c)
        val p = lp(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        p.y = dp(c, 6)
        runCatching { wm(c).addView(v, p); hud = v }
    }

    fun updateHud(s: Stats) { hud?.stats = s }

    fun showCrosshair(c: Context) {
        if (cross == null) {
            val v = CrosshairView(c).apply { cfg = Store.xcfg(c) }
            val p = lp(dp(c, 160), dp(c, 160), Gravity.CENTER)
            p.x = dp(c, cfg(c).ox); p.y = dp(c, cfg(c).oy)
            runCatching { wm(c).addView(v, p); cross = v; crossLp = p }
        }
        crossOn = cross != null
    }

    private fun cfg(c: Context) = Store.xcfg(c)

    fun refreshCrosshair(c: Context) {
        val v = cross ?: return
        val x = cfg(c)
        v.cfg = x
        crossLp?.let { it.x = dp(c, x.ox); it.y = dp(c, x.oy); runCatching { wm(c).updateViewLayout(v, it) } }
    }

    fun hideCrosshair(c: Context) {
        cross?.let { runCatching { wm(c).removeView(it) } }
        cross = null; crossOn = false
    }

    fun hideAll(c: Context) {
        hud?.let { runCatching { wm(c).removeView(it) } }
        hud = null
        hideCrosshair(c)
    }
}
