package com.nova.gamespace

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun pick(x: Float, w: Int, min: Int, max: Int) = (min + (x / w).coerceIn(0f, 1f) * (max - min)).roundToInt()

@Composable
fun Slide(label: String, v: Int, min: Int, max: Int, unit: String = "", set: (Int) -> Unit) {
    val cur by rememberUpdatedState(set)
    Column {
        Row(Modifier.fillMaxWidth()) { Label(label); Spacer(Modifier.weight(1f)); T("$v$unit", 10, C.acc, mono = true, bold = true) }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(20.dp)
                .pointerInput(min, max) { detectTapGestures { o -> cur(pick(o.x, size.width, min, max)) } }
                .pointerInput(min, max) {
                    detectHorizontalDragGestures(onDragStart = { o -> cur(pick(o.x, size.width, min, max)) }) { ch, _ ->
                        ch.consume(); cur(pick(ch.position.x, size.width, min, max))
                    }
                }
        ) {
            val frac = (v - min).toFloat() / (max - min)
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(4.dp).background(C.line))
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(frac).height(4.dp).background(C.acc))
            Box(Modifier.align(Alignment.CenterStart).offset(x = maxWidth * frac - 6.dp).size(12.dp).background(C.text))
        }
    }
}

@Composable
fun StyleTile(i: Int, x: XCfg, sel: Boolean, mod: Modifier, onClick: () -> Unit) {
    Box(mod.height(44.dp).panel(sel, 6.dp).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { CrosshairView(it) },
            update = { it.cfg = x.copy(style = i, size = 9, gap = 3, thick = 1, alpha = 100, outline = false, ox = 0, oy = 0) },
            modifier = Modifier.size(44.dp),
        )
    }
}

@Composable
fun CrossScreen() {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    var x by remember { mutableStateOf(Store.xcfg(ctx)) }
    fun upd(n: XCfg) { x = n; Store.saveX(app, n); Overlays.refreshCrosshair(app) }
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val colors = listOf(0xFFFF1F3D, 0xFF00FF66, 0xFF00E5FF, 0xFFFFE600, 0xFFFFFFFF, 0xFFFF2BD6).map { it.toInt() }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(0.85f).fillMaxHeight()) {
            T("CROSSHAIR", 20, font = Cond, ls = 1f)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().weight(1f).panel(d = 12.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val g = 20.dp.toPx()
                    var px = size.width / 2f % g
                    while (px < size.width) { drawLine(C.line.copy(alpha = 0.5f), Offset(px, 0f), Offset(px, size.height), 1f); px += g }
                    var py = size.height / 2f % g
                    while (py < size.height) { drawLine(C.line.copy(alpha = 0.5f), Offset(0f, py), Offset(size.width, py), 1f); py += g }
                }
                AndroidView(factory = { CrosshairView(it) }, update = { it.cfg = x.copy(ox = 0, oy = 0) }, modifier = Modifier.size(160.dp))
            }
            Spacer(Modifier.height(6.dp))
            note?.let { T(it, 9, C.dim, max = 2); Spacer(Modifier.height(4.dp)) }
            Btn(if (testing) "Tampil di layar…" else "Tes di layar 5 detik", enabled = !testing, mod = Modifier.fillMaxWidth()) {
                if (!Settings.canDrawOverlays(app)) { note = "Izin overlay belum aktif. Buka ulang aplikasi setelah Shizuku siap."; return@Btn }
                testing = true; note = "Pindah ke layar lain, crosshair tampil 5 detik."
                scope.launch {
                    Overlays.showCrosshair(app); delay(5000)
                    if (!Tuner.active(app)) Overlays.hideCrosshair(app)
                    testing = false; note = null
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier.weight(1.15f).fillMaxHeight().panel(d = 12.dp).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Label("Gaya")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..5).forEach { i -> StyleTile(i, x, x.style == i, Modifier.weight(1f)) { upd(x.copy(style = i)) } }
            }
            Label("Warna")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colors.forEach { c ->
                    Box(Modifier.size(24.dp).background(Color(c)).border(2.dp, if (x.color == c) C.text else Color.Transparent).tap { upd(x.copy(color = c)) })
                }
            }
            Slide("Ukuran", x.size, 4, 40, "dp") { upd(x.copy(size = it)) }
            Slide("Ketebalan", x.thick, 1, 6, "dp") { upd(x.copy(thick = it)) }
            Slide("Celah tengah", x.gap, 0, 20, "dp") { upd(x.copy(gap = it)) }
            Slide("Opasitas", x.alpha, 20, 100, "%") { upd(x.copy(alpha = it)) }
            Slide("Geser X", x.ox, -80, 80, "dp") { upd(x.copy(ox = it)) }
            Slide("Geser Y", x.oy, -80, 80, "dp") { upd(x.copy(oy = it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tog("Titik tengah", x.dot, Modifier.weight(1f)) { upd(x.copy(dot = it)) }
                Tog("Outline hitam", x.outline, Modifier.weight(1f)) { upd(x.copy(outline = it)) }
            }
            T("Aktifkan per game lewat toggle Crosshair di tab GAME.", 9, C.dim)
        }
    }
}
