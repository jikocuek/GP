package com.nova.gamespace

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun maxHz(c: Context): Int = runCatching {
    c.getSystemService(DisplayManager::class.java).getDisplay(0).supportedModes.maxOf { it.refreshRate }.toInt()
}.getOrDefault(60)

fun appLabel(c: Context, pkg: String): String = runCatching {
    c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString()
}.getOrDefault(pkg)

fun ago(t: Long): String {
    if (t <= 0) return "belum pernah"
    val m = (System.currentTimeMillis() - t) / 60000
    return when { m < 1 -> "baru saja"; m < 60 -> "$m mnt lalu"; m < 1440 -> "${m / 60} jam lalu"; else -> "${m / 1440} hari lalu" }
}

@Composable
fun rememberStats(): State<Stats?> {
    val c = LocalContext.current.applicationContext
    return produceState<Stats?>(null) {
        while (true) { value = withContext(Dispatchers.IO) { StatsReader.read(c) }; delay(1500) }
    }
}

@Composable
fun AppIcon(pkg: String, size: Dp) {
    val pm = LocalContext.current.packageManager
    val bmp = remember(pkg) { runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
    if (bmp != null) Image(bmp, null, Modifier.size(size)) else Box(Modifier.size(size).background(C.panel2))
}

@Composable
fun AnimInt(v: Int): Int {
    val a by animateIntAsState(v, tween(500, easing = FastOutSlowInEasing), label = "n")
    return a
}

// ───────────── Root ─────────────
@Composable
fun App() {
    val ctx = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    var prog by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("Memulai") }
    LaunchedEffect(Unit) {
        status = "Memeriksa Shizuku"; prog = 0.2f; Gate.refresh(ctx); delay(450)
        status = "Membaca daftar game"; prog = 0.5f; withContext(Dispatchers.IO) { Store.games(ctx); maxHz(ctx) }; delay(400)
        status = "Menyiapkan layanan"; prog = 0.8f; delay(400)
        status = "Siap"; prog = 1f; delay(450)
        ready = true
    }
    LaunchedEffect(Gate.state) {
        if (Gate.state == SState.READY) withContext(Dispatchers.IO) { Tuner.bootstrap(ctx.applicationContext) }
    }
    Box(
        Modifier.fillMaxSize().background(C.bg).windowInsetsPadding(WindowInsets.displayCutout)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Crossfade(
            targetState = if (!ready) 0 else if (Gate.state == SState.READY) 2 else 1,
            animationSpec = tween(400), label = "root",
        ) { s -> when (s) { 0 -> Splash(prog, status); 1 -> GateScreen(); else -> Shell() } }
    }
}

// ───────────── Splash ─────────────
fun DrawScope.diamond(scale: Float, color: Color, stroke: Float?) {
    val cx = size.width / 2; val cy = size.height / 2; val r = size.width / 2 * scale
    val p = Path().apply { moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close() }
    if (stroke == null) drawPath(p, color) else drawPath(p, color, style = Stroke(stroke))
}

@Composable
fun Splash(progress: Float, status: String) {
    val inf = rememberInfiniteTransition(label = "splash")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "rot")
    val pulse by inf.animateFloat(0.5f, 0.95f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val p by animateFloatAsState(progress, tween(450, easing = FastOutSlowInEasing), label = "sp")
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) { intro.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(Modifier.graphicsLayer { alpha = intro.value; translationY = (1f - intro.value) * 20f }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp)) {
                Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = rot }) { diamond(1f, C.acc, 3.dp.toPx()) }
                Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = -rot * 1.6f; alpha = 0.45f }) { diamond(0.72f, C.text, 1.5.dp.toPx()) }
                Canvas(Modifier.fillMaxSize()) { diamond(0.3f * pulse + 0.1f, C.acc, null) }
            }
            Spacer(Modifier.width(22.dp))
            Column(Modifier.width(230.dp)) {
                T("GAME SPACE", 26, font = Cond, ls = 3f)
                Spacer(Modifier.height(10.dp))
                SegBar(p)
                Spacer(Modifier.height(6.dp))
                Row {
                    T(status.uppercase(), 9, C.dim, mono = true, ls = 1f, mod = Modifier.weight(1f))
                    T("${(p * 100).toInt()}%", 9, C.acc, mono = true, bold = true)
                }
            }
        }
    }
}

// ───────────── Gate ─────────────
@Composable
fun GateStep(n: Int, label: String, done: Boolean) {
    val bg by animateColorAsState(if (done) C.ok else C.panel2, tween(300), label = "gs")
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).background(bg), contentAlignment = Alignment.Center) {
            T(if (done) "✓" else "$n", 11, if (done) C.bg else C.dim, bold = true)
        }
        Spacer(Modifier.width(10.dp))
        T(label, 13, if (done) C.text else C.dim, bold = done)
    }
}

@Composable
fun GateScreen() {
    val ctx = LocalContext.current
    val s = Gate.state
    fun open(url: String) = ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 22.dp)) {
            Label("Game Space · v1.0")
            Spacer(Modifier.height(6.dp))
            T("AKTIFKAN\nSHIZUKU", 34, font = Cond, ls = 1f)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(44.dp).height(3.dp).background(C.acc))
            Spacer(Modifier.height(10.dp))
            T("Game Space memakai Shizuku untuk mengatur Game Mode, Jangan Ganggu, refresh rate, RAM, screenshot, dan rekam layar. Tanpa Shizuku aplikasi tidak dapat digunakan.", 11, C.dim)
        }
        Column(Modifier.weight(1f).panel(d = 12.dp).padding(16.dp)) {
            GateStep(1, "Shizuku terpasang", s != SState.NOT_INSTALLED)
            GateStep(2, "Shizuku sedang berjalan", s == SState.NEED_PERMISSION)
            GateStep(3, "Izin untuk Game Space", false)
            Spacer(Modifier.height(12.dp))
            Btn(
                when (s) { SState.NOT_INSTALLED -> "Unduh Shizuku"; SState.NOT_RUNNING -> "Buka Shizuku"; else -> "Beri izin" },
                mod = Modifier.fillMaxWidth(),
            ) {
                when (s) {
                    SState.NOT_INSTALLED -> open("https://shizuku.rikka.app/download/")
                    SState.NOT_RUNNING -> ctx.packageManager.getLaunchIntentForPackage(Gate.PKG)?.let { ctx.startActivity(it) }
                    else -> Gate.request()
                }
            }
            Spacer(Modifier.height(6.dp))
            Btn("Cek ulang", false, mod = Modifier.fillMaxWidth()) { Gate.refresh(ctx) }
            Spacer(Modifier.height(8.dp))
            T("Mulai Shizuku: Opsi pengembang → Debugging nirkabel → buka Shizuku → Mulai.", 9, C.dim)
        }
    }
}

// ───────────── Shell ─────────────
@Composable
fun RailItem(name: String, sel: Boolean, onClick: () -> Unit) {
    val h by animateDpAsState(if (sel) 22.dp else 0.dp, tween(250), label = "rh")
    val fg by animateColorAsState(if (sel) C.text else C.dim, tween(250), label = "rf")
    Box(Modifier.fillMaxWidth().tap(scale = 0.92f, onClick = onClick).padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.align(Alignment.CenterStart).width(3.dp).height(h).background(C.acc))
        T(name, 9, fg, bold = true, ls = 1.1f)
    }
}

@Composable
fun Shell() {
    var tab by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(66.dp).fillMaxHeight().panel().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("GS", 20, C.acc, font = Cond)
            Spacer(Modifier.height(10.dp))
            listOf("GAME", "BOOST", "MONITOR", "CROSS").forEachIndexed { i, n -> RailItem(n, tab == i) { tab = i } }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(7.dp).background(C.ok))
            Spacer(Modifier.height(3.dp))
            T("SHIZUKU", 8, C.dim, bold = true, ls = 0.8f)
            T(if (Gate.uid == 0) "ROOT" else "ADB", 8, C.ok, bold = true, ls = 0.8f)
        }
        Spacer(Modifier.width(10.dp))
        AnimatedContent(
            targetState = tab, modifier = Modifier.weight(1f).fillMaxHeight(), label = "tab",
            transitionSpec = {
                (fadeIn(tween(260)) + slideInHorizontally(tween(280)) { w -> if (targetState > initialState) w / 14 else -w / 14 }) togetherWith fadeOut(tween(120))
            },
        ) { t -> Box(Modifier.fillMaxSize()) { when (t) { 0 -> Games(); 1 -> Boost(); 2 -> Monitor(); else -> CrossScreen() } } }
    }
}

// ───────────── Games ─────────────
@Composable
fun GameTile(index: Int, sel: Boolean, content: @Composable ColumnScope.() -> Unit, onClick: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(index * 45L); shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(320, easing = FastOutSlowInEasing), label = "tile")
    Column(
        Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer { alpha = a; translationY = (1f - a) * 16f }
            .panel(sel).tap(onClick = onClick).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = content,
    )
}

@Composable
fun Games() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(Store.games(ctx)) }
    var sel by remember { mutableStateOf(list.firstOrNull()) }
    var picker by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(0.9f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                T("GAME SPACE", 20, font = Cond, ls = 1f)
                Spacer(Modifier.weight(1f))
                Label("${list.size} game")
            }
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                GridCells.Adaptive(84.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(list, key = { _, p -> p }) { i, pkg ->
                    GameTile(i, pkg == sel, {
                        AppIcon(pkg, 40.dp)
                        Spacer(Modifier.height(5.dp))
                        T(appLabel(ctx, pkg), 10, bold = true, max = 1)
                    }) { sel = pkg }
                }
                item {
                    GameTile(list.size, false, {
                        T("+", 26, C.acc, font = Cond)
                        T("TAMBAH", 9, C.dim, bold = true, ls = 1f)
                    }) { picker = true }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1.1f).fillMaxHeight().panel(d = 12.dp)) {
            val s = sel
            Crossfade(targetState = s, animationSpec = tween(220), label = "detail") { g ->
                if (g == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("Tambahkan game untuk memulai", 11, C.dim) }
                else Detail(g) { list = list - g; Store.setGames(ctx, list); sel = list.firstOrNull() }
            }
        }
    }
    if (picker) Picker(list, { picker = false }) { pkg ->
        list = list + pkg; Store.setGames(ctx, list); sel = pkg; picker = false
    }
}

@Composable
fun Detail(pkg: String, onRemove: () -> Unit) {
    val ctx = LocalContext.current
    var cfg by remember(pkg) { mutableStateOf(Store.cfg(ctx, pkg)) }
    fun upd(n: GameCfg) { cfg = n; Store.save(ctx, pkg, n) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var info by remember(pkg) { mutableStateOf("${Store.launches(ctx, pkg)}× main · terakhir ${ago(Store.last(ctx, pkg))}") }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(pkg, 34.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                T(appLabel(ctx, pkg), 14, bold = true, max = 1)
                T(info, 9, C.dim, mono = true, max = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("Mode kinerja")
            Seg(listOf("Standar", "Performa", "Ekstrem"), cfg.mode) { upd(cfg.copy(mode = it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tog("Bersihkan RAM", cfg.clean, Modifier.weight(1f)) { upd(cfg.copy(clean = it)) }
                Tog("Jangan ganggu", cfg.dnd, Modifier.weight(1f)) { upd(cfg.copy(dnd = it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tog("Refresh ${maxHz(ctx)}Hz", cfg.refresh, Modifier.weight(1f)) { upd(cfg.copy(refresh = it)) }
                Tog("Animasi sistem off", cfg.anim, Modifier.weight(1f)) { upd(cfg.copy(anim = it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tog("Kunci kecerahan", cfg.bright, Modifier.weight(1f)) { upd(cfg.copy(bright = it)) }
                Tog("HUD ROG", cfg.hud, Modifier.weight(1f)) { upd(cfg.copy(hud = it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tog("Crosshair", cfg.cross, Modifier.weight(1f)) { upd(cfg.copy(cross = it)) }
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Btn("Hapus", false) { onRemove() }
            Spacer(Modifier.width(8.dp))
            Btn(if (busy) "Menyiapkan…" else "Mulai", enabled = !busy, mod = Modifier.weight(1f)) {
                busy = true
                scope.launch {
                    val app = ctx.applicationContext
                    withContext(Dispatchers.IO) { Tuner.engage(app, pkg, cfg, maxHz(app)) }
                    Store.touch(app, pkg)
                    info = "${Store.launches(app, pkg)}× main · terakhir baru saja"
                    ContextCompat.startForegroundService(ctx, Intent(ctx, SessionService::class.java).putExtra("pkg", pkg).putExtra("hud", cfg.hud).putExtra("cross", cfg.cross))
                    ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { ctx.startActivity(it) }
                    busy = false
                }
            }
        }
    }
}

@Composable
fun Picker(exclude: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .filter { it.first != ctx.packageName && it.first !in exclude }
                .sortedBy { it.second.lowercase() }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(0.62f).fillMaxHeight(0.88f).panel(d = 12.dp).padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                T("TAMBAH GAME", 16, font = Cond, ls = 1f)
                Spacer(Modifier.weight(1f))
                T("TUTUP", 10, C.acc, bold = true, ls = 1.2f, mod = Modifier.tap { onDismiss() }.padding(6.dp))
            }
            Spacer(Modifier.height(6.dp))
            if (apps.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("Memuat…", 11, C.dim) }
            LazyColumn {
                items(apps, key = { it.first }) { app ->
                    Row(Modifier.fillMaxWidth().tap(scale = 0.98f) { onPick(app.first) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.first, 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Column { T(app.second, 12, bold = true, max = 1); T(app.first, 9, C.dim, mono = true, max = 1) }
                    }
                }
            }
        }
    }
}

// ───────────── Boost ─────────────
@Composable
fun Tool(title: String, sub: String, active: Boolean, mod: Modifier, onClick: () -> Unit) {
    val blink by rememberInfiniteTransition(label = "blink").animateFloat(1f, 0.25f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "b")
    Column(mod.panel(active).tap(onClick = onClick).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (active) { Box(Modifier.size(7.dp).graphicsLayer { alpha = blink }.background(C.acc)); Spacer(Modifier.width(6.dp)) }
            T(title.uppercase(), 11, bold = true, ls = 1f)
        }
        T(sub, 9, C.dim, max = 1)
    }
}

@Composable
fun Boost() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by rememberStats()
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val steps = Tuner.lastSteps
    val active = Tuner.active(ctx) || steps.isNotEmpty()
    LaunchedEffect(Unit) { while (true) { withContext(Dispatchers.IO) { Tools.syncRec() }; delay(2000) } }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxHeight().panel(d = 12.dp).padding(14.dp)) {
            Label("Memori tersedia")
            val s = st
            T(if (s == null) "—" else "${f1((s.ramTotal - s.ramUsed) / 1024f)} GB", 38, font = Cond)
            T(if (s == null) "" else "dari ${f1(s.ramTotal / 1024f)} GB total", 10, C.dim, mono = true)
            Spacer(Modifier.height(8.dp))
            SegBar(if (s == null) 0f else s.ramUsed.toFloat() / s.ramTotal)
            Spacer(Modifier.weight(1f))
            msg?.let { T(it, 10, C.ok, mono = true, max = 2); Spacer(Modifier.height(6.dp)) }
            Btn(if (busy) "Membersihkan…" else "Bersihkan RAM", enabled = !busy, mod = Modifier.fillMaxWidth()) {
                busy = true
                scope.launch {
                    val app = ctx.applicationContext
                    val before = freeMb(app)
                    val ok = withContext(Dispatchers.IO) { Sh.run("am kill-all").ok }
                    delay(800)
                    msg = if (ok) "Bebas $before MB → ${freeMb(app)} MB" else "Perintah gagal dijalankan"
                    busy = false
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tool("Screenshot", "Simpan ke Pictures/GameSpace", false, Modifier.weight(1f)) {
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { Tools.screenshot() }
                        msg = if (r.ok) "Tersimpan: ${r.out.substringAfterLast('/')}" else "Screenshot gagal"
                    }
                }
                Tool(if (Tools.recording) "Stop rekam" else "Rekam layar", "Movies/GameSpace · maks 3 mnt", Tools.recording, Modifier.weight(1f)) {
                    scope.launch {
                        val on = withContext(Dispatchers.IO) { Tools.toggleRec() }
                        msg = if (on) "Merekam…" else "Rekaman disimpan"
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f).fillMaxWidth().panel(d = 12.dp).padding(12.dp)) {
                Label("Log eksekusi terakhir")
                Spacer(Modifier.height(6.dp))
                if (steps.isEmpty()) T("Belum ada sesi. Mulai game dari tab GAME.", 11, C.dim)
                LazyColumn(Modifier.weight(1f)) {
                    items(steps) { s ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            T(if (s.ok) "OK    " else "GAGAL ", 9, if (s.ok) C.ok else C.acc, mono = true, bold = true)
                            T(s.name, 10, mono = true, max = 1)
                        }
                    }
                }
                if (active) {
                    Spacer(Modifier.height(6.dp))
                    Btn("Pulihkan pengaturan", false, mod = Modifier.fillMaxWidth()) {
                        scope.launch {
                            val app = ctx.applicationContext
                            app.stopService(Intent(app, SessionService::class.java))
                            withContext(Dispatchers.IO) { Tuner.restore(app) }
                        }
                    }
                }
            }
        }
    }
}

// ───────────── Monitor ─────────────
@Composable
fun Metric(label: String, value: String, unit: String, frac: Float, mod: Modifier) {
    Column(mod.panel(d = 12.dp).padding(12.dp)) {
        Label(label)
        Spacer(Modifier.height(6.dp))
        T(value, 28, mono = true, bold = true)
        T(unit, 9, C.dim, mono = true, max = 2)
        Spacer(Modifier.weight(1f))
        SegBar(frac)
    }
}

@Composable
fun Monitor() {
    val s by rememberStats()
    val hist = remember { mutableStateListOf<Int>() }
    LaunchedEffect(s) { s?.let { hist.add(it.cpu); if (hist.size > 40) hist.removeAt(0) } }
    val x = s
    val cpu = AnimInt(x?.cpu ?: 0)
    val mhz = AnimInt(x?.mhz ?: 0)
    Column(Modifier.fillMaxSize()) {
        T("MONITOR", 20, font = Cond, ls = 1f)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric("CPU", "$cpu", "% beban", cpu / 100f, Modifier.weight(1f).fillMaxHeight())
            Metric("Clock", "$mhz", "MHz · maks ${x?.maxMhz ?: 0}", if (x == null || x.maxMhz == 0) 0f else x.mhz.toFloat() / x.maxMhz, Modifier.weight(1f).fillMaxHeight())
            Metric("RAM", f1((x?.ramUsed ?: 0) / 1024f), "GB / ${f1((x?.ramTotal ?: 0) / 1024f)} GB", if (x == null || x.ramTotal == 0) 0f else x.ramUsed.toFloat() / x.ramTotal, Modifier.weight(1f).fillMaxHeight())
            Metric("Baterai", f1(x?.temp ?: 0f), "°C · ${x?.bat ?: 0}%", (x?.temp ?: 0f) / 50f, Modifier.weight(1f).fillMaxHeight())
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().height(78.dp).panel(d = 12.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Label("Riwayat CPU · 60 detik")
            Spacer(Modifier.height(4.dp))
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                drawLine(C.line, Offset(0f, h / 2), Offset(w, h / 2), 1.dp.toPx())
                if (hist.size > 1) {
                    val path = Path()
                    hist.forEachIndexed { i, v ->
                        val px = w * i / 39f; val py = h - h * v / 100f
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(path, C.acc, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}
