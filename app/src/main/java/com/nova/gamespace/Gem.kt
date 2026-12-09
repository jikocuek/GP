package com.nova.gamespace

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private class Face(val z: Float, val path: Path, val k: Float)

private val GEM: List<Array<FloatArray>> = buildList {
    for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) for (sz in listOf(-1f, 1f))
        add(arrayOf(floatArrayOf(sx, 0f, 0f), floatArrayOf(0f, sy * 1.4f, 0f), floatArrayOf(0f, 0f, sz)))
}

/** Kristal 3D sungguhan: rotasi + proyeksi perspektif + flat shading (tanpa gradient). */
@Composable
fun Gem3D(modifier: Modifier = Modifier, spin: Int = 7000, color: Color = C.acc) {
    val t by rememberInfiniteTransition(label = "gem").animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(spin, easing = LinearEasing)), label = "a",
    )
    Canvas(modifier) {
        val r = size.minDimension * 0.26f
        val cx = size.width / 2f; val cy = size.height / 2f
        val ca = cos(t); val sa = sin(t); val cp = cos(0.5f); val sp = sin(0.5f)
        fun rot(v: FloatArray): FloatArray {
            val x = v[0] * ca + v[2] * sa
            val z = -v[0] * sa + v[2] * ca
            return floatArrayOf(x, v[1] * cp - z * sp, v[1] * sp + z * cp)
        }
        val faces = ArrayList<Face>()
        for (f in GEM) {
            val v = f.map { rot(it) }
            val ux = v[1][0] - v[0][0]; val uy = v[1][1] - v[0][1]; val uz = v[1][2] - v[0][2]
            val wx = v[2][0] - v[0][0]; val wy = v[2][1] - v[0][1]; val wz = v[2][2] - v[0][2]
            var nx = uy * wz - uz * wy; var ny = uz * wx - ux * wz; var nz = ux * wy - uy * wx
            val mx = (v[0][0] + v[1][0] + v[2][0]) / 3f
            val my = (v[0][1] + v[1][1] + v[2][1]) / 3f
            val mz = (v[0][2] + v[1][2] + v[2][2]) / 3f
            if (nx * mx + ny * my + nz * mz < 0f) { nx = -nx; ny = -ny; nz = -nz }
            if (nz <= 0f) continue
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            val l = (-0.35f * nx + 0.65f * ny + 0.67f * nz) / len
            val path = Path()
            v.forEachIndexed { i, p ->
                val s = 3.4f / (3.4f - p[2])
                val px = cx + p[0] * s * r; val py = cy - p[1] * s * r
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            faces += Face(mz, path, 0.22f + 0.78f * l.coerceIn(0f, 1f))
        }
        faces.sortBy { it.z }
        drawOval(color.copy(alpha = 0.12f), Offset(cx - r, cy + r * 1.75f), Size(r * 2f, r * 0.35f))
        faces.forEach {
            drawPath(it.path, Color(color.red * it.k, color.green * it.k, color.blue * it.k))
            drawPath(it.path, Color(0xFF0B0C0F), style = Stroke(1.dp.toPx()))
        }
    }
}

/** Lantai grid perspektif yang bergerak pelan di belakang UI. */
@Composable
fun GridFloor() {
    val t by rememberInfiniteTransition(label = "floor").animateFloat(
        0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "t",
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height; val vx = w / 2f; val vy = h * 0.38f
        for (i in -12..12) drawLine(C.acc.copy(alpha = 0.08f), Offset(vx, vy), Offset(vx + i * w / 6f, h), 1f)
        val n = 9
        for (k in 0 until n) {
            val f = (k + t) / n
            val y = vy + (h - vy) * f * f
            drawLine(C.acc.copy(alpha = 0.04f + 0.12f * f), Offset(0f, y), Offset(w, y), 1f)
        }
    }
}
