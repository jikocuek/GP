package com.nova.gamespace

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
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
fun App() {
    val ctx = LocalContext.current
    LaunchedEffect(Gate.state) {
        if (Gate.state == SState.READY) withContext(Dispatchers.IO) { Tuner.bootstrap(ctx.applicationContext) }
    }
    Box(
        Modifier.fillMaxSize().background(C.bg).windowInsetsPadding(WindowInsets.displayCutout)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) { if (Gate.state == SState.READY) Shell() else GateScreen() }
}

// ───────────── Gate ─────────────
@Composable
fun GateStep(n: Int, label: String, done: Boolean) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).background(if (done) C.ok else C.panel2), contentAlignment = Alignment.Center) {
            T(if (done) "✓" else "$n", 12, if (done) C.bg else C.dim, bold = true)
        }
        Spacer(Modifier.width(12.dp))
        T(label, 14, if (done) C.text else C.dim, bold = done)
    }
}

@Composable
fun GateScreen() {
    val ctx = LocalContext.current
    val s = Gate.state
    fun open(url: String) = ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 28.dp)) {
            Label("Game Space · v1.0")
            Spacer(Modifier.height(8.dp))
            T("AKTIFKAN\nSHIZUKU", 46, font = Cond, ls = 1f)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(56.dp).height(4.dp).background(C.acc))
            Spacer(Modifier.height(12.dp))
            T("Game Space memakai Shizuku untuk mengatur Game Mode, Jangan Ganggu, refresh rate, dan membersihkan RAM. Tanpa Shizuku aplikasi tidak dapat digunakan.", 13, C.dim)
        }
        Column(Modifier.weight(1f).panel(d = 14.dp).padding(18.dp)) {
            GateStep(1, "Shizuku terpasang", s != SState.NOT_INSTALLED)
            GateStep(2, "Shizuku sedang berjalan", s == SState.NEED_PERMISSION)
            GateStep(3, "Izin untuk Game Space", false)
            Spacer(Modifier.height(14.dp))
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
            Spacer(Modifier.height(8.dp))
            Btn("Cek ulang", false, mod = Modifier.fillMaxWidth()) { Gate.refresh(ctx) }
            Spacer(Modifier.height(10.dp))
            T("Menjalankan Shizuku: Opsi pengembang → Debugging nirkabel → buka Shizuku → Mulai.", 10, C.dim)
        }
    }
}

// ───────────── Shell ─────────────
@Composable
fun Shell() {
    var tab by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(96.dp).fillMaxHeight().panel().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("GS", 24, C.acc, font = Cond)
            Spacer(Modifier.height(18.dp))
            listOf("GAME", "BOOST", "MONITOR").forEachIndexed { i, n ->
                Box(Modifier.fillMaxWidth().tap { tab = i }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    if (tab == i) Box(Modifier.align(Alignment.CenterStart).width(3.dp).height(22.dp).background(C.acc))
                    T(n, 11, if (tab == i) C.text else C.dim, bold = true, ls = 1.2f)
                }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).background(C.ok))
            Spacer(Modifier.height(4.dp))
            T("SHIZUKU", 9, C.dim, bold = true, ls = 1f)
            T(if (Gate.uid == 0) "ROOT" else "ADB", 9, C.ok, bold = true, ls = 1f)
        }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (tab) { 0 -> Games(); 1 -> Boost(); else -> Monitor() }
        }
    }
}

// ───────────── Games ─────────────
@Composable
fun Games() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(Store.games(ctx)) }
    var sel by remember { mutableStateOf(list.firstOrNull()) }
    var picker by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1.25f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                T("GAME SPACE", 28, font = Cond, ls = 1f)
                Spacer(Modifier.weight(1f))
                Label("${list.size} game")
            }
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                GridCells.Adaptive(112.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list, key = { it }) { pkg ->
                    Column(
                        Modifier.fillMaxWidth().aspectRatio(1f).panel(pkg == sel).tap { sel = pkg }.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        AppIcon(pkg, 52.dp)
                        Spacer(Modifier.height(8.dp))
                        T(appLabel(ctx, pkg), 11, bold = true, max = 1)
                    }
                }
                item {
                    Column(
                        Modifier.fillMaxWidth().aspectRatio(1f).panel().tap { picker = true },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        T("+", 30, C.acc, font = Cond)
                        T("TAMBAH", 10, C.dim, bold = true, ls = 1.2f)
                    }
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f).fillMaxHeight().panel(d = 14.dp)) {
            val s = sel
            if (s == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("Tambahkan game untuk memulai", 12, C.dim) }
            else Detail(s) {
                list = list - s; Store.setGames(ctx, list); sel = list.firstOrNull()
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
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(pkg, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column { T(appLabel(ctx, pkg), 16, bold = true, max = 1); T(pkg, 10, C.dim, mono = true, max = 1) }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Label("Mode kinerja")
            Spacer(Modifier.height(6.dp))
            Seg(listOf("Standar", "Performa", "Ekstrem"), cfg.mode) { upd(cfg.copy(mode = it)) }
            Spacer(Modifier.height(6.dp))
            Tog("Bersihkan RAM", "Tutup proses latar belakang sebelum main", cfg.clean) { upd(cfg.copy(clean = it)) }
            Tog("Jangan ganggu", "Blokir notifikasi non-prioritas", cfg.dnd) { upd(cfg.copy(dnd = it)) }
            Tog("Refresh rate maksimum", "Paksa ${maxHz(ctx)}Hz selama sesi", cfg.refresh) { upd(cfg.copy(refresh = it)) }
            Tog("Matikan animasi sistem", "Transisi sistem 0x selama sesi", cfg.anim) { upd(cfg.copy(anim = it)) }
            Tog("Kunci kecerahan manual", "Cegah auto-brightness berubah", cfg.bright) { upd(cfg.copy(bright = it)) }
            Tog("HUD performa", "CPU, RAM, suhu di atas game", cfg.hud) { upd(cfg.copy(hud = it)) }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Btn("Hapus", false) { onRemove() }
            Spacer(Modifier.width(10.dp))
            Btn(if (busy) "Menyiapkan…" else "Mulai", enabled = !busy, mod = Modifier.weight(1f)) {
                busy = true
                scope.launch {
                    val app = ctx.applicationContext
                    withContext(Dispatchers.IO) { Tuner.engage(app, pkg, cfg, maxHz(app)) }
                    ContextCompat.startForegroundService(ctx, Intent(ctx, SessionService::class.java).putExtra("pkg", pkg).putExtra("hud", cfg.hud))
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
        Column(Modifier.fillMaxWidth(0.6f).fillMaxHeight(0.85f).panel(d = 14.dp).padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                T("TAMBAH GAME", 18, font = Cond, ls = 1f)
                Spacer(Modifier.weight(1f))
                T("TUTUP", 11, C.acc, bold = true, ls = 1.2f, mod = Modifier.tap { onDismiss() }.padding(6.dp))
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(apps, key = { it.first }) { app ->
                    Row(Modifier.fillMaxWidth().tap { onPick(app.first) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.first, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column { T(app.second, 13, bold = true, max = 1); T(app.first, 10, C.dim, mono = true, max = 1) }
                    }
                }
            }
        }
    }
}

// ───────────── Boost ─────────────
@Composable
fun Boost() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by rememberStats()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    val steps = Tuner.lastSteps
    val active = Tuner.active(ctx) || steps.isNotEmpty()
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxHeight().panel(d = 14.dp).padding(18.dp)) {
            Label("Memori tersedia")
            val s = st
            T(if (s == null) "—" else "${f1((s.ramTotal - s.ramUsed) / 1024f)} GB", 52, font = Cond)
            T(if (s == null) "" else "dari ${f1(s.ramTotal / 1024f)} GB total", 11, C.dim, mono = true)
            Spacer(Modifier.height(8.dp))
            if (s != null) SegBar(s.ramUsed.toFloat() / s.ramTotal)
            Spacer(Modifier.weight(1f))
            result?.let { T(it, 12, C.ok, mono = true); Spacer(Modifier.height(8.dp)) }
            Btn(if (busy) "Membersihkan…" else "Bersihkan RAM", enabled = !busy, mod = Modifier.fillMaxWidth()) {
                busy = true
                scope.launch {
                    val app = ctx.applicationContext
                    val before = freeMb(app)
                    val ok = withContext(Dispatchers.IO) { Sh.run("am kill-all").ok }
                    delay(800)
                    val after = freeMb(app)
                    result = if (ok) "Bebas $before MB → $after MB" else "Perintah gagal dijalankan"
                    busy = false
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).fillMaxHeight().panel(d = 14.dp).padding(18.dp)) {
            Label("Log eksekusi terakhir")
            Spacer(Modifier.height(8.dp))
            if (steps.isEmpty()) T("Belum ada sesi. Mulai game dari tab GAME.", 12, C.dim)
            LazyColumn(Modifier.weight(1f)) {
                items(steps) { s ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        T(if (s.ok) "OK " else "GAGAL ", 10, if (s.ok) C.ok else C.acc, mono = true, bold = true)
                        T(s.name, 12, mono = true)
                    }
                }
            }
            if (active) Btn("Pulihkan pengaturan", false, mod = Modifier.fillMaxWidth()) {
                scope.launch {
                    val app = ctx.applicationContext
                    app.stopService(Intent(app, SessionService::class.java))
                    withContext(Dispatchers.IO) { Tuner.restore(app) }
                }
            }
        }
    }
}

// ───────────── Monitor ─────────────
@Composable
fun Metric(label: String, value: String, unit: String, frac: Float, mod: Modifier) {
    Column(mod.panel(d = 14.dp).padding(16.dp)) {
        Label(label)
        Spacer(Modifier.height(10.dp))
        T(value, 40, mono = true, bold = true)
        T(unit, 11, C.dim, mono = true)
        Spacer(Modifier.weight(1f))
        SegBar(frac)
    }
}

@Composable
fun Monitor() {
    val s by rememberStats()
    Column(Modifier.fillMaxSize()) {
        T("MONITOR", 28, font = Cond, ls = 1f)
        Spacer(Modifier.height(10.dp))
        val x = s
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("CPU", "${x?.cpu ?: 0}", "% beban", (x?.cpu ?: 0) / 100f, Modifier.weight(1f).fillMaxHeight())
            Metric("Clock tertinggi", "${x?.mhz ?: 0}", "MHz / maks ${x?.maxMhz ?: 0}",
                if (x == null || x.maxMhz == 0) 0f else x.mhz.toFloat() / x.maxMhz, Modifier.weight(1f).fillMaxHeight())
            Metric("RAM", f1((x?.ramUsed ?: 0) / 1024f), "GB dipakai / ${f1((x?.ramTotal ?: 0) / 1024f)}",
                if (x == null || x.ramTotal == 0) 0f else x.ramUsed.toFloat() / x.ramTotal, Modifier.weight(1f).fillMaxHeight())
            Metric("Baterai", f1(x?.temp ?: 0f), "°C · ${x?.bat ?: 0}%", (x?.temp ?: 0f) / 50f, Modifier.weight(1f).fillMaxHeight())
        }
    }
}
