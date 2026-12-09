package com.nova.gamespace

import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val bg = Color(0xFF07080B)
    val panel = Color(0xFF16090C)
    val panel2 = Color(0xFF211014)
    val line = Color(0xFF3A1A1F)
    val text = Color(0xFFE8EAEE)
    val dim = Color(0xFF8A90A0)
    val acc = Color(0xFFE5282D)
    val ok = Color(0xFF4ADE80)
}

val Cond = FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))
val Mono = FontFamily.Monospace

fun cut(d: Dp = 8.dp) = CutCornerShape(topStart = 0.dp, topEnd = d, bottomEnd = 0.dp, bottomStart = d)

@Composable
fun Modifier.panel(sel: Boolean = false, d: Dp = 8.dp, depth: Dp = 3.dp): Modifier {
    val bc by animateColorAsState(if (sel) C.acc else C.line, tween(220), label = "pb")
    val ex by animateColorAsState(if (sel) Color(0xFF5A0F14) else Color(0xFF05060A), tween(220), label = "pe")
    val shape = cut(d)
    return this.drawBehind {
        val o = shape.createOutline(size, layoutDirection, this)
        translate(depth.toPx(), depth.toPx()) { drawOutline(o, ex) }
    }.clip(shape).background(C.panel.copy(alpha = 0.95f)).border(1.dp, bc, shape)
}

/** Kartu miring 3D mengikuti titik sentuh, lalu memantul kembali. */
@Composable
fun Modifier.tilt(max: Float = 8f): Modifier {
    var tx by remember { mutableFloatStateOf(0f) }
    var ty by remember { mutableFloatStateOf(0f) }
    val ax by animateFloatAsState(tx, spring(0.6f, Spring.StiffnessMediumLow), label = "tx")
    val ay by animateFloatAsState(ty, spring(0.6f, Spring.StiffnessMediumLow), label = "ty")
    return this.pointerInput(Unit) {
        awaitEachGesture {
            val d = awaitFirstDown(requireUnconsumed = false)
            fun upd(p: Offset) {
                ty = ((p.x / size.width - 0.5f) * 2f).coerceIn(-1f, 1f) * max
                tx = -((p.y / size.height - 0.5f) * 2f).coerceIn(-1f, 1f) * max
            }
            upd(d.position)
            do {
                val e = awaitPointerEvent()
                e.changes.firstOrNull()?.let { upd(it.position) }
            } while (e.changes.any { it.pressed })
            tx = 0f; ty = 0f
        }
    }.graphicsLayer { rotationX = ax; rotationY = ay; cameraDistance = 14f * density }
}

@Composable
fun Modifier.tap(enabled: Boolean = true, scale: Float = 0.95f, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pr by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pr) scale else 1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "tap")
    return this.graphicsLayer { scaleX = sc; scaleY = sc; alpha = if (pr) 0.85f else 1f }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun T(
    text: String, size: Int = 12, color: Color = C.text, mono: Boolean = false, bold: Boolean = false,
    ls: Float = 0f, font: FontFamily? = null, mod: Modifier = Modifier, max: Int = Int.MAX_VALUE,
) = BasicText(
    text = text, modifier = mod,
    style = TextStyle(
        color = color, fontSize = size.sp, fontFamily = if (mono) Mono else font,
        fontWeight = if (bold) FontWeight.Bold else null, letterSpacing = ls.sp,
    ),
    maxLines = max, overflow = TextOverflow.Ellipsis,
)

@Composable
fun Label(s: String) = T(s.uppercase(), 9, C.dim, bold = true, ls = 1.4f)

@Composable
fun Btn(text: String, primary: Boolean = true, enabled: Boolean = true, mod: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (primary && enabled) C.acc else C.panel2, tween(200), label = "bb")
    Box(
        mod.clip(cut()).background(bg)
            .then(if (primary && enabled) Modifier else Modifier.border(1.dp, C.line, cut()))
            .tap(enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { T(text.uppercase(), 12, if (primary && enabled) Color.White else if (enabled) C.text else C.dim, bold = true, ls = 1.1f) }
}

@Composable
fun Sw(on: Boolean) {
    val x by animateDpAsState(if (on) 16.dp else 0.dp, tween(220), label = "swx")
    val c by animateColorAsState(if (on) C.acc else C.line, tween(220), label = "swc")
    Box(Modifier.size(30.dp, 14.dp).background(c), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.padding(2.dp).offset(x = x).size(10.dp).background(if (on) C.bg else C.dim))
    }
}

@Composable
fun Tog(label: String, on: Boolean, mod: Modifier = Modifier, set: (Boolean) -> Unit) {
    val bg by animateColorAsState(if (on) C.acc.copy(alpha = 0.14f) else C.panel2, tween(220), label = "tb")
    val bd by animateColorAsState(if (on) C.acc else C.line, tween(220), label = "td")
    Row(
        mod.clip(cut(6.dp)).background(bg).border(1.dp, bd, cut(6.dp)).tap(scale = 0.97f) { set(!on) }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(label, 11, bold = true, mod = Modifier.weight(1f), max = 2)
        Spacer(Modifier.width(6.dp))
        Sw(on)
    }
}

@Composable
fun SegItem(text: String, sel: Boolean, mod: Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (sel) C.acc else C.panel2, tween(220), label = "sg")
    val fg by animateColorAsState(if (sel) Color.White else C.dim, tween(220), label = "sf")
    Box(mod.background(bg).tap(scale = 0.97f, onClick = onClick).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        T(text.uppercase(), 10, fg, bold = true, ls = 1f)
    }
}

@Composable
fun Seg(opts: List<String>, sel: Int, set: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().border(1.dp, C.line)) {
        opts.forEachIndexed { i, o -> SegItem(o, i == sel, Modifier.weight(1f)) { set(i) } }
    }
}

@Composable
fun SegBar(frac: Float) {
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), tween(600, easing = FastOutSlowInEasing), label = "bar")
    val on = Math.round(f * 16)
    Row(Modifier.fillMaxWidth().height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(16) { Box(Modifier.weight(1f).fillMaxHeight().background(if (it < on) C.acc else C.line)) }
    }
}
