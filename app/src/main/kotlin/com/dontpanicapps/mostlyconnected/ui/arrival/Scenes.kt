package com.dontpanicapps.mostlyconnected.ui.arrival

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Le scene di arrivo: una per ogni mondo che si sblocca, dal secondo in poi. Ognuna è una funzione
 * del solo tempo, in secondi: l'azione finisce entro [HERO], poi la scena resta viva.
 */
internal const val HERO = 3.6f
/** Il pavimento delle scene. */
private const val F = 95f
private const val TAU = 2 * PI.toFloat()

/** Le scene con il cielo scuro: il titolo è chiaro. */
internal val NightScenes = setOf(5, 8, 9, 10, 12, 15, 17, 18, 20, 23, 25, 26, 28) + NightFeats
internal val ArrivalWorlds = 2..28

/** La scena, con la ripresa che si stringe su Ed quando arriva. */
internal fun Pen.scene(world: Int, t: Float) {
    val near = 1 + 0.16f * soft(part(t, HERO - 0.6f, HERO + 0.5f))
    at(0f, 70f * (1 - near), near) { play(world, t) }
}

private fun Pen.play(world: Int, t: Float) = when (world) {
    in FeatScenes -> feat(world, t)
    2 -> steppingStones(t)
    3 -> loop(t)
    4 -> trussBridge(t)
    5 -> hub(t)
    6 -> ropes(t)
    7 -> shield(t)
    8 -> storm(t)
    9 -> shells(t)
    10 -> leapOfFaith(t)
    11 -> arrowSurf(t)
    12 -> kaleidoscope(t)
    13 -> zipLine(t)
    14 -> rapids(t)
    15 -> matrixStairs(t)
    16 -> beanstalk(t)
    17 -> lens(t)
    18 -> archipelago(t)
    19 -> factory(t)
    20 -> bubble(t)
    21 -> gates(t)
    22 -> balloon(t)
    23 -> crowd(t)
    24 -> clockwork(t)
    25 -> aurora(t)
    26 -> storeys(t)
    27 -> lasso(t)
    else -> throughTheHole(t)
}

/** Salta da un punto al successivo: [i] è il salto in corso, x la sua frazione. */
private class Hops(t: Float, start: Float, private val each: Float, private val count: Int) {
    private val p = ((t - start) / each).coerceIn(0f, count.toFloat())
    val i = p.toInt().coerceAtMost(count - 1)
    val x = p - i
    val done = p >= count
    val flying = p > 0f && !done && x in 0.12f..0.92f
    fun along(at: (Int) -> Float) = mix(at(i), at(i + 1), soft(part(x, 0.08f, 0.95f)))
    val lift = hump(part(x, 0.08f, 0.95f))
    /** Si schiaccia all'atterraggio e prima del salto. */
    val squash = if (p > 0f && !done) (if (x < 0.12f) 0.14f * (1 - x / 0.12f) else 0f) else 0f
}

private fun pose(h: Hops, t: Float, end: Act, landed: Float) =
    if (h.flying) Leap.copy(turn = mix(-6f, 16f, h.x), night = end.night) else if (!h.done) Act(squash = h.squash, lx = -1.3f, ly = -0.1f, rx = 1.35f, ry = -0.1f, night = end.night) else blend(Act(squash = 0.16f, night = end.night), end, spring(part(t, landed, landed + 0.4f))).alive(t)

// 2. Cammini: un guado fatto di nodi, e la strada che si accende sotto i piedi.
private fun Pen.steppingStones(t: Float) {
    sky(Hue.MIST, Hue.PEACH)
    val h = Hops(t, 0.6f, 0.46f, 6)
    fun sx(i: Int) = i * 84f
    fun sy(i: Int) = listOf(F, F - 26, F - 2, F - 44, F - 16, F - 50, F - 20)[i]
    val x = h.along(::sx)
    val y = h.along(::sy) - h.lift * 52
    glow(95f, -150f, 120f, Hue.WHITE, 0.9f); disc(95f, -150f, 30f, Hue.GOLD)
    cloud(-90 - x * 0.1f, -140f, 1.1f); cloud(150 - x * 0.14f, -80f, 0.8f); cloud(330 - x * 0.12f, -120f, 1f)
    hills(40f, 46f, 260f, Hue.SAGE, x * 0.2f); hills(64f, 30f, 190f, Hue.LEAF, x * 0.4f)
    ground(F + 22, Hue.BLUE); ground(F + 54, Hue.TEAL, 0.35f)
    at(-x + 4, 0f) {
        for (i in 0 until 6) {
            dots(sx(i), sy(i) + 4, sx(i + 1), sy(i + 1) + 4, Hue.TEAL, 1.7f, 9f, 0.5f)
            edge(sx(i), sy(i) + 4, sx(i + 1), sy(i + 1) + 4, Hue.SUN, 6f, if (i < h.i || h.done) 1f else if (i == h.i) h.x else 0f)
        }
        for (i in 0..6) {
            val hit = i <= h.i && (i > 0 || t > 0.6f) || h.done
            val since = t - 0.6f - 0.46f * i
            val dip = if (since in 0f..0.5f) 7 * hump(since * 2) else 0f
            shape(Hue.BARK, 0.35f, 9f) { go(sx(i), sy(i) + 16 + dip); line(sx(i), F + 44) }
            oval(sx(i), F + 44, 24f + 5 * wave(t, 0.7f, i * 0.2f), 4f, Hue.WHITE, 0.45f, 2f)
            oval(sx(i), sy(i) + 9 + dip, 27f, 13f, Hue.TEAL); oval(sx(i), sy(i) + 4 + dip, 27f, 12f, if (hit) Hue.GOLD else Hue.ICE)
            burst(sx(i), sy(i), since * 1.6f, 34f, 9)
        }
        val k = part(t, 3.3f, 3.8f)
        edge(sx(6) + 20, sy(6) + 2, sx(6) + 20, sy(6) - 62 * spring(k), Hue.BARK, 4f)
        if (k > 0) shape(Hue.RUST) { go(sx(6) + 20, sy(6) - 62 * k); quad(sx(6) + 34, sy(6) - 66 * k + 5 * wave(t, 1f), sx(6) + 52, sy(6) - 54 * k + 4 * wave(t, 1f, 0.2f)); line(sx(6) + 20, sy(6) - 40 * k); close() }
        ed(x - if (h.done) 6 else 0, y + 4, t, pose(h, t, Brave, 3.36f))
    }
    for (i in 0..14) { val w = right - left; val wx = left + ((chance(i) * w - t * 26 - x * 0.9f) % w + w) % w; edge(wx, F + 40 + i * 9, wx + 16, F + 40 + i * 9, Hue.WHITE, 2.2f, alpha = 0.35f) }
}

// 3. Cicli e percorsi: il giro della morte, disegnato a penna continua.
private fun Pen.loop(t: Float) {
    sky(Hue.LILAC, Hue.PEACH)
    hills(70f, 40f, 300f, Hue.SAND, t * 10)
    val r = 96f
    val cy = F - r
    val a = TAU * soft(part(t, 1.15f, 2.75f))
    val runIn = part(t, 0.45f, 1.2f)
    val closed = t > 2.75f
    for (i in 0..4) cloud(-190 + 105f * i + t * 5, -165f + 30 * (i % 3), 0.8f + 0.2f * (i % 2), alpha = 0.75f)
    // Attorno, altri disegni a penna continua che girano piano.
    for ((i, c) in listOf(Triple(-128f, -62f, 3), Triple(132f, -38f, 5), Triple(-118f, 150f, 4), Triple(122f, 156f, 6)).withIndex()) at(c.first, c.second, 1f, 14 * t * (if (i % 2 == 0) 1 else -1)) {
        val k = part(t, 0.5f + 0.5f * i, 1.7f + 0.5f * i)
        for (q in 0 until c.third) { val (a1, a2) = TAU * q / c.third to TAU * (q + 1) / c.third; edge(25 * sin(a1), 25 * cos(a1), 25 * sin(a2), 25 * cos(a2), Hue.MAUVE, 3.5f, part(k * c.third, q.toFloat(), q + 1f), 0.55f); node(25 * sin(a1), 25 * cos(a1), if (k * c.third > q) 5f else 0f, Hue.WHITE, Hue.MAUVE, 0.8f) }
    }
    glow(0f, cy, 150f, Hue.WHITE, 0.6f)
    ground(F + 4, Hue.BARK, 0.14f)
    val pen = if (closed) Hue.SUN else Hue.TEAL
    shape(pen, 1f, 8f) { go(left - 40, F + 3); line(mix(-250f, 0f, runIn), F + 3); val n = (a / TAU * 60).toInt(); for (i in 1..n) line((r + 3) * sin(TAU * i / 60), cy + (r + 3) * cos(TAU * i / 60)); if (a > 0) line((r + 3) * sin(a), cy + (r + 3) * cos(a)) }
    if (closed) ring(0f, cy, r + 3, 8f + 5 * hump(part(t, 2.75f, 3.1f)), pen)
    pulse(0f, cy, t - 2.75f, 190f, Hue.SUN)
    for (i in 0 until 9) {
        val na = TAU * i / 9
        val pop = spring(part(t, 1.15f + 1.6f * invSoft(i / 9f), 1.45f + 1.6f * invSoft(i / 9f)))
        node((r + 3) * sin(na), cy + (r + 3) * cos(na), 11f * pop, if (closed) Hue.GOLD else Hue.WHITE)
    }
    burst(0f, F, t - 2.75f, 90f, 20)
    if (t < 1.15f) ed(mix(-250f, 0f, runIn), F, t, dash(t, 3.2f))
    else if (t < 2.75f) at((r - 1) * sin(a), cy + (r - 1) * cos(a), 1f, -a * 360 / TAU) { ed(0f, 0f, t, dash(t, 3.6f).copy(turn = 16f), 24f) }
    else {
        val j = part(t, 2.75f, 3.35f)
        ed(0f, F - 1 - 46 * hump(j), t, if (j < 1) Leap.copy(turn = 360 * soft(j)) else Cheer.alive(t), mix(24f, 29f, j))
    }
}

/** L'inverso approssimato di [soft]: quando la corsa raggiunge la frazione [y]. */
private fun invSoft(y: Float) = 0.5f - sin(kotlin.math.asin(1 - 2 * y) / 3)

// 4. Struttura: i triangoli si incastrano e diventano un ponte sull'abisso.
private fun Pen.trussBridge(t: Float) {
    sky(Hue.ICE, Hue.DUSK)
    disc(-70f, -60f, 46f, Hue.PEACH, 0.9f)
    hills(30f, 60f, 240f, Hue.MIST, 30f); hills(70f, 50f, 320f, Hue.BLUE, 120f, 0.5f)
    shape(Hue.DEEP, 0.55f) { go(-150f, F + 6); line(150f, F + 6); line(170f, bottom + 20); line(-170f, bottom + 20); close() }
    for (i in 0..3) cloud(-120 + 90f * i + 10 * wave(t, 0.1f, i * 0.3f), F + 110 + 12 * (i % 2), 1f, Hue.WHITE, 0.28f)
    for (s in listOf(-1f, 1f)) shape(Hue.BROWN) { go(s * 126, F + 4); line(s * (abs(left) + 60), F + 4); line(s * (abs(left) + 60), bottom + 20); line(s * 158, bottom + 20); line(s * 140, F + 120); line(s * 152, F + 60); close() }
    for (s in listOf(-1f, 1f)) shape(Hue.LEAF) { go(s * 118, F + 2); line(s * (abs(left) + 60), F + 2); line(s * (abs(left) + 60), F + 16); line(s * 124, F + 14); close() }
    fun top(i: Int) = -120f + 48 * i
    for (i in 0 until 5) {
        val k = part(t, 0.5f + 0.32f * i, 0.95f + 0.32f * i)
        if (k <= 0) continue
        val fall = (1 - spring(k)) * -150
        val (x1, x2) = top(i) to top(i + 1)
        val xm = (x1 + x2) / 2
        at(xm, F + 4 + fall, 1f, (1 - fast(k)) * (if (i % 2 == 0) -80 else 80)) {
            shape(if (i % 2 == 0) Hue.MINT else Hue.GOLD, 0.85f) { go(x1 - xm, 0f); line(x2 - xm, 0f); line(0f, 40f); close() }
            for ((a, b) in listOf(Pair(x1 - xm, 0f) to Pair(x2 - xm, 0f), Pair(x2 - xm, 0f) to Pair(0f, 40f), Pair(0f, 40f) to Pair(x1 - xm, 0f))) edge(a.first, a.second, b.first, b.second, Hue.TEAL, 6f)
            if (i > 0) edge(-48f, 40f, 0f, 40f, Hue.TEAL, 6f, k)
            node(x1 - xm, 0f, 8f); node(x2 - xm, 0f, 8f); node(0f, 40f, 8f)
        }
        burst(xm, F + 10, (t - 0.9f - 0.32f * i) * 1.8f, 40f, 10, listOf(Hue.WHITE, Hue.GOLD))
    }
    val x = mix(-240f, 8f, part(t, 0.55f, 2.75f))
    val end = part(t, 2.75f, 3.25f)
    ed(x, F - 3 - 54 * hump(end), t, if (t < 2.75f) dash(t) else if (end < 1) Leap else Brave.alive(t))
    burst(8f, F, (t - 3.25f), 70f, 14, listOf(Hue.WHITE, Hue.SUN))
}

// 5. Centralità: Ed balza nel cuore della costellazione e tutto si collega a lui.
private fun Pen.hub(t: Float) {
    sky(Hue.NIGHT, Hue.DEEP)
    starry(t, 60)
    val cy = 22f
    val lit = t - 2f
    glow(0f, cy, 190f * spring(part(lit, 0f, 0.6f)) + 30, Hue.SUN, 0.5f)
    for (o in 0..1) ring(0f, cy + 20, 92f + 62 * o, 1.2f, Hue.MINT, 0.3f)
    for (i in 0 until 13) {
        val far = i >= 5
        val a = TAU * (if (far) (i - 5) / 8f + 0.03f else i / 5f) + (if (far) -0.1f else 0.16f) * t
        val rr = if (far) 154f else 92f
        val (nx, ny) = rr * sin(a) to cy + 20 + rr * cos(a) * 0.92f
        val k = part(lit, 0.06f * i, 0.4f + 0.06f * i)
        edge(0f, cy + 20, nx, ny, Hue.GOLD, 3.5f, fast(k), 0.85f)
        if (k >= 1) ((t * 0.7f + i * 0.13f) % 1f).let { disc(mix(0f, nx, it), mix(cy + 20, ny, it), 2.6f, Hue.WHITE, 1 - it) }
        node(nx, ny, (if (far) 9f else 12f) * (1 + 0.5f * hump(part(lit, 0.3f + 0.06f * i, 0.7f + 0.06f * i))), if (k >= 1) Hue.GOLD else Hue.DEEP, if (k >= 1) Hue.WHITE else Hue.MINT)
    }
    pulse(0f, cy + 20, lit, 230f, Hue.GOLD, 2f)
    val dip = 9 * hump(part(lit, 0f, 0.35f))
    disc(0f, cy + 30 + dip, 42f, Hue.RUST); disc(0f, cy + 26 + dip, 42f, Hue.GOLD); oval(-12f, cy + 10 + dip, 15f, 7f, Hue.WHITE, 0.4f)
    val k = part(t, 0.75f, 2f)
    val y = mix(330f, cy - 14, fast(k)) - 60 * hump(k) + dip
    for (i in 1..7) { val kk = part(t - i * 0.05f, 0.75f, 2f); if (k > 0 && k < 1) disc(mix(-150f, 0f, kk), mix(330f, cy - 14, fast(kk)) - 60 * hump(kk) - 24, 9f - i, Hue.SUN, 0.5f - i * 0.06f) }
    burst(0f, cy, lit, 120f, 22)
    ed(mix(-150f, 0f, k), y, t, if (k < 1) Leap.copy(turn = 360 * soft(k), night = true) else blend(Act(squash = 0.2f, night = true), Cheer.copy(night = true), spring(part(lit, 0.05f, 0.5f))).alive(t))
}

// 6. Affinità e legami: due isole di amici, e Ed che le tira una verso l'altra.
private fun Pen.ropes(t: Float) {
    sky(Hue.PEACH, Hue.LILAC)
    for (i in 0..4) cloud((-200 + 110f * i + t * 6), -150f + 34 * (i % 3), 0.7f + 0.2f * (i % 3), alpha = 0.8f)
    val pull = part(t, 1.3f, 2.9f)
    val k = spring(pull)
    val strain = if (pull in 0.01f..0.85f) 1f else 0f
    val gap = mix(215f, 108f, k)
    val shiver = strain * 1.6f * wave(t, 11f)
    for (s in listOf(-1f, 1f)) at(s * gap + shiver, 30f + 5 * wave(t, 0.4f, s * 0.2f)) {
        shape(Hue.BROWN) { go(-64f, 2f); line(64f, 2f); quad(30f, 62f, 0f, 92f); quad(-34f, 60f, -64f, 2f) }
        oval(0f, 2f, 66f, 14f, if (s < 0) Hue.LEAF else Hue.BLUE)
        val crew = listOf(-38f to 0f, -6f to -22f, 24f to -2f, 46f to -24f, 8f to -46f)
        for ((i, j) in listOf(0 to 1, 1 to 2, 2 to 3, 1 to 4, 3 to 4, 0 to 4)) edge(s * crew[i].first, crew[i].second - 12, s * crew[j].first, crew[j].second - 12, Hue.BARK, 2.5f, alpha = 0.45f)
        for ((i, c) in crew.withIndex()) buddy(s * c.first, c.second - 12 - (if (pull >= 1) 12 * abs(wave(t, 1.3f, i * 0.17f)) else 0f), 13f, if (s < 0) Hue.MINT else Hue.DUSK, -s, 0.2f, if (pull >= 1) 1f else if (pull > 0) 0.2f else -0.3f)
    }
    oval(0f, F + 16, 46f, 13f, Hue.BROWN); shape(Hue.BROWN) { go(-45f, F + 17); quad(-16f, F + 70, 0f, F + 92); quad(18f, F + 66, 45f, F + 17); close() }; oval(0f, F + 11, 46f, 12f, Hue.LEAF)
    val hold = part(t, 1f, 1.3f)
    val arrive = part(t, 0.4f, 1f)
    val reach = spring(hold) * (1.5f - 0.35f * k)
    val act = if (arrive < 1) Leap else if (pull < 1) Act(lx = -1.1f - reach, ly = 0f, rx = 1.1f + reach, ry = 0f, smile = if (strain > 0) -0.3f else 0.6f, squash = 0.1f * strain + 0.03f * strain * wave(t, 9f), lid = if (strain > 0) 0.5f else 1f, gx = 0f, gy = -0.3f) else Act(lx = -1.1f - reach, ly = -0.5f, rx = 1.1f + reach, ry = -0.5f, smile = 1f, lid = 0.15f, gx = 0f).alive(t)
    val (hy, hx) = F + 10 - 44 + act.ly * 27 to (1.1f + reach) * 27
    if (hold > 0) for (s in listOf(-1f, 1f)) { val sag = (1 - part(t, 1.2f, 1.5f)) * 30 + if (pull >= 1) 5f + 3 * wave(t, 1f) else 0f; shape(Hue.GOLD, 1f, 5f) { go(s * hx, hy); quad(s * (hx + gap - 60) / 2, hy + sag, s * (gap - 58) + shiver, 30f) } }
    ed(mix(-60f, 0f, arrive), mix(-240f, F + 10, arrive * arrive), t, act)
    for (s in listOf(-1f, 1f)) burst(s * 50, 20f, t - 2.9f, 70f, 14, listOf(Hue.RUST, Hue.GOLD, Hue.WHITE))
    if (pull >= 1) for (i in 0..5) ((t * 0.35f + i / 6f) % 1f).let { heart((-70 + 28 * i).toFloat() + 6 * wave(t, 0.5f, i * 0.2f), 10 - 130 * it, 7f, 1 - it) }
}

private fun Pen.heart(x: Float, y: Float, s: Float, alpha: Float) = shape(Hue.RUST, alpha) { go(x, y + s); quad(x - 1.5f * s, y - 0.1f * s, x - 0.75f * s, y - 0.8f * s); quad(x - 0.1f * s, y - 1f * s, x, y - 0.25f * s); quad(x + 0.1f * s, y - 1f * s, x + 0.75f * s, y - 0.8f * s); quad(x + 1.5f * s, y - 0.1f * s, x, y + s); close() }

// 7. Amici e nemici: i colpi che arrivano da destra diventano abbracci.
private fun Pen.shield(t: Float) {
    sky(Hue.SAND, Hue.PEACH)
    val line = 64f + 50 * soft(part(t, 2.9f, 3.7f))
    shape(Hue.PLUM) { go(line + 30, top - 20); var y = top; var i = 0; while (y < bottom + 40) { line(line + (if (i++ % 2 == 0) 16 else -10) + 4 * wave(t, 0.5f, y * 0.01f), y); y += 34 }; line(right + 40, bottom + 40); line(right + 40, top - 20); close() }
    ground(F, Hue.BARK, 0.25f)
    val calm = t > 3f
    for ((i, y) in listOf(0f, -58f, -112f).withIndex()) {
        val x = 142f - 14 * (i % 2)
        val flip = part(t, 2.9f + 0.16f * i, 3.25f + 0.16f * i)
        at(x, F - 20 + y + 4 * wave(t, 0.8f, i * 0.3f), 1f - 0.25f * hump(flip)) {
            if (flip < 0.5f) { shape(Hue.RUST) { for (q in 0..16) { val a = TAU * q / 16; val rr = if (q % 2 == 0) 21f else 27f + 2 * wave(t, 3f); if (q == 0) go(rr * sin(a), rr * cos(a)) else line(rr * sin(a), rr * cos(a)) }; close() } }
            buddy(0f, 0f, 20f, if (flip < 0.5f) Hue.RUST else Hue.DUSK, -1f, 0.1f, if (flip < 0.5f) -0.8f else 1f)
            if (flip < 0.5f) for (s in listOf(-1f, 1f)) edge(s * 11f - 3, -9f, s * 3f - 3, -5f, Hue.INK, 2.4f)
        }
        burst(x, F - 20 + y, (t - 3.05f - 0.16f * i) * 1.4f, 44f, 10)
    }
    for ((i, y) in listOf(0f, -54f, -100f).withIndex()) buddy(-146f + 15 * (i % 2), F - 18 + y - (if (calm) 12 * abs(wave(t, 1.4f, i * 0.2f)) else 0f), 18f, listOf(Hue.MINT, Hue.GOLD, Hue.SAGE)[i], 1f, 0f, if (calm) 1f else 0.1f)
    val come = part(t, 0.35f, 0.9f)
    val kick = (0 until 5).sumOf { hump(part(t, 1.3f + 0.34f * it, 1.5f + 0.34f * it)).toDouble() }.toFloat()
    val ex = mix(-230f, -24f, come) - 9 * kick
    val guard = Act(lx = -1.35f, ly = 0.7f, rx = 1.25f, ry = 0f, smile = 0.2f, turn = -4f, gx = 1f)
    shade(ex, F + 1)
    ed(ex, F, t, if (come < 1) dash(t, 3f) else if (calm) blend(guard, Brave, spring(part(t, 3f, 3.4f))).alive(t) else guard)
    for (i in 0 until 5) {
        val a = 0.72f + 0.34f * i
        val k = part(t, a, a + 0.62f)
        val back = part(t, a + 0.62f, a + 1.5f)
        val sy = F - 46 - 12 * (i % 3)
        if (k > 0 && k < 1) { val x = mix(150f, ex + 48, k); disc(x, sy, 12f, Hue.RUST); edge(x - 5, sy, x + 5, sy, Hue.WHITE, 3.5f); edge(x + 16, sy, x + 34, sy, Hue.RUST, 3f, alpha = 0.5f) }
        else if (back > 0 && back < 1) { val x = ex + 48 - 130 * back; val y = sy - 150 * fast(back); disc(x, y, 12f, Hue.LEAF, 1 - back * back); edge(x - 5, y, x + 5, y, Hue.WHITE, 3.5f, alpha = 1 - back); edge(x, y - 5, x, y + 5, Hue.WHITE, 3.5f, alpha = 1 - back) }
        burst(ex + 46, sy, (t - a - 0.62f) * 2.2f, 30f, 8, listOf(Hue.WHITE, Hue.GOLD))
    }
    if (come >= 1) (if (calm) part(t, 3f, 3.4f) else 0f).let { c -> at(mix(ex + 38, ex + 44, c), mix(F - 44, F - 24, c), 1f, 14 * c) { oval(0f, 0f, mix(13f, 20f, c), 30f, Hue.TEAL); oval(0f, 0f, mix(9f, 15f, c), 23f, Hue.MINT); oval(0f, 0f, mix(4f, 7f, c), 10f, Hue.GOLD) } }
}

// 8. Resilienza: il fulmine spezza la strada, Ed ne prende un'altra.
private fun Pen.storm(t: Float) {
    val strike = 1.55f
    val flash = if (t in strike..strike + 0.5f) (1 - (t - strike) * 2) * (if ((t - strike) % 0.16f < 0.09f) 1f else 0.4f) else if (t % 3.7f in 1.1f..1.2f && t > 4) 0.25f else 0f
    sky(Hue.NIGHT, Hue.PLUM)
    if (flash > 0) box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.WHITE, 0.55f * flash)
    for (i in 0..6) cloud(left + (i * 95f + t * 14) % (right - left + 120) - 40, -185f + 22 * (i % 3), 1.7f, if (i % 2 == 0) 0xFF2B3A46 else 0xFF3A3A4C, 0.95f)
    val shake = if (t in strike..strike + 0.45f) 6 * wave(t, 14f) * (1 - (t - strike) / 0.45f) else 0f
    val x = if (t < strike) mix(-230f, -48f, part(t, 0.4f, strike - 0.1f)) else mix(-48f, 62f, soft(part(t, 1.75f, 2.55f)))
    at(shake, 0f) {
        val pts = listOf(-250f to F - 20, -130f to F, -30f to F + 4, 70f to F - 50, 170f to F - 78, 290f to F - 60)
        val low = listOf(-130f to F + 86, -20f to F + 104, 90f to F + 84, 200f to F + 96)
        for (i in 0..2) edge(low[i].first, low[i].second, low[i + 1].first, low[i + 1].second, Hue.BLUE, 5f)
        for ((a, b) in listOf(1 to 0, 2 to 1, 4 to 3)) edge(pts[a].first, pts[a].second, low[b].first, low[b].second, Hue.BLUE, 5f)
        edge(pts[3].first, pts[3].second, low[2].first, low[2].second, Hue.BLUE, 5f)
        val broken = t > strike
        for (i in 0..4) {
            val (a, b) = pts[i] to pts[i + 1]
            if (i == 2 && broken) {
                val fall = part(t, strike, strike + 1.2f)
                edge(a.first, a.second, a.first + 20 - 18 * fall, a.second + 26 * fast(fall), Hue.GREY, 6f)
                at(mix(a.first, b.first, 0.55f), mix(a.second, b.second, 0.55f) + 320 * fall * fall, 1f, 150 * fall) { edge(-22f, 8f, 22f, -8f, Hue.GREY, 6f, alpha = 1 - fall) }
                val mend = part(t, 3f, 3.5f)
                edge(b.first, b.second, a.first, a.second, Hue.GOLD, 7f, fast(mend))
            } else edge(a.first, a.second, b.first, b.second, if (broken && i > 2) Hue.MINT else Hue.GREY, 6f)
        }
        for ((i, q) in (pts + low).withIndex()) node(q.first, q.second, 12f, if (i == 3 && t > 2.5f) Hue.GOLD else Hue.DEEP, Hue.MINT)
        if (flash > 0 && t < 4) for (w in listOf(13f, 5f)) shape(if (w > 6) Hue.GOLD else Hue.WHITE, if (w > 6) 0.5f else 1f, w) { go(60f, top); line(20f, -130f); line(48f, -96f); line(4f, -40f); line(34f, -18f); line(20f, F - 20) }
        burst(20f, F - 20, (t - strike) * 1.2f, 90f, 22, listOf(Hue.WHITE, Hue.GOLD, Hue.SUN))
        burst(20f, F - 24, (t - 3.5f) * 1.4f, 50f, 12)
        val j = part(t, 1.75f, 2.55f)
        val floor = if (t < 1.75f) mix(F - 16, F + 3, part(x, -230f, -48f)) else mix(F + 3, F - 60, soft(j))
        val act = when {
            t < strike - 0.1f -> dash(t, 3f).copy(night = true)
            t < 1.75f -> Act(lx = -1.5f, ly = -0.6f, rx = 1.5f, ry = -0.6f, smile = -0.5f, turn = -12f, squash = -0.08f, night = true, gy = -0.3f)
            j < 1 -> Leap.copy(turn = -360 * soft(j), night = true)
            else -> blend(Act(squash = 0.16f, night = true), Brave.copy(night = true), spring(part(t, 2.6f, 3f))).alive(t)
        }
        glow(x, floor - 44, 66f, Hue.SUN, 0.35f)
        ed(x, floor - 92 * hump(j), t, act)
    }
    for (i in 0..50) { val w = right - left + 80; val rx = left + chance(i, 20) * w; val ry = top + ((chance(i, 21) + t * (1.5f + 0.5f * chance(i, 22))) % 1f) * (bottom - top + 30); edge(rx - ry * 0.12f, ry, rx - ry * 0.12f - 3, ry + 17, Hue.MIST, 1.5f, alpha = 0.4f) }
}

// 9. Nuclei e crolli: i gusci cadono uno dopo l'altro, resta il nucleo.
private fun Pen.shells(t: Float) {
    sky(Hue.PLUM, Hue.BARK)
    val cy = 62f
    for (i in 0..24) { val k = (chance(i, 30) + t * 0.12f) % 1f; disc(mix(left, right, chance(i, 31)), mix(bottom, top, k), 1.5f + 2 * chance(i, 32), Hue.SUN, 0.5f * (1 - k)) }
    val radii = listOf(178f, 132f, 88f)
    val falls = listOf(1.25f, 1.95f, 2.65f)
    val tints = listOf(Hue.GREY, Hue.BLUE, Hue.MINT)
    glow(0f, cy, 120f + 90 * part(t, 2.6f, 3.2f) + 6 * wave(t, 0.6f), Hue.SUN, 0.65f)
    for (r in 0..2) {
        val n = 12 - 2 * r
        for (i in 0 until n) {
            val a = TAU * (i + 0.5f) / n
            val late = falls[r] + 0.2f * chance(i, 40 + r)
            val k = (t - late).coerceAtLeast(0f)
            if (k > 1.6f) continue
            val warn = if (t in falls[r] - 0.35f..late) 2 * wave(t, 12f, i * 0.3f) else 0f
            at(radii[r] * sin(a) * (1 + 0.16f * k) + warn, cy - radii[r] * cos(a) + 420 * k * k, 1f, (chance(i, 50) - 0.5f) * 260 * k) {
                val half = TAU / n / 2
                shape(tints[r], 1f - 0.3f * k, 7f) { for (q in 0..6) { val b = a - half * 0.86f + half * 1.72f * q / 6; val (px, py) = radii[r] * sin(b) - radii[r] * sin(a) to -radii[r] * cos(b) + radii[r] * cos(a); if (q == 0) go(px, py) else line(px, py) } }
                node(0f, 0f, 9f, Hue.BARK, tints[r])
            }
        }
    }
    disc(0f, cy, 46f, Hue.RUST); disc(0f, cy - 3, 43f, Hue.GOLD); oval(-14f, cy - 22, 13f, 7f, Hue.WHITE, 0.45f)
    for (i in 0..4) { val a = TAU * i / 5 + 0.2f * t; val b = TAU * ((i + 2) % 5) / 5 + 0.2f * t; edge(27 * sin(a), cy + 27 * cos(a), 27 * sin(b), cy + 27 * cos(b), Hue.RUST, 2.5f, alpha = 0.6f) }
    for (i in 0..4) { val a = TAU * i / 5 + 0.2f * t; node(27 * sin(a), cy + 27 * cos(a), 6f, Hue.WHITE, Hue.RUST) }
    pulse(0f, cy, t - 2.9f, 190f, Hue.GOLD)
    val tops = radii.map { cy - it - 4 } + (cy - 47)
    val stage = when { t < 1.15f -> 0; t < 1.85f -> 1; t < 2.55f -> 2; else -> 3 }
    val starts = listOf(0.4f, 1.15f, 1.85f, 2.55f)
    val k = part(t, starts[stage], starts[stage] + 0.45f)
    val from = if (stage == 0) -330f else tops[stage - 1]
    val side = if (stage % 2 == 0) -1 else 1
    val y = mix(from, tops[stage], k * k) - (if (stage > 0) 40 * hump(k) else 0f)
    val act = if (k < 1) Leap.copy(turn = side * 200f * (1 - k), night = true) else if (stage == 3) blend(Act(squash = 0.2f, night = true), Brave.copy(night = true), spring(part(t, 3.05f, 3.45f))).alive(t) else Act(squash = 0.1f, smile = 0f, gy = 0.8f, ly = -0.3f, ry = -0.3f, night = true)
    ed(side * 22f * hump(k), y, t, act, 24f)
    burst(0f, tops[3], t - 3f, 90f, 18)
}

// 10. Previsioni: un passo nel vuoto, e il legame appare sotto i piedi.
private fun Pen.leapOfFaith(t: Float) {
    sky(Hue.NIGHT, 0xFF5A4A66)
    val walk = part(t, 1.35f, 3.3f)
    val along = walk * walk * 0.35f + walk * 0.65f
    val x = if (t < 0.9f) mix(-130f, -34f, part(t, 0.3f, 0.9f)) else -34f + 424 * along
    fun nx(i: Int) = -20f + 105 * i
    fun ny(i: Int) = F + listOf(0f, -18f, -6f, -34f, -40f, -74f, -60f)[i]
    fun road(px: Float): Float { val i = floor((px - nx(0)) / 105).toInt(); return if (i < 0) F else if (i > 5) ny(6) else mix(ny(i), ny(i + 1), (px - nx(i)) / 105) }
    val (cx, cy) = (x - -34f) * 1f to (road(x) - F)
    starry(t, 64, cx * 0.25f)
    glow(110 - cx * 0.05f, -120f, 90f, Hue.PEACH, 0.35f); disc(110 - cx * 0.05f, -120f, 27f, Hue.PEACH)
    hills(150f, 50f, 300f, Hue.DEEP, cx * 0.3f, 0.7f)
    at(-cx, -cy) {
        shape(0xFF2A2433) { go(-700f, F + 2); line(-14f, F + 2); line(-22f, F + 30); line(-8f, F + 60); line(-34f, F + 110); line(-30f, F + 500); line(-700f, F + 500); close() }
        shape(Hue.LEAF) { go(-700f, F + 1); line(-12f, F + 1); line(-18f, F + 11); line(-700f, F + 13); close() }
        for (i in 0..5) {
            dots(nx(i), ny(i) + 5, nx(i + 1), ny(i + 1) + 5, Hue.MINT, 2f, 11f, 0.5f + 0.3f * wave(t, 0.6f, i * 0.1f), t * 1.4f)
            val p = part(x + 46, nx(i), nx(i + 1))
            if (x > -33.5f || i > 0) { edge(nx(i), ny(i) + 5, nx(i + 1), ny(i + 1) + 5, Hue.GOLD, 15f, p, 0.25f); edge(nx(i), ny(i) + 5, nx(i + 1), ny(i + 1) + 5, Hue.GOLD, 6f, p) }
            if (p > 0 && p < 1 && x > -33.5f) glow(mix(nx(i), nx(i + 1), p), mix(ny(i), ny(i + 1), p) + 5, 24f, Hue.WHITE, 0.9f)
        }
        for (i in 1..6) { val hit = x + 40 > nx(i); node(nx(i), ny(i) + 6, 13f + if (hit) 6 * hump(part(x + 40, nx(i), nx(i) + 60)) else 0f, if (hit) Hue.GOLD else 0xFF5A4A66, if (hit) Hue.WHITE else Hue.MINT) }
        for (i in 0..3) { dots(nx(i + 1), ny(i + 1) + 5, nx(i + 1) + 40, ny(i + 1) - 70, Hue.MINT, 1.5f, 11f, 0.3f); node(nx(i + 1) + 40, ny(i + 1) - 70, 7f, 0xFF5A4A66, Hue.MINT, 0.6f) }
        val doubt = t in 0.9f..1.35f
        val act = when {
            t < 0.9f -> dash(t, 2.4f)
            doubt -> Act(lx = -1.4f, ly = -0.2f, rx = 1.5f, ry = -0.35f, smile = -0.25f, gy = 1f, turn = 9 * wave(t, 1.4f), gx = 0.9f)
            walk < 1 -> dash(t, 2f + walk)
            else -> blend(dash(t), Brave, spring(part(t, 3.3f, 3.7f))).alive(t)
        }.copy(night = true)
        glow(x, road(x) - 44, 60f, Hue.SUN, 0.3f)
        ed(x, road(x) + 1, t, act)
        burst(x, road(x), t - 3.35f, 90f, 18)
    }
}

// 11. Diretti: surf su una freccia, controvento.
private fun Pen.arrowSurf(t: Float) {
    sky(Hue.BLUE, Hue.PEACH)
    val w = right - left + 260
    fun flow(i: Int, speed: Float) = right + 130 - (chance(i, 60) * w + t * speed) % w
    for (i in 0..6) cloud(flow(i, 60f + 25 * (i % 3)), mix(-190f, 210f, chance(i, 61)), 0.7f + 0.7f * chance(i, 62), alpha = 0.55f + 0.1f * (i % 3))
    for (i in 20..33) { val x = flow(i, 620f); val y = mix(-200f, bottom, chance(i, 63)); edge(x, y, x + 60, y, Hue.WHITE, 2f, alpha = 0.5f) }
    for (i in 40..45) { val x = left - 130 + (chance(i, 64) * w + t * (90 + 50f * (i % 3))) % w; val y = mix(-170f, 230f, (i - 40) / 5f) + 8 * wave(t, 0.4f, i * 0.2f); arrow(x - 42, y, x + 42, y, if (i % 2 == 0) Hue.MINT else Hue.WHITE, 8f, 22f, alpha = 0.6f) }
    val come = fast(part(t, 0.3f, 1.1f))
    val j = part(t, 1.7f, 2.75f)
    val x = mix(-330f, -4f, come) + 10 * wave(t, 0.35f)
    val y = 76f + 10 * wave(t, 0.55f)
    val tilt = -7 + 6 * wave(t, 0.55f, 0.25f)
    at(x, y, 1f, tilt) {
        for (k in 1..5) edge(-118f - 24 * k + (t * 200 % 24), -4f + 4 * (k % 3), -104f - 24 * k + (t * 200 % 24), -4f + 4 * (k % 3), Hue.WHITE, 3f, alpha = 0.7f - 0.12f * k)
        arrow(-112f, 7f, 124f, 7f, 0xFF9A4B35, 22f, 52f); arrow(-112f, 0f, 124f, 0f, Hue.RUST, 22f, 52f); edge(-106f, -5f, 60f, -5f, Hue.WHITE, 4f, alpha = 0.35f)
    }
    val lift = 118 * hump(j)
    val ride = Act(lx = -1.5f, ly = -0.25f, rx = 1.5f, ry = 0.1f, turn = tilt + 6, squash = 0.06f, smile = 1f, gx = 0.9f)
    val landed = part(t, 2.75f, 3.15f)
    ed(x - 8, y - 9 - lift, t, if (j > 0 && j < 1) Leap.copy(turn = 720 * soft(j)) else if (t > 2.75f) blend(ride.copy(squash = 0.2f), Brave.copy(turn = tilt + 2), spring(landed)).alive(t) else ride)
    if (j > 0 && j < 1) for (k in 1..4) ring(x - 8, y - 48 - 118 * hump((j - k * 0.03f).coerceAtLeast(0f)), 27f, 2f, Hue.WHITE, 0.4f - 0.08f * k)
    burst(x - 8, y - 6, t - 2.75f, 100f, 18, listOf(Hue.WHITE, Hue.GOLD, Hue.SUN))
}

// 12. Motivi: lo stesso disegno di frecce, ripetuto come in un caleidoscopio. Ed ci balla dentro.
private fun Pen.kaleidoscope(t: Float) {
    sky(Hue.TEAL, Hue.PLUM)
    val cy = 42f
    val open = spring(part(t, 0.4f, 1.3f))
    val beat = t * 1.9f
    val kick = 1 + 0.05f * (1 - beat % 1f)
    fun motif(s: Float, color: Long, feed: Boolean, alpha: Float) {
        val q = (0..2).map { s * sin(TAU * it / 3) to -s * cos(TAU * it / 3) }
        for (i in 0..2) { val (a, b) = if (feed && i == 2) q[0] to q[2] else q[i] to q[(i + 1) % 3]; val (dx, dy) = b.first - a.first to b.second - a.second; arrow(a.first + dx * 0.16f, a.second + dy * 0.16f, b.first - dx * 0.16f, b.second - dy * 0.16f, color, s * 0.11f, s * 0.36f, alpha = alpha) }
        for (i in 0..2) disc(q[i].first, q[i].second, s * 0.17f, color, alpha)
    }
    val far = maxOf(right - left, bottom - top)
    for (r in 4 downTo 1) {
        val n = 6 * r
        val rad = (26f + 66 * r) * open
        if (rad - 60 > far) continue
        for (i in 0 until n) {
            val a = TAU * i / n + (if (r % 2 == 0) 0.22f else -0.22f) * t
            val lit = (floor(beat).toInt() + i + r) % 3 == 0
            at(rad * sin(a), cy - rad * cos(a), kick, a * 360 / TAU + (if (r % 2 == 0) 60 else 0)) { motif(25f, if (lit) listOf(Hue.GOLD, Hue.SUN, Hue.MINT, Hue.DUSK)[(r + i) % 4] else Hue.MINT, r % 2 == 0, if (lit) 1f else 0.3f) }
        }
    }
    disc(0f, cy, 62f * open * kick, Hue.PLUM); ring(0f, cy, 62f * open * kick, 4f, Hue.GOLD)
    glow(0f, cy, 60f, Hue.SUN, 0.5f)
    val moves = listOf(
        Act(lx = -1.3f, ly = -1.2f, rx = 1.4f, ry = 0.7f, turn = -12f, smile = 1f, gx = -0.7f), Act(lx = -1.4f, ly = 0.7f, rx = 1.3f, ry = -1.2f, turn = 12f, smile = 1f),
        Act(lx = -1.5f, ly = 0f, rx = 1.5f, ry = 0f, smile = 1f, lid = 0.15f, gx = 0f), Act(lx = -1.2f, ly = -1.3f, rx = 1.2f, ry = -1.3f, air = true, smile = 1f, gx = 0f),
    )
    val b = floor(beat).toInt()
    val dance = blend(moves[(b + 3) % 4], moves[b % 4], spring(part(beat % 1f, 0f, 0.5f)))
    val come = part(t, 0.5f, 1.1f)
    val end = part(t, 3.3f, 3.7f)
    val act = (if (come < 1) Leap.copy(turn = 360 * come) else blend(dance, Cheer.copy(lid = 1f), spring(end)).let { if (end >= 1) it.alive(t) else it }).copy(night = true)
    val y = cy + 44 - 15 * hump(beat % 1f) * (if (come >= 1) 1 - 0.6f * end else 0f)
    ed(0f, mix(-300f, y, come * come), t, act, 27f)
}

// 13. Bipartiti: una teleferica dalla sponda dei tondi a quella dei quadrati.
private fun Pen.zipLine(t: Float) {
    sky(Hue.ICE, Hue.SAGE)
    disc(0f, -120f, 30f, Hue.GOLD, 0.9f); glow(0f, -120f, 100f, Hue.WHITE, 0.7f)
    hills(120f, 70f, 260f, Hue.LEAF, 60f, 0.6f)
    for (i in 0..4) cloud(-190 + 100f * i + 12 * wave(t, 0.08f, i * 0.3f), 190f + 14 * (i % 2), 1.5f, alpha = 0.7f)
    shape(Hue.BROWN) { go(-112f, top - 20); quad(-88f, -80f, -106f, 20f); quad(-90f, 110f, -116f, bottom + 20); line(left - 40, bottom + 20); line(left - 40, top - 20); close() }
    shape(Hue.BLUE) { go(112f, top - 20); quad(92f, -60f, 108f, 30f); quad(90f, 120f, 116f, bottom + 20); line(right + 40, bottom + 20); line(right + 40, top - 20); close() }
    val ys = listOf(-136f, -66f, 4f, 74f, 144f)
    val links = listOf(1 to 3, 0 to 2, 2 to 4, 3 to 1, 4 to 3, 2 to 0)
    val ride = part(t, 0.95f, 2.5f)
    for ((i, l) in links.withIndex()) {
        val k = if (i == 0) part(t, 0.4f, 0.85f) else part(t, 2.5f + 0.13f * i, 2.95f + 0.13f * i)
        val sag = if (i == 0) 24 * hump(soft(ride)) else 0f
        val p = fast(k)
        if (p > 0) shape(if (i == 0) Hue.RUST else Hue.TEAL, 1f, if (i == 0) 5f else 4f) { go(-104f, ys[l.first]); if (p < 1) line(mix(-104f, 104f, p), mix(ys[l.first], ys[l.second], p)) else quad(0f, (ys[l.first] + ys[l.second]) / 2 + 2 * sag, 104f, ys[l.second]) }
    }
    for ((i, y) in ys.withIndex()) {
        val hit = spring(part(t, 2.6f + 0.1f * i, 3f + 0.1f * i))
        node(-108f, y, 15f + 3 * hump(hit.coerceIn(0f, 1f)), Hue.SUN, Hue.WHITE)
        at(108f, y, 1f + 0.2f * hump(hit.coerceIn(0f, 1f))) { box(-15f, -15f, 30f, 30f, Hue.WHITE); box(-11f, -11f, 22f, 22f, Hue.GOLD) }
    }
    val p = soft(ride)
    val zx = mix(-84f, 84f, p)
    val zy = mix(ys[1], ys[3], (zx + 104) / 208) + 24 * hump(soft(ride)) * hump((zx + 104) / 208)
    val finish = part(t, 2.5f, 3.2f)
    val hang = Act(lx = -0.5f, ly = -1.5f, rx = 0.5f, ry = -1.5f, air = true, turn = 22 * (1 - ride) * part(t, 0.95f, 1.2f) - 14 * wave(t, 0.9f) * hump(ride), smile = 1f, gx = 0.9f)
    if (finish <= 0) {
        if (ride > 0) for (k in 1..4) edge(zx - 20f * k - 16, zy + 40 + 6 * (k % 2), zx - 20f * k - 4, zy + 36 + 6 * (k % 2), Hue.WHITE, 3f, alpha = 0.8f - 0.15f * k)
        disc(zx, zy, 6f, Hue.BARK); burst(zx, zy, (t * 3) % 1f * (if (ride > 0) 1 else 0), 14f, 6, listOf(Hue.GOLD))
        ed(zx, zy + 46 + 1.62f * 24, t, hang, 24f)
    } else {
        // Un ultimo salto verso il centro, su una pedana di legami.
        val x = mix(84f, 0f, soft(finish)); val y = mix(zy + 85, F + 34, finish) - 70 * hump(finish)
        oval(0f, F + 38, 50f * spring(part(t, 2.6f, 3f)), 10f, Hue.TEAL); oval(0f, F + 34, 50f * spring(part(t, 2.6f, 3f)), 10f, Hue.MINT)
        ed(x, y, t, if (finish < 1) Leap.copy(turn = -360 * soft(finish)) else blend(Act(squash = 0.2f), Brave, spring(part(t, 3.2f, 3.6f))).alive(t))
        burst(0f, F + 34, t - 3.2f, 80f, 16)
    }
}

// 14. Colori e flussi: tre correnti, una strettoia e un salto.
private fun Pen.rapids(t: Float) {
    sky(Hue.ICE, Hue.MIST)
    val fall = part(t, 1.75f, 2.7f)
    val shift = t * 210
    for (i in 0..3) cloud(right + 60 - (i * 150f + t * 22) % (right - left + 160), -165f + 26 * (i % 3), 1f)
    hills(30f, 50f, 280f, Hue.SAGE, t * 40); hills(56f, 34f, 200f, Hue.LEAF, t * 90)
    fun water(x: Float, k: Int) = 70f + 30 * k + 8 * wave((x + shift * (1 - 0.12f * k)) / 170f, 1f, k * 0.27f) + 3 * wave(t, 1.1f, x / 90f)
    // La strettoia: due rocce che arrivano veloci e costringono a saltare.
    val gate = mix(470f, -560f, part(t, 0.7f, 2.9f))
    for (k in 0..3) {
        shape(listOf(Hue.BLUE, Hue.MINT, Hue.DUSK, Hue.TEAL)[k]) { var x = left - 30; go(x, bottom + 30); while (x < right + 40) { line(x, water(x, k)); x += 10 }; line(x, bottom + 30); close() }
        if (k == 0 || k == 2) at(gate + 46 * k, 0f, if (k == 0) 1f else 0.8f) {
            shape(Hue.BARK) { go(-62f, bottom + 60); line(-46f, 80f); line(-22f, 38f); line(4f, 22f); line(28f, 48f); line(48f, 90f); line(66f, bottom + 60); close() }
            shape(Hue.GREY, 0.3f) { go(-46f, 80f); line(-22f, 38f); line(4f, 22f); line(-8f, 74f); close() }
        }
    }
    for (i in 0..13) { val w = right - left + 80; val x = right + 40 - (chance(i, 70) * w + shift * 1.1f) % w; val y = water(x, i % 4) + 11; edge(x, y, x + 20, y, Hue.WHITE, 2.6f, alpha = 0.6f) }
    val x = mix(-260f, 0f, fast(part(t, 0.3f, 1.2f))) + 6 * wave(t, 0.4f)
    val base = water(x, 1)
    val y = base - 128 * hump(fall)
    val tilt = if (fall > 0 && fall < 1) mix(-26f, 24f, fall) else (water(x + 16, 1) - water(x - 16, 1)) * 1.1f
    val act = if (fall > 0 && fall < 1) Leap.copy(air = false, lx = -1.4f, ly = -1f, rx = 1.4f, ry = -1f) else if (t < 1.75f) Act(lx = -1.5f, ly = -0.1f, rx = 1.5f, ry = -0.2f, smile = 0.9f) else blend(Act(squash = 0.2f), Brave, spring(part(t, 2.8f, 3.3f))).alive(t)
    at(x, y, 1f, tilt) {
        ed(0f, -3f, t, act)
        for (i in -2..2) { edge(i * 19f - 4, 6f, i * 19f + 4, 6f, Hue.BARK, 15f); edge(i * 19f - 4, 4f, i * 19f + 4, 4f, Hue.BROWN, 13f) }
        for (i in listOf(-1, 1)) edge(i * 20f - 1, -2f, i * 20f + 1, 11f, Hue.GOLD, 4f)
    }
    if (fall <= 0 || fall >= 1) for (i in 0..5) { val k = (t * 2.2f + i / 6f) % 1f; disc(x - 48 - 34 * k, base + 4 - 26 * hump(k), 4f * (1 - k), Hue.WHITE, 0.9f) }
    for (i in -7..7) { val k = part(t, 2.7f, 3.5f); if (k > 0 && k < 1) { disc(x + i * 15f * (0.6f + k), base - (120 - 9 * abs(i)) * hump(k) * (0.7f + 0.5f * chance(i + 9, 71)), 7f * (1 - k), listOf(Hue.WHITE, Hue.BLUE, Hue.MINT, Hue.DUSK)[(i + 8) % 4]) } }
}

// 15. Reti e matrici: una scala di celle, e ogni passo accende anche quella simmetrica.
private fun Pen.matrixStairs(t: Float) {
    sky(0xFF0C2027, Hue.DEEP)
    val c = 50f
    val h = Hops(t, 0.6f, 0.44f, 6)
    fun px(i: Int) = i * c
    fun py(i: Int) = -i * c
    val x = h.along(::px); val y = h.along(::py)
    at(-x - 4, F - 8 - y) {
        for (i in -4..11) for (j in -5..14) {
            val (gx, gy) = i * c - c / 2 to -j * c
            if (gx - x < left - c || gx - x > right + c) continue
            val stair = i == j && i in 0..6
            val reached = stair && (i <= h.i && t > 0.6f || h.done)
            val step = (h.i + h.x).let { s -> minOf(abs(i - s), abs(j - s)) }
            val one = chance(i * 31 + j * 17 + 900, if (minOf(i, j) <= h.i + h.x) 1 else 2) > 0.55f || stair
            val near = (1 - step / 2.4f).coerceIn(0f, 1f)
            val blink = if (chance(i * 13 + j * 7 + 500, floor(t * 2).toInt()) > 0.93f) 0.25f else 0f
            box(gx + 2, gy + 2, c - 4, c - 4, if (reached) Hue.GOLD else if (i == j) Hue.TEAL else Hue.BLUE, if (reached) 1f else 0.16f + 0.3f * near + blink)
            val ink = if (reached) Hue.BARK else Hue.MINT
            val a = if (reached) 0.9f else 0.35f + 0.6f * near
            if (one) edge(gx + c / 2, gy + 16, gx + c / 2, gy + 34, ink, 3.6f, alpha = a) else oval(gx + c / 2, gy + 25, 6.5f, 9.5f, ink, a, 3.2f)
        }
        // La croce di riga e colonna segue Ed.
        box(x - 2000, y + 2, 4000f, c - 4, Hue.MINT, 0.07f); box(x - c / 2 + 2, y - 2000, c - 4, 4000f, Hue.MINT, 0.07f)
        for (i in 0..6) burst(px(i), py(i), (t - 0.6f - 0.44f * i) * 1.7f, 44f, 10, listOf(Hue.GOLD, Hue.MINT, Hue.WHITE))
        glow(x, y - 40, 70f, Hue.SUN, 0.4f)
        ed(x, y + 2 - 44 * h.lift, t, pose(h, t, Brave.copy(night = true), 3.24f))
    }
}

// 16. Modelli di rete: un seme, e la rete cresce fino alle nuvole con Ed in cima.
private fun Pen.beanstalk(t: Float) {
    val k = part(t, 1f, 3.25f)
    val rise = 760 * soft(k)
    sky(if (k > 0.5f) Hue.BLUE else Hue.MIST, Hue.PEACH)
    if (k in 0.01f..0.99f) { sky(Hue.MIST, Hue.PEACH); box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.BLUE, 0.45f * k) } else if (k >= 1) { sky(Hue.MIST, Hue.PEACH); box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.BLUE, 0.45f) }
    glow(96f, -130f, 120f, Hue.WHITE, 0.9f); disc(96f, -130f, 32f, Hue.GOLD)
    hills(60f + rise * 0.35f, 60f, 300f, Hue.SAGE, 40f); hills(84f + rise * 0.6f, 40f, 220f, Hue.LEAF, 0f)
    for (i in 0..8) { val y = -150f - 110 * i + rise; if (y > top - 40 && y < bottom + 40) cloud(listOf(-120f, 130f, 30f, -80f, 110f)[i % 5] + 12 * wave(t, 0.1f, i * 0.2f), y, 1.2f) }
    at(0f, rise) {
        box(left - 40, F + 2, right - left + 80, 700f, Hue.BROWN); box(left - 40, F + 2, right - left + 80, 14f, Hue.LEAF)
        fun stem(y: Float) = 15 * sin((F - y) / 62f) * part(F - y, 0f, 120f) * (1 - part(-rise + F - y, -70f, 0f))
        val tip = F - rise
        if (k > 0) shape(Hue.TEAL, 1f, 9f) { go(0f, F + 6); var y = F; while (y > tip) { line(stem(y), y); y -= 12 }; line(0f, tip + 4) }
        for (i in 1..13) {
            val y = F - 54f * i
            val g = spring(part(tip, y, y - 90))
            if (g <= 0) continue
            val s = if (i % 2 == 0) 1 else -1
            val (bx, by) = stem(y) + s * (46 + 22 * chance(i, 80)) * g to y - 26 * g + 3 * wave(t, 0.5f, i * 0.2f)
            shape(Hue.TEAL, 1f, 5f) { go(stem(y), y); quad(stem(y) + s * 30 * g, y, bx, by) }
            if (i % 3 != 0) { edge(bx, by, bx + s * 26 * g, by - 22 * g, Hue.TEAL, 3.5f); edge(bx, by, bx + s * 30 * g, by + 12 * g, Hue.TEAL, 3.5f); node(bx + s * 26 * g, by - 22 * g, 7f * g, Hue.WHITE); node(bx + s * 30 * g, by + 12 * g, 6f * g, Hue.WHITE) }
            node(bx, by, (if (i % 3 == 0) 17f else 11f) * g, listOf(Hue.RUST, Hue.GOLD, Hue.MINT)[i % 3], Hue.WHITE)
        }
        val seed = part(t, 0.5f, 0.95f)
        if (seed > 0 && k <= 0.05f) { oval(0f, F + 4, 26f, 8f, Hue.BARK); disc(0f, mix(F - 70, F + 2, seed * seed), 6f, Hue.GOLD) }
        if (k > 0) { oval(0f, tip + 6, 40f * spring(part(k, 0f, 0.1f)), 12f, Hue.RUST); oval(0f, tip + 1, 40f * spring(part(k, 0f, 0.1f)), 12f, Hue.GOLD) }
        burst(0f, F, (t - 0.95f) * 1.4f, 60f, 14, listOf(Hue.BROWN, Hue.LEAF, Hue.GOLD))
        val up = part(t, 1f, 1.3f)
        val act = when {
            t < 0.5f -> Act(rx = 1.2f, ry = -0.9f, gx = 0.3f, gy = -0.5f)
            t < 1f -> Act(lx = -0.9f, ly = 0.6f, rx = 0.9f, ry = 0.7f, gy = 1f, gx = 0.9f)
            k < 1 -> Act(lx = -1.5f, ly = -0.1f + 0.2f * wave(t, 2f), rx = 1.5f, ry = -0.1f - 0.2f * wave(t, 2f), squash = 0.14f * (1 - k), smile = 1f, gy = -0.9f, gx = 0.1f, turn = 5 * wave(t, 1.3f))
            else -> Cheer.copy(lid = 1f).alive(t)
        }
        ed(mix(-34f, 0f, up), (if (k > 0) tip else F) + 1 - 46 * hump(up), t, act)
    }
    burst(0f, F, t - 3.25f, 100f, 18)
}

// 17. Vista da vicino: dentro la lente ogni nodo è un mondo, e Ed ne salta fuori.
private fun Pen.lens(t: Float) {
    sky(Hue.DEEP, Hue.PLUM)
    fun web(alpha: Float, spin: Float) {
        for (i in 0..11) { val a = TAU * i / 12 + spin; val r = 90f + 36 * (i % 3); for (d in listOf(1, 4)) { val b = TAU * (i + d) / 12 + spin; val q = 90f + 36 * ((i + d) % 3); edge(r * sin(a), r * cos(a), q * sin(b), q * cos(b), Hue.MINT, 2f, alpha = alpha * 0.6f) } }
        for (i in 0..11) { val a = TAU * i / 12 + spin; val r = 90f + 36 * (i % 3); node(r * sin(a), r * cos(a), 6f + 2 * (i % 3), if (i % 4 == 0) Hue.GOLD else Hue.DEEP, Hue.MINT, alpha) }
    }
    val cy = 24f
    // Uno zoom che non finisce: ogni rete ne contiene un'altra.
    for (n in 0..3) { val z = (n + t * 0.42f) % 4f; val s = exp(1.15f * (z - 2.4f)); at(0f, cy, s, t * 7) { web((if (z < 1f) z else if (z > 3f) 4 - z else 1f) * 0.7f, n * 0.7f) } }
    val come = spring(part(t, 0.5f, 1.3f))
    val lx = mix(260f, 0f, come) + 26 * wave(t, 0.32f) * (1 - part(t, 2f, 2.5f)) * part(t, 1f, 1.4f)
    val ly = cy + mix(190f, 0f, come)
    val r = 104f
    edge(lx + r * 0.72f, ly + r * 0.72f, lx + r * 1.5f, ly + r * 1.5f, Hue.BARK, 26f); edge(lx + r * 0.86f, ly + r * 0.86f, lx + r * 1.5f, ly + r * 1.5f, Hue.BROWN, 18f)
    val zoom = soft(part(t, 1f, 2.5f))
    inside(lx, ly, r) {
        disc(lx, ly, r, Hue.ICE)
        at(lx, ly, mix(0.35f, 1.15f, zoom)) {
            for (i in 0..7) { val a = TAU * i / 8 + 0.12f * t; edge(0f, 20f, 190 * sin(a), 20 + 190 * cos(a), Hue.TEAL, 7f); for (b in listOf(-0.3f, 0.3f)) edge(108 * sin(a), 20 + 108 * cos(a), 170 * sin(a + b), 20 + 170 * cos(a + b), Hue.TEAL, 4f, alpha = 0.5f); node(108 * sin(a), 20 + 108 * cos(a), 20f, listOf(Hue.GOLD, Hue.MINT, Hue.DUSK)[i % 3], Hue.TEAL) }
            disc(0f, 24f, 46f, Hue.TEAL); disc(0f, 20f, 43f, Hue.MINT); oval(-14f, 2f, 13f, 7f, Hue.WHITE, 0.6f)
            if (t < 2.55f) ed(0f, -20f, t, if (t < 1.9f) Act(rx = 1.3f, ry = -1f + 0.3f * wave(t, 2.5f), smile = 1f) else Act(squash = 0.24f * part(t, 2.2f, 2.5f), gy = -0.8f, ly = 0.9f, ry = 0.9f), 20f)
        }
        shape(Hue.WHITE, 0.5f, 7f) { go(lx - 80, ly - 30); quad(lx - 66, ly - 72, lx - 24, ly - 84) }
    }
    ring(lx, ly, r, 13f, Hue.BARK); ring(lx, ly, r, 6f, Hue.GOLD)
    val j = part(t, 2.55f, 3.2f)
    burst(lx, ly + 20, (t - 2.55f) * 1.1f, 150f, 26, listOf(Hue.WHITE, Hue.MINT, Hue.GOLD))
    if (j > 0) { oval(0f, F + 24, 56f * j, 11f, Hue.NIGHT, 0.6f); ed(0f, mix(4f, F + 22, j * j) - 50 * hump(j), t, if (j < 1) Leap.copy(turn = 360 * soft(j)) else Brave.alive(t), mix(24f, 34f, soft(j))) }
}

// 18. Comunità: un arcipelago al tramonto; ogni isola accende le sue luci quando passa la barca.
private fun Pen.archipelago(t: Float) {
    sky(Hue.MAUVE, Hue.DUSK)
    val sail = soft(part(t, 0.3f, 3.3f)) * 520
    glow(60f, 46f, 150f, Hue.GOLD, 0.8f); disc(60f, 40f, 40f, Hue.PEACH)
    for (i in 0..4) cloud(-200 + 120f * i - sail * 0.08f, -150f + 30 * (i % 3), 1f, Hue.PEACH, 0.7f)
    val sea = 66f
    ground(sea, 0xFF3F6C7D)
    for (i in 0..9) { val w = 40f - 3 * i; edge(60 - w + 5 * wave(t, 0.5f, i * 0.2f), sea + 6 + 7 * i, 60 + w + 5 * wave(t, 0.5f, i * 0.2f), sea + 6 + 7 * i, Hue.PEACH, 3f, alpha = 0.5f - 0.04f * i) }
    val tints = listOf(Hue.GOLD, Hue.MINT, Hue.RUST, Hue.LILAC)
    fun isle(i: Int) = -60f + 200 * i - sail * 0.82f
    for (i in 0..2) { val (a, b) = isle(i) + 62 to isle(i + 1) - 62; shape(Hue.PEACH, 0.8f, 2.5f) { go(a, sea - 8); quad((a + b) / 2, sea + 14, b, sea - 8) } }
    for (i in 0..3) {
        val x = isle(i)
        if (x < left - 120 || x > right + 120) continue
        val lit = part(-x, -40f, 20f).let { if (i == 3) part(t, 3.1f, 3.5f) else it }
        glow(x, sea - 34, 92f, tints[i], 0.65f * lit)
        shape(Hue.DEEP) { go(x - 74, sea + 5); quad(x - 46, sea - 20, x, sea - 18); quad(x + 46, sea - 20, x + 74, sea + 5); close() }
        val huts = listOf(-40f to -12f, -14f to -19f, 14f to -18f, 40f to -11f, 0f to -46f)
        for ((a, b) in listOf(0 to 1, 1 to 2, 2 to 3, 1 to 4, 2 to 4, 0 to 4, 3 to 4)) edge(x + huts[a].first, sea + huts[a].second - 9, x + huts[b].first, sea + huts[b].second - 9, tints[i], 2f, alpha = 0.25f + 0.7f * lit)
        for ((q, u) in huts.withIndex()) {
            val (hx, hy) = x + u.first to sea + u.second
            val on = part(lit, q * 0.15f, 0.4f + q * 0.15f)
            if (q == 4) { edge(hx, hy - 4, hx, hy + 30, Hue.NIGHT, 5f); disc(hx, hy - 9, 10f, Hue.NIGHT); disc(hx, hy - 9, 7f, tints[i], 0.15f + on) }
            else { box(hx - 9, hy - 15, 18f, 17f, Hue.NIGHT); shape(Hue.NIGHT) { go(hx - 13, hy - 14); line(hx, hy - 26); line(hx + 13, hy - 14); close() }; box(hx - 4, hy - 11, 8f, 8f, tints[i], 0.15f + on) }
        }
    }
    val bob = 4 * wave(t, 0.55f)
    val x = mix(-240f, -6f, fast(part(t, 0.3f, 1.3f)))
    val y = F + 26 + bob
    at(x, y, 1f, 4 * wave(t, 0.55f, 0.2f)) {
        edge(-20f, 0f, -20f, -140f, Hue.BARK, 5f)
        val puff = 30 + 7 * wave(t, 0.4f)
        shape(Hue.WHITE) { go(-16f, -136f); quad(-16f + puff * 2.1f, -100f, 46f, -52f); line(-16f, -46f); close() }
        for ((q, n) in listOf(0f to -106f, 22f to -84f, 2f to -66f).withIndex()) { edge(n.first, n.second, listOf(22f, 2f, 0f)[q], listOf(-84f, -66f, -106f)[q], Hue.TEAL, 2.5f); disc(n.first, n.second, 5f, Hue.RUST) }
        shape(Hue.RUST) { go(-20f, -140f); quad(-36f, -140f + 6 * wave(t, 1.2f), -46f, -132f + 5 * wave(t, 1.2f, 0.2f)); line(-20f, -126f); close() }
        ed(22f, 0f, t, (if (t < 3.1f) Act(lx = -1.3f, ly = -0.2f, rx = 1.6f, ry = -0.35f + 0.1f * wave(t, 0.7f), smile = 0.9f, gx = 1f) else blend(Act(rx = 1.6f, ry = -0.35f), Brave, spring(part(t, 3.1f, 3.5f)))).alive(t))
        shape(Hue.BROWN) { go(-66f, -8f); line(74f, -12f); quad(58f, 24f, 34f, 26f); line(-36f, 26f); quad(-58f, 22f, -66f, -8f); close() }
        edge(-64f, -7f, 72f, -11f, Hue.BARK, 5f); edge(-54f, 8f, 60f, 6f, Hue.GOLD, 3f)
    }
    shape(Hue.DEEP, 0.75f) { var q = left - 30; go(q, bottom + 30); while (q < right + 40) { line(q, F + 44 + 5 * wave((q + sail * 1.5f + t * 50) / 120f)); q += 10 }; line(q, bottom + 30); close() }
}

// 19. Algoritmi di comunità: la macchina che colora i gruppi da sola, quando Ed tira la leva.
// Tutto un po' più in basso: Ed sta in cima alla macchina, e sopra di lui c'è il titolo.
private fun Pen.factory(t: Float) {
    sky(Hue.SAND, Hue.MIST)
    at(0f, 36f) { assembly(t) }
}

private fun Pen.assembly(t: Float) {
    val go = t - 2.15f
    val speed = if (go > 0) t * 0.5f + go * 1.5f else t * 0.5f
    fun gear(x: Float, y: Float, r: Float, teeth: Int, turn: Float, color: Long) = at(x, y, 1f, turn) {
        for (i in 0 until teeth) at(0f, 0f, 1f, 360f * i / teeth) { shape(color) { go(-r * 0.15f, -r * 0.9f); line(-r * 0.11f, -r * 1.2f); line(r * 0.11f, -r * 1.2f); line(r * 0.15f, -r * 0.9f); close() } }
        disc(0f, 0f, r, color); disc(0f, 0f, r * 0.6f, Hue.SAND); for (i in 0..2) { val a = TAU * i / 3; edge(0f, 0f, r * 0.7f * sin(a), r * 0.7f * cos(a), color, r * 0.16f) }; disc(0f, 0f, r * 0.24f, color)
    }
    gear(-118f, -110f, 50f, 12, speed * 70, Hue.MIST); gear(-36f, -148f, 34f, 9, -speed * 103 + 12, Hue.SAGE); gear(132f, -124f, 58f, 14, speed * 62, Hue.MIST)
    val belt = F + 26
    val tints = listOf(Hue.RUST, Hue.GOLD, Hue.MINT)
    val w = right - left + 120
    val roll = t * 70 + maxOf(0f, go) * 70
    box(left - 40, belt, right - left + 80, 13f, Hue.BARK)
    var wx = left - 20 + (roll % 34); while (wx < right + 40) { at(wx, belt + 23, 1f, roll * 4) { disc(0f, 0f, 12f, Hue.GREY); edge(-7f, 0f, 7f, 0f, Hue.BARK, 3f) }; wx += 34 }
    for (i in 0..8) {
        val x = left - 60 + ((i * w / 9f) + roll) % w
        val done = x > 22 && go > 0
        val hop = if (done) 20 * abs(wave(t, 1.2f, i * 0.2f)) else 0f
        if (x > 40) { val near = left - 60 + (((i + 1) * w / 9f) + roll) % w; if (done && near > x) edge(x, belt - 16, near, belt - 16, tints[i / 3], 4f) }
        buddy(x, belt - 15 - hop, 14f, if (done) tints[i / 3] else Hue.GREY, 0.6f, 0f, if (done) 1f else -0.1f)
    }
    // La macchina.
    val shake = if (go in 0f..1.6f) 2.2f * wave(t, 12f) else 0f
    at(shake, 0f) {
        shape(Hue.TEAL) { go(-54f, belt + 2); line(-54f, -20f); quad(-54f, -40f, -34f, -40f); line(34f, -40f); quad(54f, -40f, 54f, -20f); line(54f, belt + 2); line(34f, belt + 2); line(34f, belt - 42); quad(0f, belt - 62, -34f, belt - 42); line(-34f, belt + 2); close() }
        for (i in 0..2) { val on = go > 0 && floor(t * 5).toInt() % 3 == i; disc(-24f + 24 * i, -12f, 8f, Hue.DEEP); disc(-24f + 24 * i, -12f, 6f, tints[i], if (on) 1f else 0.4f); if (on) glow(-24f + 24 * i, -12f, 20f, tints[i], 0.8f) }
        gear(0f, 20f, 15f, 8, speed * 240, Hue.MINT)
        box(-62f, -46f, 124f, 9f, Hue.DEEP)
        val pull = spring(part(t, 1.95f, 2.25f))
        at(42f, -44f, 1f, mix(-38f, 42f, pull)) { edge(0f, 0f, 0f, -36f, Hue.BARK, 5f); disc(0f, -38f, 8f, Hue.RUST) }
        if (go > 0) for (i in 0..3) ((t * 0.8f + i / 4f) % 1f).let { cloud(-44f - 26 * it, -62f - 96 * it, 0.25f + 0.5f * it, Hue.WHITE, 0.8f * (1 - it)) }
        box(-52f, -68f, 14f, 24f, Hue.DEEP)
    }
    val jump = part(t, 1.2f, 1.75f)
    val x = if (t < 1.2f) mix(-230f, -104f, part(t, 0.35f, 1.2f)) else mix(-104f, 4f, jump)
    val y = mix(belt, -46f, soft(jump)) - 62 * hump(jump)
    val act = when {
        t < 1.2f -> dash(t, 3.2f)
        jump < 1 -> Leap.copy(turn = 360 * soft(jump))
        go < 0.5f -> { val k = part(t, 1.95f, 2.25f); Act(rx = mix(0.5f, 2.5f, spring(k)), ry = mix(-1.25f, -0.6f, k), lx = -1.3f, ly = -0.3f, turn = 14 * k, smile = 0.6f, gx = 1f) }
        else -> blend(Act(rx = 2.1f, ry = -0.4f), Cheer.copy(lid = 1f), spring(part(go, 0.5f, 0.9f))).alive(t)
    }
    ed(x + shake, y, t, act, 24f)
    burst(0f, 20f, go * 0.9f, 150f, 26, tints)
}

// 20. Contagi: l'onda rossa avanza nella rete; la bolla di Ed la attraversa e la spegne.
private fun Pen.bubble(t: Float) {
    sky(Hue.PLUM, Hue.DEEP)
    val red = 420 * part(t, 0.1f, 3f)
    val heal = (t - 2.35f).coerceAtLeast(0f) * 300
    val step = 62f
    val (c0, c1) = floor(left / step).toInt() - 1 to (right / step).toInt() + 1
    val (r0, r1) = floor(top / step).toInt() - 1 to (bottom / step).toInt() + 1
    fun px(i: Int, j: Int) = i * step + 15 * (chance(i * 7 + j * 13 + 300, 1) - 0.5f) + (if (j % 2 == 0) 16 else -12)
    fun py(i: Int, j: Int) = j * step + 18 * (chance(i * 7 + j * 13 + 300, 2) - 0.5f)
    fun state(x: Float, y: Float): Int { val d = kotlin.math.hypot(x - 130, y + 120); val e = kotlin.math.hypot(x, y - 50); return if (e < heal) 2 else if (d < red * (0.85f + 0.3f * chance((x * 3).toInt(), 3))) 1 else 0 }
    val tint = listOf(Hue.GREY, Hue.RUST, Hue.MINT)
    for (i in c0..c1) for (j in r0..r1) {
        val (x, y) = px(i, j) to py(i, j)
        val s = state(x, y)
        for ((di, dj) in listOf(1 to 0, 0 to 1)) { val (x2, y2) = px(i + di, j + dj) to py(i + di, j + dj); val o = state(x2, y2); edge(x, y, x2, y2, if (o == s) tint[s] else Hue.GREY, if (s == 1 && o == 1) 3f else 2f, alpha = if (s == 0) 0.25f else 0.55f) }
        if (s == 1) glow(x, y, 24f + 4 * wave(t, 1.6f, i * 0.3f), Hue.RUST, 0.45f)
        disc(x, y, if (s == 1) 9f + 1.5f * wave(t, 1.6f, i * 0.3f) else 8f, tint[s], if (s == 0) 0.6f else 1f)
        if (s == 2) { edge(x - 3.5f, y, x + 3.5f, y, Hue.DEEP, 2.2f); edge(x, y - 3.5f, x, y + 3.5f, Hue.DEEP, 2.2f) }
        if (s == 1) for (q in 0..4) { val a = TAU * q / 5 + t; disc(x + 13 * sin(a), y + 13 * cos(a), 2f, Hue.RUST) }
    }
    if (heal > 0) ring(0f, 50f, heal, 7f * (1 - part(heal, 0f, 600f)) + 0.5f, Hue.WHITE, 0.8f * (1 - part(heal, 0f, 600f)))
    val h = Hops(t, 0.35f, 0.66f, 3)
    val x = h.along { listOf(-270f, -120f, 70f, 0f)[it] }
    val y = F - 100 * h.lift
    val sq = if (h.done) 0.06f * exp(-3 * (t - 2.33f)) * wave(t, 3f) else if (h.x < 0.1f || h.x > 0.95f) 0.1f else -0.03f
    glow(x, y - 48, 110f, Hue.MINT, 0.5f)
    oval(x, y - 50, 62f * (1 + sq), 62f * (1 - sq), Hue.ICE, 0.25f)
    ed(x, y - 6 + 2 * wave(t, 0.8f), t, (if (h.done) blend(Leap, Brave, spring(part(t, 2.5f, 2.9f))).alive(t) else Act(run = t * 2.6f, turn = 10f, smile = 1f)).copy(night = true), 26f)
    oval(x, y - 50, 62f * (1 + sq), 62f * (1 - sq), Hue.WHITE, 0.9f, 3f)
    shape(Hue.WHITE, 0.8f, 5f) { go(x - 47, y - 68); quad(x - 40, y - 92, x - 18, y - 99) }; disc(x + 36, y - 20, 4f, Hue.WHITE, 0.7f)
    for (i in 0..2) burst(listOf(-120f, 70f, 0f)[i], F, (t - 0.35f - 0.66f * (i + 1)) * 1.4f, 56f, 12, listOf(Hue.WHITE, Hue.MINT))
}

// 21. Soglie variabili: ogni porta si apre quando si accendono abbastanza luci.
private fun Pen.gates(t: Float) {
    sky(Hue.PEACH, Hue.DUSK)
    val need = listOf(1, 2, 3)
    val opens = listOf(0.95f, 1.7f, 2.45f)
    val gate = listOf(150f, 390f, 630f)
    val x = when { t < 0.3f -> -40f; t < 3.3f -> -40f + 820 * part(t, 0.3f, 3.3f).let { it * 0.75f + it * it * 0.25f }; else -> 780f }
    hills(40f, 50f, 300f, Hue.SAND, x * 0.25f); hills(72f, 30f, 200f, Hue.DUSK, x * 0.5f, 0.6f)
    for (i in 0..3) cloud(left + 40 + (i * 130f - x * 0.1f + 900) % (right - left + 100) - 40, -168f + 26 * (i % 3), 0.9f, alpha = 0.8f)
    ground(F, Hue.BROWN); ground(F + 12, Hue.BARK, 0.35f)
    at(-x - 4, 0f) {
        for (i in -6..32) box(i * 42f, F + 3, 24f, 5f, Hue.GOLD, 0.6f)
        // L'ultima soglia dà sulla luce.
        glow(800f, F - 60, 230f * part(t, 2.5f, 3.4f), Hue.WHITE, 0.95f)
        for (g in 0..2) {
            val gx = gate[g]
            val open = spring(part(t, opens[g], opens[g] + 0.3f))
            val tint = listOf(Hue.TEAL, Hue.BLUE, Hue.PLUM)[g]
            box(gx - 15, F - 128, 30f, 130f, Hue.DEEP)
            box(gx - 12, F - 118 - 104 * open, 24f, 120f, tint); for (b in 0..3) edge(gx - 12, F - 14 - 26 * b - 104 * open, gx + 12, F - 22 - 26 * b - 104 * open, Hue.GOLD, 5f)
            for (s in listOf(-1f, 1f)) { box(gx + s * 24 - 8, F - 136, 16f, 138f, Hue.BARK); box(gx + s * 24 - 5, F - 136, 4f, 138f, Hue.BROWN) }
            shape(Hue.BARK) { go(gx - 42, F - 130); line(gx - 32, F - 190); line(gx + 32, F - 190); line(gx + 42, F - 130); close() }
            for (q in 0 until need[g]) {
                val on = t > opens[g] - 0.16f * (need[g] - q)
                val qx = gx + (q - (need[g] - 1) / 2f) * 20
                if (on) glow(qx, F - 160, 22f, Hue.GOLD, 0.9f)
                disc(qx, F - 160, 7.5f, if (on) Hue.GOLD else Hue.DEEP); ring(qx, F - 160, 7.5f, 2f, Hue.SAND)
                val nx = gx + (q - (need[g] - 1) / 2f) * 44; val ny = F - 232 - 10 * (q % 2)
                edge(nx, ny, qx, F - 170, if (on) Hue.RUST else Hue.GREY, 3f); buddy(nx, ny, 13f, if (on) Hue.SUN else Hue.GREY, 0f, 0.6f, if (on) 1f else -0.2f)
            }
            burst(gx, F - 160, (t - opens[g]) * 1.6f, 60f, 12)
        }
        val end = part(t, 3.3f, 3.7f)
        for (k in 1..5) if (t in 0.5f..3.3f) edge(x - 34 - 15 * k, F - 30 - 9 * (k % 3), x - 22 - 15 * k, F - 30 - 9 * (k % 3), Hue.WHITE, 3f, alpha = 0.7f - 0.12f * k)
        for (k in 0..3) ((t * 2.6f + k / 4f) % 1f).let { if (t in 0.4f..3.3f) disc(x - 16 - 34 * it, F - 4 - 9 * it, 5f * (1 - it), Hue.SAND, 0.8f) }
        ed(x, F + 1, t, if (end <= 0) dash(t, 3.4f).copy(turn = 15f) else blend(dash(t, 3f), Brave, spring(end)).alive(t))
        burst(x, F, t - 3.35f, 90f, 18, listOf(Hue.WHITE, Hue.GOLD, Hue.RUST))
    }
}

// 22. Opinioni: una mongolfiera fatta a fumetto, in un cielo di voci che piano piano si somigliano.
private fun Pen.balloon(t: Float) {
    sky(Hue.BLUE, Hue.LILAC)
    val rise = soft(part(t, 0.5f, 3.2f)) * 420
    hills(96f + rise * 0.7f, 50f, 280f, Hue.SAGE, 20f); hills(118f + rise, 34f, 210f, Hue.LEAF, 90f)
    for (i in 0..7) { val y = -210f - 78 * i + rise * 1.1f; if (y < bottom + 40) cloud(listOf(-130f, 120f, -40f, 150f, 10f)[i % 5] + 10 * wave(t, 0.1f, i * 0.2f), y, 1f, alpha = 0.75f) }
    fun talk(x: Float, y: Float, s: Float, color: Long, sign: Int, alpha: Float = 1f) {
        shape(color, alpha) { go(x - 24 * s, y - 17 * s); quad(x, y - 26 * s, x + 24 * s, y - 17 * s); quad(x + 34 * s, y, x + 24 * s, y + 15 * s); quad(x + 10 * s, y + 20 * s, x - 3 * s, y + 19 * s); line(x - 15 * s, y + 32 * s); line(x - 14 * s, y + 18 * s); quad(x - 34 * s, y + 12 * s, x - 24 * s, y - 17 * s); close() }
        when (sign) {
            0 -> for (q in -1..1) disc(x + q * 11 * s, y - 1 * s, 3.3f * s, Hue.INK, 0.75f * alpha)
            1 -> { edge(x, y - 12 * s, x, y + 1 * s, Hue.INK, 4.5f * s, alpha = 0.75f * alpha); disc(x, y + 9 * s, 2.7f * s, Hue.INK, 0.75f * alpha) }
            2 -> heart(x, y - 1 * s, 9 * s, alpha)
            else -> { shape(Hue.INK, 0.75f * alpha, 4f * s) { go(x - 7 * s, y - 8 * s); quad(x + 1 * s, y - 17 * s, x + 7 * s, y - 8 * s); quad(x + 7 * s, y - 2 * s, x, y + 2 * s) }; disc(x, y + 10 * s, 2.7f * s, Hue.INK, 0.75f * alpha) }
        }
    }
    val agree = part(t, 2f, 3.4f)
    for (i in 0..11) {
        val x = (if (i % 2 == 0) -1 else 1) * (112f + 34 * chance(i, 90)) + 7 * wave(t, 0.3f, i * 0.17f)
        val y = (-190f + 62 * (i % 6) + 26 * chance(i, 91) - 320 + rise * 0.76f) + 5 * wave(t, 0.5f, i * 0.3f)
        val pop = spring(part(t, 0.4f + 0.1f * i, 0.8f + 0.1f * i))
        talk(x, y, 0.75f * pop, listOf(Hue.RUST, Hue.MINT, Hue.GOLD, Hue.LILAC)[i % 4], listOf(3, 1, 0)[i % 3])
        talk(x, y, 0.75f * pop, Hue.PEACH, 2, part(agree, i * 0.06f, 0.35f + i * 0.06f))
    }
    val sway = 7 * wave(t, 0.28f)
    at(sway, 8f - 26 * hump(part(t, 0.3f, 1.3f)) + 5 * wave(t, 0.45f), 1f, 3.5f * wave(t, 0.28f, 0.25f)) {
        val s = 2.9f
        for (q in listOf(-1f, 1f)) { edge(q * 54f, 4f, q * 24f, 76f, Hue.BARK, 2.5f); edge(q * 20f, 20f, q * 20f, 76f, Hue.BARK, 2f) }
        ed(0f, 93f, t, (if (t < 0.9f) Act(lx = -1.2f, ly = -0.9f, rx = 1.2f, ry = -0.9f, gy = -0.8f) else if (t < 3.2f) Act(lx = -0.95f, ly = -1.35f, rx = 1.5f, ry = -0.5f + 0.25f * wave(t, 1.5f), smile = 1f, gx = 0.7f) else blend(Act(lx = -0.95f, ly = -1.35f), Brave, spring(part(t, 3.2f, 3.6f)))).alive(t), 23f)
        at(0f, -56f) { talk(0f, 0f, s, Hue.WHITE, 2); shape(Hue.RUST, 0.9f, 7f) { go(-58f, 48f); quad(0f, 64f, 68f, 46f) } }
        shape(Hue.BROWN) { go(-29f, 78f); line(29f, 78f); line(24f, 116f); line(-24f, 116f); close() }
        for (q in 0..2) edge(-26f + q, 87f + 10 * q, 26f - q, 87f + 10 * q, Hue.GOLD, 2.2f, alpha = 0.7f); edge(-30f, 78f, 30f, 78f, Hue.BARK, 6f)
        if (t < 3.2f) { val f = 8 + 4 * wave(t, 6f); glow(0f, 8f, 20f, Hue.SUN, 0.9f); oval(0f, 9f - f / 2, 4.5f, f, Hue.GOLD) }
    }
}

// 23. Folle e piattaforme: la folla lo solleva, e tutti guardano dalla stessa parte.
private fun Pen.crowd(t: Float) {
    sky(Hue.NIGHT, Hue.PLUM)
    for (i in 0..4) { val a = 0.34f * wave(t, 0.22f, i * 0.23f); val x = -160f + 80 * i; val c = listOf(Hue.SUN, Hue.MINT, Hue.RUST, Hue.GOLD, Hue.MAUVE)[i]; shape(c, 0.17f) { go(x - 4, top - 10); line(x + 4, top - 10); line(x + 62 + 620 * a, bottom); line(x - 62 + 620 * a, bottom); close() } }
    // Lo schermo sul fondo mostra i messaggi che girano.
    box(-112f, -176f, 224f, 104f, Hue.BARK); box(-106f, -170f, 212f, 92f, Hue.DEEP)
    for (i in 0..4) { val bar = 12 + 52 * abs(wave(t, 0.7f, i * 0.16f)); box(-88f + 38 * i, -84f - bar, 24f, bar, listOf(Hue.SUN, Hue.MINT, Hue.GOLD, Hue.RUST, Hue.LILAC)[i], 0.85f) }
    val h = Hops(t, 0.4f, 0.58f, 5)
    val x = h.along { listOf(-250f, -128f, -10f, 112f, 62f, 0f)[it] }
    val heads = 84f
    val y = heads - 6 - h.lift * listOf(70f, 88f, 96f, 84f, 120f)[h.i]
    val beat = abs(wave(t, 1.15f))
    for (row in 0..3) {
        val s = 17f + 4 * row
        val gap = s * 2.25f
        val n = (((right - left) / 2 + 60) / gap).toInt()
        val base = heads + 20 + 40 * row
        for (i in -n..n) {
            val hx = i * gap + (if (row % 2 == 0) 0f else gap / 2)
            val hy = base - 11 * abs(wave(t, 1.15f, 0.07f * i + 0.13f * row))
            val near = (1 - abs(hx - x) / 70f).coerceIn(0f, 1f)
            val look = ((x - hx) / 120f).coerceIn(-1f, 1f)
            val up = row == 0 && near > 0.1f || (i * 3 + row * 5) % 4 == 0
            if (up) for (a in listOf(-1f, 1f)) { edge(hx + a * s * 0.85f, hy, hx + a * s * 1.05f, hy - s * (1.1f + 0.5f * near), Hue.MINT, 3.5f); disc(hx + a * s * 1.05f, hy - s * (1.1f + 0.5f * near), 4.5f, Hue.MINT) }
            if ((i * 7 + row * 3) % 5 == 0) { edge(hx, hy, hx + 4, hy - s * 1.9f, Hue.GREY, 4f); at(hx + 4, hy - s * 2.2f, 1f, 8 * wave(t, 0.6f, i * 0.2f)) { glow(0f, 0f, 20f, Hue.ICE, 0.5f); box(-7f, -10f, 14f, 20f, Hue.BARK); box(-5.2f, -8f, 10.4f, 16f, Hue.ICE) } }
            buddy(hx, hy, s, listOf(Hue.DUSK, Hue.MAUVE, Hue.LEAF, Hue.BLUE, Hue.GOLD)[((i + 40) * 3 + row * 2) % 5], look, -0.8f, 1f)
        }
        if (row == 0) {
            glow(x, y - 40, 80f, Hue.SUN, 0.5f)
            val lie = Act(lx = -1.4f, ly = -0.8f, rx = 1.4f, ry = -0.8f, air = true, smile = 1f, lid = 0.15f)
            ed(x, y, t, (if (h.done) blend(Act(squash = 0.15f), Cheer.copy(lid = 1f), spring(part(t, 3.3f, 3.7f))).alive(t).copy(squash = 0.04f * beat) else lie.copy(turn = if (h.i == 4) 360 * soft(h.x) else if (h.i % 2 == 0) -75f + 50 * h.x else 60f - 60 * h.x)).copy(night = true), 27f)
        }
    }
    confetti(t - 1.2f)
}

// 24. Reti nel tempo: di corsa sul quadrante, mentre i legami si accendono e si spengono a ogni ora.
private fun Pen.clockwork(t: Float) {
    sky(Hue.MIST, Hue.SAND)
    val turning = part(t, 0.5f, 3.2f)
    val turn = 420 * (turning - turning * turning * 0.35f) / 0.65f
    val r = 158f
    val cy = F + r - 8
    for (i in 0..2) at(listOf(-140f, 128f, -60f)[i], listOf(-110f, -140f, -176f)[i], 1f, (if (i % 2 == 0) 1 else -1) * (turn * 0.6f + t * 8)) { for (q in 0..9) at(0f, 0f, 1f, 36f * q) { box(-5f, -46f + 12 * i, 10f, 12f, Hue.GREY, 0.3f) }; ring(0f, 0f, 30f - 9 * i, 10f, Hue.GREY, 0.3f) }
    for (i in 0..3) cloud(-180 + 120f * i + t * 6, -80f + 24 * (i % 2), 0.8f, alpha = 0.7f)
    disc(0f, cy, r + 9, Hue.BARK); disc(0f, cy, r, Hue.WHITE); ring(0f, cy, r - 7, 2.5f, Hue.GOLD)
    val hour = floor(turn / 30).toInt()
    at(0f, cy, 1f, -turn) {
        for (i in 0..59) at(0f, 0f, 1f, 6f * i) { edge(0f, -r + 5, 0f, -r + 11, Hue.GREY, 1.5f) }
        fun hx(i: Int) = (r - 32) * sin(TAU * i / 12)
        fun hy(i: Int) = -(r - 32) * cos(TAU * i / 12)
        for (i in 0..11) for (d in listOf(1, 3, 5)) {
            val on = (i * 5 + d * 7 + hour) % 6 == 0
            if (on) edge(hx(i), hy(i), hx((i + d) % 12), hy((i + d) % 12), listOf(Hue.SUN, Hue.TEAL, Hue.RUST)[(i + d) % 3], 4.5f, fast(part(turn % 30, 0f, 12f))) else dots(hx(i), hy(i), hx((i + d) % 12), hy((i + d) % 12), Hue.GREY, 1.1f, 13f, 0.28f)
        }
        for (i in 0..11) node(hx(i), hy(i), if (i % 3 == 0) 13f else 9.5f, if (i == hour % 12) Hue.GOLD else Hue.ICE)
    }
    edge(0f, cy, 0f, cy - r + 48, Hue.RUST, 7f); edge(0f, cy, 74 * sin(turn / 260), cy - 74 * cos(turn / 260), Hue.DEEP, 9f); disc(0f, cy, 12f, Hue.DEEP); disc(0f, cy, 5f, Hue.GOLD)
    val come = part(t, 0.3f, 0.7f)
    val stop = part(t, 3.2f, 3.65f)
    val trail = part(t, 0.8f, 1.2f) * (1 - stop)
    for (k in 1..4) edge(-34f - 14 * k, F - 34 - 8 * (k % 3), -22f - 14 * k, F - 34 - 8 * (k % 3), Hue.WHITE, 3.2f, alpha = trail * (0.9f - 0.15f * k))
    ed(0f, mix(-300f, F - 16, come * come) - 40 * hump(stop), t, if (come < 1) Leap else if (stop <= 0) dash(t, 3.4f).copy(turn = 13f) else if (stop < 1) Leap else Brave.alive(t))
    burst(0f, F - 16, t - 3.65f, 100f, 20, listOf(Hue.GOLD, Hue.RUST, Hue.TEAL))
    // Dodici rintocchi: onde di suono.
    if (t > 3.2f) for (i in 0..1) ((t - 3.2f) / 1.4f - i * 0.5f).let { if (it in 0f..1f) ring(0f, cy, r + 20 + 120 * it, 4f * (1 - it), Hue.GOLD, 0.8f * (1 - it)) }
}

// 25. Comunità nel tempo: nastri di aurora che si uniscono e si dividono, e Ed che ci scivola sopra.
private fun Pen.aurora(t: Float) {
    sky(0xFF0E1F2B, 0xFF3B3A5A)
    starry(t, 70, t * 30)
    hills(190f, 60f, 260f, 0xFF12303A, t * 60); hills(222f, 36f, 180f, Hue.NIGHT, t * 120)
    val run = t * 250
    /** 0 quando i gruppi sono separati, 1 quando sono uniti. */
    fun together(w: Float) = soft((0.5f - 0.75f * cosine(w / 900f)).coerceIn(0f, 1f))
    fun mid(w: Float) = 56f + 30 * wave(w / 760f) + 9 * wave(w / 310f, 1f, 0.3f)
    fun lane(k: Int, w: Float): Float { val m = together(w); return mid(w) + mix(listOf(-76f, 4f, 78f)[k], listOf(-13f, 3f, 19f)[k], if (k == 2) soft((m * 1.6f - 0.6f).coerceIn(0f, 1f)) else m) }
    val tint = listOf(Hue.MINT, Hue.LEAF, Hue.MAUVE)
    for (k in 2 downTo 0) {
        for (v in 0..2) shape(tint[k], 0.16f) { var x = left - 20; go(x, lane(k, x + run)); while (x < right + 30) { line(x, lane(k, x + run)); x += 9 }; x = right + 30; while (x > left - 30) { line(x, lane(k, x + run) - (30 + 34 * v) * (0.75f + 0.25f * wave((x + run) / 95f, 1f, 0.2f * k + t * 0.15f))); x -= 9 }; close() }
        shape(tint[k], 1f, 15f) { var x = left - 30; go(x, lane(k, x + run)); while (x < right + 30) { x += 9; line(x, lane(k, x + run)) } }
        shape(Hue.WHITE, 0.55f, 2.5f) { var x = left - 30; go(x, lane(k, x + run) - 4); while (x < right + 30) { x += 9; line(x, lane(k, x + run) - 4) } }
    }
    for (i in 0..13) { val w = right - left + 100; val u = (chance(i, 95) * w + 9000 - run * 1f) % w; val x = left - 50 + u; node(x, lane(i % 3, x + run), 8f, Hue.WHITE, tint[i % 3]) }
    val come = fast(part(t, 0.3f, 1.1f))
    val x = mix(-260f, 0f, come)
    // Un salto da un nastro all'altro, e ritorno.
    val j1 = part(t, 1.35f, 2f); val j2 = part(t, 2.45f, 3.1f)
    val at = mix(mix(lane(0, x + run), lane(1, x + run), soft(j1)), lane(0, x + run), soft(j2)) - 9
    val slope = (lane(0, x + run + 14) - lane(0, x + run - 14)) * 1.5f
    val ride = Act(lx = -1.5f, ly = -0.3f, rx = 1.5f, ry = 0f, turn = slope + 7, smile = 1f, gx = 0.9f, night = true, squash = 0.05f)
    val jump = if (j1 > 0 && j1 < 1) j1 else if (j2 > 0 && j2 < 1) j2 else 0f
    for (k in 1..7) disc(x - 13f * k, at - 2 + 5 * wave(t, 2f, k * 0.2f) - 60 * hump(jump) * (1 - k / 8f), 5f - 0.6f * k, Hue.WHITE, 0.7f - 0.08f * k)
    glow(x, at - 44 - 70 * hump(jump), 72f, Hue.SUN, 0.45f)
    ed(x, at - 72 * hump(jump), t, if (jump > 0) Leap.copy(turn = 360 * soft(jump), night = true) else if (t > 3.1f) blend(ride, Brave.copy(turn = slope * 0.6f, night = true), spring(part(t, 3.2f, 3.6f))).alive(t) else ride)
}

// 26. Reti a strati: tre piani sospesi, e si sale saltando dall'uno all'altro.
private fun Pen.storeys(t: Float) {
    sky(Hue.DEEP, 0xFF6B5A7A)
    starry(t, 40)
    val gap = 118f
    val h = Hops(t, 0.75f, 0.85f, 3)
    val climb = h.along { it.toFloat() }
    val tint = listOf(Hue.BLUE, Hue.LEAF, Hue.DUSK, Hue.GOLD)
    val spots = listOf(-96f to -14f, -34f to 14f, 20f to -20f, 88f to 2f, 44f to 22f, -66f to 26f)
    val links = listOf(listOf(0 to 1, 1 to 2, 2 to 3), listOf(0 to 2, 1 to 4, 3 to 4, 4 to 5), listOf(0 to 5, 1 to 3, 2 to 4, 1 to 5), listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 0))
    at(0f, climb * gap) {
        for (l in 0..3) {
            val sy = F - gap * l + 5 * wave(t, 0.35f, l * 0.2f)
            val here = t - 0.75f - 0.85f * l
            val dip = if (here > 0) 12 * exp(-4 * here) * wave(here, 2.2f, 0.25f) else 0f
            if (l > 0) for ((i, s) in spots.withIndex()) dots(s.first, sy + s.second, s.first, sy + gap + s.second, Hue.WHITE, 1.5f, 10f, 0.5f, -t * 1.6f + i * 0.2f)
            at(0f, sy + dip) {
                for (d in listOf(9f, 0f)) shape(if (d > 0) Hue.NIGHT else tint[l], if (d > 0) 0.5f else 0.82f) { go(-150f, 44f + d); line(-92f, -44f + d); line(152f, -44f + d); line(94f, 44f + d); close() }
                shape(Hue.WHITE, 0.6f, 2f) { go(-150f, 44f); line(-92f, -44f); line(152f, -44f); line(94f, 44f); close() }
                for ((q, e) in links[l].withIndex()) { val (a, b) = spots[e.first] to spots[e.second]; edge(a.first, a.second, b.first, b.second, Hue.WHITE, 4f, fast(part(here, 0.05f + 0.07f * q, 0.35f + 0.07f * q)).coerceAtLeast(if (l == 0) 1f else 0f)) }
                for ((i, s) in spots.withIndex()) { oval(s.first, s.second + 3, 11f, 7f, Hue.NIGHT, 0.5f); oval(s.first, s.second, 11f, 7.5f, if (here > 0.05f * i) Hue.WHITE else Hue.DEEP); oval(s.first, s.second, 11f, 7.5f, Hue.TEAL, 1f, 2f) }
                if (here in 0f..0.9f) oval(0f, 2f, 110 * here / 0.9f, 32 * here / 0.9f, Hue.WHITE, 1 - here / 0.9f, 4f)
            }
        }
        val y = F - gap * climb - 74 * h.lift + 4
        for (k in 1..4) if (h.flying) edge(-10f + 7 * k - 8, y + 14 * (1 - h.x), -10f + 7 * k - 8, y + 34 * (1 - h.x) + 4, Hue.WHITE, 2.5f, alpha = 0.6f * (1 - h.x))
        glow(0f, y - 44, 70f, Hue.SUN, 0.4f)
        val drop = part(t, 0.35f, 0.75f)
        ed(0f, if (drop < 1) mix(-330f, y, drop * drop) else y, t, if (drop < 1) Leap.copy(night = true) else pose(h, t, Cheer.copy(lid = 1f, night = true), 3.3f).let { if (h.flying) it.copy(turn = 360 * soft(h.x)) else it })
        burst(0f, F - gap * 3, t - 3.3f, 100f, 20)
    }
}

// 27. Ipergrafi: un lazo solo prende più nodi in una volta.
private fun Pen.lasso(t: Float) {
    sky(Hue.PEACH, Hue.DUSK)
    disc(-44f, 30f, 62f, Hue.GOLD, 0.9f); glow(-44f, 30f, 140f, Hue.WHITE, 0.5f)
    shape(0xFFB87558) { go(left - 40, 84f); line(left - 40, 34f); line(-170f, 30f); line(-158f, -14f); line(-112f, -16f); line(-100f, 40f); line(-52f, 64f); line(34f, 68f); line(44f, 22f); line(96f, 20f); line(108f, 58f); line(150f, 62f); line(right + 40, 44f); line(right + 40, 100f); close() }
    ground(74f, Hue.SAND); ground(F + 40, Hue.DUSK, 0.35f)
    for ((x, s) in listOf(-150f to 1f, 168f to 0.8f)) { shape(Hue.LEAF, 1f, 12 * s) { go(x, 92f); line(x, 92f - 56 * s) }; shape(Hue.LEAF, 1f, 8 * s) { go(x, 92f - 20 * s); quad(x + 18 * s, 92f - 20 * s, x + 18 * s, 92f - 42 * s); go(x, 92f - 12 * s); quad(x - 17 * s, 92f - 12 * s, x - 17 * s, 92f - 32 * s) } }
    val throwing = part(t, 1.55f, 2.05f)
    val pull = soft(part(t, 2.35f, 3.1f))
    val caught = t > 2.05f
    val c = mix(112f, 74f, pull)
    val spots = listOf(-34f to 2f, -6f to -30f, 26f to -4f, 2f to 20f, 36f to -36f).map { (x, y) -> c + x * (1 - 0.28f * pull) to F - 10 + y * (1 - 0.2f * pull) }
    val come = part(t, 0.25f, 0.8f)
    val ex = mix(-240f, -72f, come) - 10 * hump(part(t, 2.35f, 3.1f))
    val (hx, hy) = ex + 29 to F - 82
    val spin = t * 2.6f
    // Il cappio: prima gira sopra la testa, poi vola e si allarga attorno al gruppo.
    val (lx, ly) = mix(hx + 8, c, soft(throwing)) to mix(hy - 26, F - 20, soft(throwing)) - 70 * hump(throwing)
    val rx = mix(36f, mix(66f, 50f, pull), throwing); val ry = mix(11f, mix(50f, 40f, pull), throwing)
    if (caught) { oval(c + 2, F - 19, rx, ry, Hue.MINT, 0.55f * part(t, 2.05f, 2.4f)) }
    for ((i, s) in spots.withIndex()) { val hop = if (pull >= 1) 11 * abs(wave(t, 1.2f, i * 0.2f)) else if (caught && t < 2.5f) 9 * hump(part(t, 2.05f, 2.35f)) else 3 * abs(wave(t, 1.4f, i * 0.3f)); shade(s.first, s.second + 13, 13f, 0.13f); buddy(s.first, s.second - hop, 14f, listOf(Hue.RUST, Hue.TEAL, Hue.BLUE, Hue.LEAF, Hue.MAUVE)[i], -1f, -0.1f, if (caught) 1f else 0.1f, if (i == 1) Hue.WHITE else Hue.INK) }
    if (come >= 1) {
        shape(Hue.BROWN, 1f, 4.5f) { go(hx, hy); val (ax, ay) = lx - rx * (if (throwing > 0) 1f else cosine(spin)) to ly + (if (throwing > 0) 0f else ry * wave(spin)); quad((hx + ax) / 2, (hy + ay) / 2 + (if (pull > 0 && pull < 1) 0f else 18f) * throwing, ax, ay) }
        oval(lx, ly, rx, ry, Hue.BROWN, 1f, 4.5f); for (q in 0..11) { val a = TAU * q / 12 + spin * TAU; disc(lx + rx * cos(a), ly + ry * sin(a), 2f, Hue.GOLD) }
    }
    for (i in 0..5) burst(c, F - 20, (t - 2.05f) * 1.2f - i * 0.3f, 76f - 10 * i, 12, listOf(Hue.GOLD, Hue.WHITE, Hue.MINT))
    shade(ex, F + 2, 28f)
    val act = when {
        come < 1 -> dash(t, 3f)
        throwing <= 0 -> Act(rx = 1.1f + 0.14f * cosine(spin), ry = -1.35f + 0.1f * wave(spin), lx = -1.4f, ly = 0.3f, smile = 0.9f, gx = 0.9f, gy = -0.4f, turn = -4f)
        pull <= 0 -> Act(rx = 1.15f, ry = -1.3f, lx = -1.4f, ly = -0.2f, turn = 10f, gx = 1f)
        pull < 1 -> Act(rx = 1.15f, ry = -1.3f, lx = 0.7f, ly = -0.9f, turn = -18 * hump(pull), smile = 0f, lid = 0.6f, gx = 1f, squash = 0.05f)
        else -> Act(rx = 1.15f, ry = -1.3f, lx = -1.35f, ly = -0.9f, smile = 1f, gx = 0.4f).alive(t).copy(ry = -1.3f)
    }
    ed(ex, F + 1, t, act.copy(hat = true), 29f)
}

// 28. Facce e buchi: le facce si riempiono una a una, e Ed si tuffa nel vuoto che resta in mezzo.
private fun Pen.throughTheHole(t: Float) {
    sky(Hue.NIGHT, Hue.PLUM)
    starry(t, 60)
    val cy = 30f
    val n = 10
    val hole = 82f
    val spin = 0.1f * t
    val dive = part(t, 2f, 2.75f)
    val beams = part(t, 2.5f, 3.3f)
    for (i in 0..11) { val a = TAU * i / 12 - 0.12f * t; shape(if (i % 2 == 0) Hue.GOLD else Hue.SUN, 0.2f * beams) { go(0f, cy); line(900 * sin(a - 0.09f), cy + 900 * cos(a - 0.09f)); line(900 * sin(a + 0.09f), cy + 900 * cos(a + 0.09f)); close() } }
    glow(0f, cy, hole * 1.5f + 60 * beams, Hue.GOLD, 0.35f + 0.6f * beams)
    fun p(ringNo: Int, i: Int): Pair<Float, Float> { val a = TAU * (i + 0.5f * ringNo) / n + spin; val r = listOf(hole, 134f, 190f)[ringNo] + 4 * wave(t, 0.4f, i * 0.2f + ringNo * 0.3f); return r * sin(a) to cy - r * cos(a) }
    val tints = listOf(Hue.TEAL, Hue.MINT, Hue.RUST, Hue.GOLD, Hue.BLUE, Hue.MAUVE)
    for (layer in 0..1) for (i in 0 until n) for (kind in 0..1) {
        val a = if (kind == 0) p(layer, i) else p(layer, (i + 1) % n)
        val b = if (kind == 0) p(layer, (i + 1) % n) else p(layer + 1, (i + 1 - layer * 0) % n)
        val c = p(layer + 1, i)
        val k = part(t, 0.25f + 0.075f * ((i * 2 + kind + layer * 7) % (2 * n)), 0.6f + 0.075f * ((i * 2 + kind + layer * 7) % (2 * n)))
        val (mx, my) = (a.first + b.first + c.first) / 3 to (a.second + b.second + c.second) / 3
        val s = spring(k)
        if (s > 0) shape(tints[(i * 2 + kind + layer * 3) % 6], 0.9f - 0.25f * layer) { go(mix(mx, a.first, s), mix(my, a.second, s)); line(mix(mx, b.first, s), mix(my, b.second, s)); line(mix(mx, c.first, s), mix(my, c.second, s)); close() }
        for ((u, v) in listOf(a to b, b to c, c to a)) edge(u.first, u.second, v.first, v.second, Hue.WHITE, 2.2f, alpha = 0.55f)
    }
    for (layer in 0..2) for (i in 0 until n) p(layer, i).let { node(it.first, it.second, if (layer == 0) 7.5f else 6f, Hue.WHITE, Hue.TEAL) }
    ring(0f, cy, hole + 10 * hump(part(t, 2.7f, 3.1f)), 3f + 5 * hump(part(t, 2.7f, 3.1f)), Hue.GOLD, beams)
    // Il salto: da fuori, grande e vicino, fin dentro il buco; poi ne esce trionfante.
    val out = part(t, 2.75f, 3.45f)
    if (t < 2f) { val k = part(t, 0.4f, 1.1f); ed(mix(-240f, -92f, k), 232f - 16 * hump(part(t, 1.1f, 1.4f)), t, if (k < 1) dash(t, 3f).copy(night = true) else Act(squash = 0.24f * part(t, 1.6f, 2f), gy = -1f, lx = -1.4f, ly = 0.2f + 0.6f * part(t, 1.6f, 2f), rx = 1.4f, ry = 0.2f + 0.6f * part(t, 1.6f, 2f), night = true), 34f) }
    else if (out <= 0) ed(mix(-92f, 0f, dive), mix(232f, cy + 10, dive) - 90 * hump(dive), t, Leap.copy(turn = 720 * soft(dive), night = true), mix(34f, 3f, dive * dive))
    else ed(0f, cy + 48 - 26 * hump(out), t, (if (out < 1) Leap.copy(turn = -360 * soft(out)) else Cheer.copy(lid = 1f).alive(t)).copy(night = false), mix(3f, 31f, spring(out)))
    burst(0f, cy, t - 2.75f, 190f, 34, listOf(Hue.WHITE, Hue.GOLD, Hue.SUN, Hue.MINT))
    confetti(t - 3f)
}
