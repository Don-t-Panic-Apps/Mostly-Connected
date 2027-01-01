package com.dontpanicapps.mostlyconnected.ui.arrival

import com.dontpanicapps.mostlyconnected.ui.LogoPath
import kotlin.math.abs
import kotlin.math.hypot

/** Quando il titolo comincia ad arrivare, e quando l'apertura è finita. */
internal const val OPENING_TITLE = 2.05f
internal const val OPENING_END = 3.7f

private const val STEP = 78f
private const val CY = -34f

/**
 * L'apertura: Ed salta di nodo in nodo e disegna la M, poi si tuffa al centro, dove il logo ha il suo nodo
 * arancione. Da lì la rete si accende e raggiunge tutto lo schermo.
 */
internal fun Pen.opening(t: Float, dark: Boolean) {
    val ink = if (dark) 0xFFF0E7DC else Hue.INK
    val line = if (dark) Hue.MINT else Hue.TEAL
    fun x(i: Int) = (LogoPath[i].first - 1) * STEP
    fun y(i: Int) = CY + (LogoPath[i].second - 1) * STEP
    val first = 0.45f
    val each = 0.2f
    val p = ((t - first) / each).coerceIn(0f, 6f)
    val dive = part(t, first + 6 * each + 0.05f, 2.1f)
    val lit = t - 2.05f

    // La rete intorno: prima solo punti, poi i legami corrono dal centro verso i bordi.
    val cell = 74f
    val (c0, c1) = (left / cell).toInt() - 2 to (right / cell).toInt() + 1
    val (r0, r1) = (top / cell).toInt() - 2 to (bottom / cell).toInt() + 1
    fun gx(c: Int, r: Int) = (c + 0.5f) * cell + 34 * (chance(c * 7 + r * 13 + 500, 1) - 0.5f) + 3 * wave(t, 0.25f, chance(c * 5 + r, 3))
    fun gy(c: Int, r: Int) = (r + 0.5f) * cell + 34 * (chance(c * 7 + r * 13 + 500, 2) - 0.5f) + 3 * wave(t, 0.2f, chance(c * 5 + r, 4))
    /** Dietro al logo e al titolo la rete si fa da parte. */
    fun quiet(px: Float, py: Float) = if (abs(px) < 165 && py in -165f..168f) 0.22f else 1f
    val reach = (lit.coerceAtLeast(0f)) * 760
    for (c in c0..c1) for (r in r0..r1) {
        val (ax, ay) = gx(c, r) to gy(c, r)
        val far = hypot(ax, ay - CY)
        val on = part(reach, far, far + 90)
        val seen = part(t, 0.1f + 0.5f * chance(c * 3 + r * 11 + 200, 5), 0.5f + 0.5f * chance(c * 3 + r * 11 + 200, 5))
        for ((dc, dr) in listOf(1 to 0, 0 to 1, 1 to 1)) {
            if (dc + dr == 2 && chance(c * 17 + r * 5 + 700, 6) < 0.55f) continue
            val (bx, by) = gx(c + dc, r + dr) to gy(c + dc, r + dr)
            edge(ax, ay, bx, by, line, 2.4f, on, 0.34f * minOf(quiet(ax, ay), quiet(bx, by)))
        }
        disc(ax, ay, 3.2f + 2.6f * hump(on) + 1.2f * on, if (on > 0.5f && (c * 3 + r * 5).mod(6) == 0) Hue.SUN else line, (0.16f + 0.4f * on) * seen * quiet(ax, ay))
    }
    if (lit in 0f..0.9f) for (i in 0..1) { val q = part(lit, 0.12f * i, 0.8f + 0.1f * i); ring(0f, CY, 30 + 330 * fast(q), 7f * (1 - q) + 0.5f, Hue.SUN, 0.7f * (1 - q)) }

    // Il logo.
    val beat = 1 + 0.07f * hump(part(lit, 0f, 0.35f))
    at(0f, CY * (1 - beat), beat) {
        for (q in listOf(0f to -STEP, 0f to STEP)) disc(q.first, CY + q.second, 6f * spring(part(t, 0.15f, 0.45f)), ink, 0.28f)
        for (i in 0..5) edge(x(i), y(i), x(i + 1), y(i + 1), ink, 14f, soft((p - i).coerceIn(0f, 1f)))
        for (i in 0..6) {
            val k = part(p, i - 0.3f, i.toFloat()).let { if (i == 0) part(t, first - 0.12f, first + 0.05f) else it }
            if (i == 3) { disc(x(i), y(i), 9f, ink, if (k > 0) 1f else 0.28f); continue }
            disc(x(i), y(i), 6f * spring(part(t, 0.15f + 0.03f * i, 0.45f + 0.03f * i)), ink, 0.28f * (1 - k))
            disc(x(i), y(i), 20f * spring(k), line)
            burst(x(i), y(i), (t - first - each * i) * 1.9f, 42f, 9)
        }
    }

    // Ed: cade sul primo nodo, percorre la M, si tuffa al centro.
    val s = 20f
    val drop = part(t, 0.12f, first)
    val i = p.toInt().coerceAtMost(5)
    val u = p - i
    when {
        drop < 1 -> ed(x(0), mix(top - 40, y(0) - 12, drop * drop), t, Leap.copy(night = dark), s)
        p < 6 -> {
            val k = soft(u)
            val side = if (x(i + 1) < x(i)) -1 else 1
            ed(mix(x(i), x(i + 1), k), mix(y(i), y(i + 1), k) - 12 - 30 * hump(k), t, Leap.copy(turn = side * mix(-14f, 18f, k), night = dark), s)
        }
        dive < 1 -> {
            val k = soft(dive)
            ed(mix(x(6), 0f, k), mix(y(6) - 12, CY + 1.62f * 30, dive) - 150 * hump(dive), t, Leap.copy(turn = -360 * k, night = dark), mix(s, 30f, k))
        }
        else -> {
            burst(0f, CY, lit * 1.2f, 110f, 22)
            glow(0f, CY, 74f, Hue.SUN, 0.35f)
            val hello = Act(lx = -1.35f, ly = 0.5f, rx = 1.3f, ry = -1.15f + 0.24f * wave(t, 2.1f), smile = 1f, gx = 0.2f, gy = -0.1f, night = dark)
            ed(0f, CY + 1.62f * 30, t, blend(Act(squash = 0.2f, lx = -1.5f, ly = -0.2f, rx = 1.5f, ry = -0.2f, night = dark), hello, spring(part(lit, 0.05f, 0.45f))).copy(lid = if (t in 2.95f..3.07f) 0.1f else 1f), 30f)
        }
    }
}
