package com.nova.gamespace

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Hot = Color(0xFFFF4A3D)
private val Deep = Color(0xFF3A0508)

suspend fun startGame(ctx: Context, pkg: String) {
    val app = ctx.applicationContext
    val cfg = Store.cfg(app, pkg)
    withContext(Dispatchers.IO) { Tuner.engage(app, pkg, cfg, maxHz(app)) }
    Store.touch(app, pkg)
    ContextCompat.startForegroundService(ctx, Intent(ctx, SessionService::class.java).putExtra("pkg", pkg).putExtra("hud", cfg.hud).putExtra("cross", cfg.cross))
    ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { ctx.startActivity(it) }
}

private fun vivid(b: Bitmap): Color {
    val px = Bitmap.createScaledBitmap(b, 1, 1, true).getPixel(0, 0)
    val h = FloatArray(3); android.graphics.Color.colorToHSV(px, h)
    h[1] = h[1].coerceIn(0.55f, 0.9f); h[2] = h[2].coerceIn(0.45f, 0.75f)
    return Color(android.graphics.Color.HSVToColor(h))
}

/** Latar hidup: warna dominan ikon game + ikon raksasa melayang + kilau diagonal. */
@Composable
fun Backdrop(pkg: String) {
    val pm = LocalContext.current.packageManager
    val bmp = remember(pkg) { runCatching { pm.getApplicationIcon(pkg).toBitmap(128, 128) }.getOrNull() }
    val tint = remember(bmp) { bmp?.let { vivid(it) } ?: Hot }
    val d by rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(8000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "d",
    )
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(tint, Color(0xFF07080B)), Offset(0f, 0f), Offset(2200f, 1100f)))) {
        if (bmp != null) Image(
            bmp.asImageBitmap(), null,
            Modifier.align(Alignment.CenterEnd).offset(x = (90 - 40 * d).dp).requiredSize(560.dp)
                .graphicsLayer { alpha = 0.5f; rotationZ = -10f + 8f * d; scaleX = 1f + 0.06f * d; scaleY = 1f + 0.06f * d }.blur(18.dp),
        )
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * (0.15f + 0.6f * d)
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(0.13f), Color.Transparent), Offset(x, 0f), Offset(x + 260f, size.height)))
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xCC000000), Color.Transparent, Color(0x66000000)))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent, Color.Transparent, Deep.copy(0.9f)))))
    }
}

@Composable
fun Chip(text: String) = T(text, 10, Color.White.copy(0.85f), mono = true, bold = true, ls = 0.5f)

@Composable
fun TopBar(onAdd: () -> Unit) {
    val st by rememberStats()
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        T("GAME", 17, font = Cond, ls = 1.5f); T("◆", 12, Hot, mod = Modifier.padding(horizontal = 3.dp)); T("SPACE", 17, font = Cond, ls = 1.5f)
        Spacer(Modifier.width(18.dp))
        val s = st
        if (s != null) Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Chip("CPU ${AnimInt(s.cpu)}%"); Chip("RAM ${AnimInt(s.ramUsed * 100 / s.ramTotal.coerceAtLeast(1))}%")
            Chip("${f1(s.temp)}°C"); Chip("BAT ${AnimInt(s.bat)}%")
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(cut(8.dp)).background(Color.Black.copy(0.35f)).border(1.dp, Hot, cut(8.dp)).tap(onClick = onAdd).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { T("+ TAMBAH GAME", 10, Color.White, bold = true, ls = 1f) }
    }
}

@Composable
fun BottomTabs(tab: Int, set: (Int) -> Unit, mod: Modifier) {
    val shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Row(
        mod.clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF9A141B), Deep))).border(1.dp, Hot.copy(0.8f), shape)
            .padding(horizontal = 26.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        listOf("GAME", "BOOST", "MONITOR", "CROSS").forEachIndexed { i, n ->
            val on = i == tab
            val fg by animateColorAsState(if (on) Color.White else Color.White.copy(0.5f), tween(220), label = "tf")
            val w by animateDpAsState(if (on) 26.dp else 0.dp, tween(260), label = "tw")
            Column(Modifier.tap(scale = 0.9f) { set(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                T(n, 13, fg, font = Cond, ls = 1.4f)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.width(w).height(2.dp).background(Color.White))
            }
        }
    }
}

@Composable
fun Shell() {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var list by remember { mutableStateOf(Store.games(ctx)) }
    var sel by remember { mutableStateOf(list.firstOrNull()) }
    var picker by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Crossfade(sel.takeIf { tab == 0 }, animationSpec = tween(450), label = "wall") { g -> if (g != null) Backdrop(g) }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            Crossfade(tab, animationSpec = tween(260), label = "tab") { t ->
                when (t) {
                    0 -> Home(list, sel, { sel = it }, { p -> list = list - p; Store.setGames(ctx, list); sel = list.firstOrNull() }) { picker = true }
                    else -> Box(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 46.dp, bottom = 46.dp)) {
                        when (t) { 1 -> Boost(); 2 -> Monitor(); else -> CrossScreen() }
                    }
                }
            }
            TopBar { picker = true }
            BottomTabs(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
        }
    }
    if (picker) Picker(list, { picker = false }) { pkg ->
        list = list + pkg; Store.setGames(ctx, list); sel = pkg; picker = false
    }
}

@Composable
fun Home(list: List<String>, sel: String?, onSel: (String) -> Unit, onRemove: (String) -> Unit, onAdd: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var tune by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val ls = rememberLazyListState()
    LaunchedEffect(sel) { list.indexOf(sel).takeIf { it >= 0 }?.let { ls.animateScrollToItem((it - 1).coerceAtLeast(0)) } }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.align(Alignment.CenterStart).padding(start = 16.dp, top = 48.dp, bottom = 48.dp).width(72.dp),
            state = ls, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            itemsIndexed(list, key = { _, p -> p }) { _, pkg ->
                val on = pkg == sel
                val sz by animateDpAsState(if (on) 62.dp else 50.dp, spring(0.55f, Spring.StiffnessMedium), label = "is")
                Box(Modifier.fillMaxWidth().height(66.dp).tap(scale = 0.9f) { onSel(pkg) }, contentAlignment = Alignment.Center) {
                    if (on) Box(Modifier.align(Alignment.CenterStart).width(4.dp).height(34.dp).background(Hot))
                    Box(Modifier.size(sz).clip(RoundedCornerShape(14.dp)).border(if (on) 2.dp else 0.dp, if (on) Hot else Color.Transparent, RoundedCornerShape(14.dp))) { AppIcon(pkg, sz) }
                }
            }
        }
        if (sel == null) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            T("Belum ada game", 16, font = Cond); Spacer(Modifier.height(10.dp)); Btn("Tambah game") { onAdd() }
        } else {
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 30.dp, bottom = 10.dp).width(320.dp), horizontalAlignment = Alignment.End) {
                AnimatedContent(
                    sel, label = "title",
                    transitionSpec = { (fadeIn(tween(320)) + slideInHorizontally(tween(320)) { it / 6 }) togetherWith fadeOut(tween(140)) },
                ) { g ->
                    key(tick) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                            T("TERAKHIR DIMAINKAN · ${ago(Store.last(ctx, g))}".uppercase(), 9, Color.White.copy(0.7f), bold = true, ls = 1.2f)
                            Spacer(Modifier.height(4.dp))
                            T(appLabel(ctx, g), 34, font = Cond, ls = 0.5f, max = 2)
                            Spacer(Modifier.height(2.dp))
                            T("Waktu main ${dur(Store.time(ctx, g))} · ${Store.launches(ctx, g)}× dibuka", 10, Color.White.copy(0.7f))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                val pulse by rememberInfiniteTransition(label = "p").animateFloat(0.35f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pa")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(cut(8.dp)).background(Color.Black.copy(0.4f)).border(1.dp, Color.White.copy(0.35f), cut(8.dp)).tap { tune = true },
                        contentAlignment = Alignment.Center,
                    ) { T("≡", 22, Color.White, bold = true) }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.width(160.dp).height(44.dp).clip(cut(10.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFF7A45), Color(0xFFD01F25))))
                            .border(1.5.dp, Color.White.copy(pulse), cut(10.dp))
                            .tap(!busy) { busy = true; scope.launch { startGame(ctx, sel); tick++; busy = false } },
                        contentAlignment = Alignment.Center,
                    ) { T(if (busy) "MENYIAPKAN…" else "BUKA", 18, Color.White, font = Cond, ls = 3f) }
                }
            }
        }
    }
    if (tune && sel != null) Dialog({ tune = false }, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.width(460.dp).height(300.dp).panel(d = 12.dp)) {
            Detail(sel) { tune = false; onRemove(sel) }
        }
    }
}
