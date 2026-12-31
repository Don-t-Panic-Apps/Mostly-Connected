package com.dontpanicapps.mostlyconnected.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.ui.theme.FaceInk
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import com.dontpanicapps.mostlyconnected.ui.theme.Palette
import com.dontpanicapps.mostlyconnected.ui.theme.paletteOf
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class Mood { IDLE, HELLO, HAPPY, THINK, SAD, POINT }

/**
 * Una posa di Ed, in unità pari al raggio del corpo. Le mani sono nodi alla fine di braccia
 * elastiche; i piedi restano a terra.
 */
private class Pose(
    val leftX: Float, val leftY: Float, val rightX: Float, val rightY: Float,
    val drop: Float = 0f, val gazeX: Float = 0f, val gazeY: Float = 0f, val smile: Float = 0.5f, val lid: Float = 1f,
)

private val Poses = mapOf(
    Mood.IDLE to Pose(-1.5f, 0.35f, 1.5f, 0.35f),
    Mood.HELLO to Pose(-1.5f, 0.4f, 1.45f, -1.15f, smile = 0.9f, gazeX = 0.3f),
    Mood.HAPPY to Pose(-1.35f, -1.3f, 1.35f, -1.3f, drop = -0.15f, smile = 1f, lid = 0.15f),
    Mood.THINK to Pose(-1.35f, 0.75f, 0.45f, 0.68f, gazeX = 0.5f, gazeY = -0.9f, smile = 0.05f),
    Mood.SAD to Pose(-1.15f, 1.0f, 1.15f, 1.0f, drop = 0.22f, gazeY = 0.7f, smile = -0.6f, lid = 0.6f),
    Mood.POINT to Pose(-1.4f, 0.6f, 1.75f, -0.25f, gazeX = 0.9f, gazeY = -0.1f, smile = 0.6f),
)

@Composable
private fun glide(target: Float, still: Boolean): State<Float> =
    animateFloatAsState(target, if (still) tween(0) else spring(dampingRatio = 0.5f, stiffness = 260f), label = "ed")

/** La mascotte: un nodo color albicocca con braccia elastiche. È decorativa, quindi muta per TalkBack. */
@Composable
fun Ed(mood: Mood, size: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val still = LocalReducedMotion.current
    val pose = Poses.getValue(mood)
    val lx by glide(pose.leftX, still)
    val ly by glide(pose.leftY, still)
    val rx by glide(pose.rightX, still)
    val ry by glide(pose.rightY, still)
    val drop by glide(pose.drop, still)
    val gx by glide(pose.gazeX, still)
    val gy by glide(pose.gazeY, still)
    val smile by glide(pose.smile, still)
    val lid by glide(pose.lid, still)
    val clock: State<Float> = if (still) remember { mutableFloatStateOf(0.1f) }
    else rememberInfiniteTransition(label = "ed").animateFloat(0f, 12f, infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart), label = "clock")

    Canvas(modifier.size(size).clearAndSetSemantics { }) {
        // Il tempo si legge solo nel disegno: niente ricomposizioni a ogni fotogramma.
        val t = clock.value
        fun wave(hz: Int) = sin(2 * PI * hz * t / 12).toFloat()
        val jump = if (mood == Mood.HAPPY && !still) abs(wave(9)) * 0.38f else 0f
        val breath = if (still) 0f else wave(5) * 0.035f
        val waving = if (mood == Mood.HELLO && !still) wave(18) * 0.2f else 0f
        // Due battiti di ciglia ogni 12 secondi, in momenti non regolari.
        val blink = listOf(2.1f, 6.7f, 9.4f).any { t > it && t < it + 0.13f }
        drawEd(
            p, Offset(lx, ly + breath), Offset(rx + waving, ry - breath), drop + breath, jump,
            Offset(gx, gy), smile, if (blink) 0.08f else lid,
        )
    }
}

private fun DrawScope.drawEd(p: Palette, left: Offset, right: Offset, drop: Float, jump: Float, gaze: Offset, smile: Float, lid: Float) {
    val u = size.minDimension / 4.3f
    val origin = Offset(size.width / 2, size.height * 0.52f)
    fun at(x: Float, y: Float) = origin + Offset(x, y) * u
    val body = Offset(0f, drop - jump)
    val ground = 1.62f
    drawOval(Color.Black.copy(alpha = if (p.dark) 0.35f else 0.1f), at(-0.95f + jump * 0.4f, ground), Size((1.9f - jump * 0.8f) * u, 0.24f * u))

    fun arm(from: Offset, to: Offset, sag: Float, hand: Float, bow: Float = 0f) {
        val a = body + from
        val mid = (a + to) / 2f + Offset(bow, sag)
        val path = Path().apply {
            moveTo(at(a.x, a.y).x, at(a.x, a.y).y)
            quadraticTo(at(mid.x, mid.y).x, at(mid.x, mid.y).y, at(to.x, to.y).x, at(to.x, to.y).y)
        }
        drawPath(path, p.ink, style = Stroke(0.15f * u, cap = StrokeCap.Round))
        drawCircle(p.primary, hand * u, at(to.x, to.y))
    }
    arm(Offset(-0.45f, 0.75f), Offset(-0.55f, ground - 0.12f - jump * 0.7f), 0f, 0.23f)
    arm(Offset(0.45f, 0.75f), Offset(0.55f, ground - 0.12f - jump * 0.7f), 0f, 0.23f)
    val lift = Offset(0f, -jump * 0.8f)
    arm(Offset(-0.85f, 0.1f), left + lift, 0.28f, 0.25f)
    val front = right.x < 1f
    if (!front) arm(Offset(0.85f, 0.1f), right + lift, 0.28f, 0.25f)

    // Si schiaccia appena quando scende, si allunga quando salta.
    val stretch = 1f + jump * 0.12f - drop.coerceAtLeast(0f) * 0.25f
    val w = 1f / stretch
    val c = at(body.x, body.y)
    drawOval(p.sun, c - Offset(w * u, stretch * u), Size(2 * w * u, 2 * stretch * u))
    drawArc(
        Color.White.copy(alpha = 0.35f), 195f, 60f, false, c - Offset(w * u, stretch * u) * 0.78f, Size(2 * w * u, 2 * stretch * u) * 0.78f,
        style = Stroke(0.1f * u, cap = StrokeCap.Round),
    )
    for (s in listOf(-1f, 1f)) {
        val e = c + Offset(s * 0.33f + gaze.x * 0.1f, -0.14f + gaze.y * 0.1f) * u
        if (lid < 0.3f) drawArc(FaceInk, 200f, 140f, false, e - Offset(0.15f, 0.08f) * u, Size(0.3f * u, 0.26f * u), style = Stroke(0.085f * u, cap = StrokeCap.Round))
        else {
            val h = 0.2f * lid
            drawOval(FaceInk, e - Offset(0.13f, h) * u, Size(0.26f * u, 2 * h * u))
            drawCircle(Color.White, 0.045f * u, e + Offset(0.045f + gaze.x * 0.02f, -h * 0.45f) * u)
        }
    }
    val m = c + Offset(gaze.x * 0.07f, 0.3f + gaze.y * 0.04f) * u
    val mouth = Path().apply {
        moveTo(m.x - 0.2f * u, m.y - smile * 0.05f * u)
        quadraticTo(m.x, m.y + smile * 0.3f * u, m.x + 0.2f * u, m.y - smile * 0.05f * u)
    }
    drawPath(mouth, FaceInk, style = Stroke(0.085f * u, cap = StrokeCap.Round))
    // Il braccio piegato passa davanti al corpo, con la mano sul mento.
    if (front) arm(Offset(0.97f, 0.2f), right + lift, 0.5f, 0.23f, bow = 0.75f)
}

/** Ed fermo in una posa, per i posti dove Compose non arriva: il widget. */
fun edBitmap(mood: Mood, size: Int, dark: Boolean): Bitmap {
    val image = ImageBitmap(size, size)
    val pose = Poses.getValue(mood)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(size.toFloat(), size.toFloat())) {
        drawEd(paletteOf(dark), Offset(pose.leftX, pose.leftY), Offset(pose.rightX, pose.rightY), pose.drop, 0f, Offset(pose.gazeX, pose.gazeY), pose.smile, pose.lid)
    }
    return image.asAndroidBitmap()
}

/** Fumetto con la punta verso Ed, che sta alla sua sinistra. */
@Composable
fun Bubble(text: String, modifier: Modifier = Modifier, color: Color = LocalPalette.current.ground) {
    val p = LocalPalette.current
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) {
            val y = size.height / 2
            drawPath(
                Path().apply {
                    moveTo(12.dp.toPx(), y - 8.dp.toPx())
                    lineTo(0f, y + 2.dp.toPx())
                    lineTo(12.dp.toPx(), y + 8.dp.toPx())
                    close()
                },
                color,
            )
        }
        Text(
            text, Modifier.padding(start = 10.dp).background(color, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
            color = p.ink, style = MaterialTheme.typography.bodyLarge,
        )
    }
}
