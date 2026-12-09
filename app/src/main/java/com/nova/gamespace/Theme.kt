package com.nova.gamespace

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val bg = Color(0xFF0B0C0F)
    val panel = Color(0xFF14161B)
    val panel2 = Color(0xFF1C1F26)
    val line = Color(0xFF2B2F39)
    val text = Color(0xFFE8EAEE)
    val dim = Color(0xFF8A90A0)
    val acc = Color(0xFFFF5B2E)
    val ok = Color(0xFF4ADE80)
}

val Cond = FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))
val Mono = FontFamily.Monospace

fun cut(d: Dp = 10.dp) = CutCornerShape(topStart = 0.dp, topEnd = d, bottomEnd = 0.dp, bottomStart = d)

fun Modifier.panel(sel: Boolean = false, d: Dp = 10.dp): Modifier =
    this.clip(cut(d)).background(C.panel).border(1.dp, if (sel) C.acc else C.line, cut(d))

@Composable
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pr by src.collectIsPressedAsState()
    return this.graphicsLayer { alpha = if (pr) 0.65f else 1f }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun T(
    text: String, size: Int = 13, color: Color = C.text, mono: Boolean = false, bold: Boolean = false,
    ls: Float = 0f, font: FontFamily? = null, mod: Modifier = Modifier, max: Int = Int.MAX_VALUE,
) = androidx.compose.foundation.text.BasicText(
    text = text,
    modifier = mod,
    style = androidx.compose.ui.text.TextStyle(
        color = color, fontSize = size.sp, fontFamily = if (mono) Mono else font,
        fontWeight = if (bold) FontWeight.Bold else null, letterSpacing = ls.sp,
    ),
    maxLines = max, overflow = TextOverflow.Ellipsis,
)

@Composable
fun Label(s: String) = T(s.uppercase(), 10, C.dim, bold = true, ls = 1.5f)

@Composable
fun Btn(text: String, primary: Boolean = true, enabled: Boolean = true, mod: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        mod.clip(cut()).background(if (primary && enabled) C.acc else C.panel2)
            .then(if (primary && enabled) Modifier else Modifier.border(1.dp, C.line, cut()))
            .tap(enabled, onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { T(text.uppercase(), 13, if (primary && enabled) C.bg else if (enabled) C.text else C.dim, bold = true, ls = 1.2f) }
}

@Composable
fun Tog(label: String, sub: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().tap { set(!on) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(label, 13, bold = true); T(sub, 10, C.dim) }
        Box(
            Modifier.size(38.dp, 18.dp).clip(cut(5.dp)).background(if (on) C.acc else C.panel2)
                .border(1.dp, if (on) C.acc else C.line, cut(5.dp)),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.padding(2.dp).size(12.dp).background(if (on) C.bg else C.dim)) }
    }
}

@Composable
fun Seg(opts: List<String>, sel: Int, set: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().border(1.dp, C.line)) {
        opts.forEachIndexed { i, o ->
            Box(
                Modifier.weight(1f).background(if (i == sel) C.acc else C.panel2).tap { set(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { T(o.uppercase(), 11, if (i == sel) C.bg else C.dim, bold = true, ls = 1f) }
        }
    }
}

@Composable
fun SegBar(frac: Float) {
    val on = (frac.coerceIn(0f, 1f) * 16).toInt()
    Row(Modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(16) { Box(Modifier.weight(1f).fillMaxHeight().background(if (it < on) C.acc else C.line)) }
    }
}
