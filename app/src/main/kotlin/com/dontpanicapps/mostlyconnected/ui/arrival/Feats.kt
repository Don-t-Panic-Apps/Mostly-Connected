package com.dontpanicapps.mostlyconnected.ui.arrival

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** Le imprese fuori dal viaggio: la serie infinita e la sfida del giorno, vinte o perse. */
sealed interface Feat {
    /** Ogni [STEP] livelli di fila. */
    data class Streak(val run: Int) : Feat
    data class StreakOver(val run: Int) : Feat
    data class DailyWon(val day: Int, val points: Int) : Feat
    data class DailyLost(val day: Int) : Feat

    /** Le vittorie cambiano scena ogni volta, le sconfitte a giorni alterni. */
    val scene: Int
        get() = when (this) {
            is Streak -> 101 + (run / STEP - 1).coerceAtLeast(0) % 4
            is StreakOver -> 105
            is DailyWon -> 111 + day % 3
            is DailyLost -> 114 + day % 2
        }
    val won get() = this is Streak || this is DailyWon

    companion object {
        const val STEP = 5
        /** Una serie più corta finisce senza cerimonie. */
        const val WORTH_A_FALL = 3
    }
}

internal val FeatScenes = (101..105) + (111..115)
internal val NightFeats = setOf(102, 104, 115)

private const val F = 95f
private const val TAU = 2 * PI.toFloat()

internal fun Pen.feat(scene: Int, t: Float) = when (scene) {
    101 -> boltRide(t)
    102 -> rocket(t)
    103 -> cannon(t)
    104 -> infinity(t)
    105 -> safetyNet(t)
    111 -> liftTheSun(t)
    112 -> finishLine(t)
    113 -> summit(t)
    114 -> umbrella(t)
    else -> campfire(t)
}

// Cinque di fila: in groppa a un fulmine, dalla tempesta fin sopra le nuvole.
private fun Pen.boltRide(t: Float) {
    val k = part(t, 0.5f, 3f)
    val up = 1150 * soft(k)
    sky(Hue.PEACH, Hue.DUSK)
    val dark = 1 - part(up, 620f, 1000f)
    box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.PLUM, 0.96f * dark)
    glow(0f, 20f, 240f, Hue.GOLD, 0.7f * (1 - dark))
    if (dark > 0) for (i in 0..40) { val w = right - left; val h = bottom - top + 40; val y = top + ((chance(i, 21) * h + t * 500 + up) % h); val x = left + chance(i, 20) * w; edge(x, y, x - 2, y + 16, Hue.MIST, 1.5f, alpha = 0.35f * dark) }
    for (i in 0..13) { val y = 210f - 92 * i + up; if (y > top - 60 && y < bottom + 60) cloud(listOf(-130f, 120f, -50f, 150f, 30f)[i % 5] + 10 * wave(t, 0.1f, i * 0.2f), y, 1.5f, if (i < 8) 0xFF5C5068 else Hue.WHITE, 0.95f) }
    // Cinque nodi lungo la salita: si accendono e si legano al passaggio.
    for (i in 0..4) {
        val (nx, ny) = (if (i % 2 == 0) -46f else 46f) to F - 60 - 205f * (i + 0.6f) + up
        val (mx, my) = (if (i % 2 == 0) 46f else -46f) to ny - 205f
        val hit = ny > F - 50
        if (i < 4) { if (hit) edge(nx, ny, mx, my, Hue.GOLD, 5f, part(ny, F - 50, F + 155)) else dots(nx, ny, mx, my, Hue.MIST, 1.6f, 10f, 0.5f) }
        node(nx, ny, 17f, if (hit) Hue.GOLD else 0xFF5C5068, if (hit) Hue.WHITE else Hue.MIST)
        val since = part(ny, F - 50, F + 190); burst(nx, ny, since, 70f, 14, listOf(Hue.WHITE, Hue.GOLD, Hue.SUN))
    }
    val lie = 10 * wave(t, 1.3f) * (1 - part(t, 2.8f, 3.1f))
    val land = part(t, 3f, 3.5f)
    at(lie, 190 * (if (t < 0.6f) 1 - part(t, 0.3f, 0.6f) else 0f) + 330 * land * land, 1f, lie * 0.5f) {
        for (w in 3 downTo 0) shape(listOf(Hue.WHITE, Hue.GOLD, Hue.SUN, Hue.GOLD)[w], if (w == 3) 0.3f else 1f, if (w == 0) 0f else 7f * w) { go(6f, F - 22); line(-26f, F + 42); line(-2f, F + 40); line(-22f, F + 104); line(8f, F + 92); line(-8f, F + 230); line(40f, F + 74); line(14f, F + 78); line(34f, F + 20); line(12f, F + 22); close() }
    }
    if (land > 0) for (i in 0..2) cloud(-58f + 58 * i, F + 30 + 260 * (1 - fast(land)) - 6 * (i % 2), 1.9f, Hue.WHITE, 1f)
    val ride = Act(lx = -1.3f, ly = -0.9f + 0.15f * wave(t, 2f), rx = 1.35f, ry = -1.1f + 0.15f * wave(t, 2.3f), smile = 1f, gy = -0.7f, gx = 0.1f, air = true, turn = lie, night = dark > 0.5f)
    ed(lie, F - 8 - 40 * hump(land) + 6 * land, t, if (t < 3f) ride else if (land < 1) Leap.copy(turn = 360 * soft(land)) else Cheer.copy(lid = 1f).alive(t))
    burst(0f, F, t - 3.45f, 110f, 22)
    confetti(t - 3.3f)
}

// Dieci di fila: il razzo parte, e la Terra resta sotto.
private fun Pen.rocket(t: Float) {
    val k = part(t, 1.05f, 3.3f)
    val up = 1500 * k * k * (1.6f - 0.6f * k)
    sky(Hue.NIGHT, Hue.DEEP)
    val day = 1 - part(up, 60f, 700f)
    box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.BLUE, 0.85f * day)
    val w = right - left; val h = bottom - top + 60
    val fast = part(up, 300f, 900f) * (1 - part(t, 3f, 3.5f))
    for (i in 0..54) { val x = left + chance(i, 1) * w; val y = top + (chance(i, 2) * h + up * 0.6f * (0.5f + chance(i, 3)) + t * 6) % h; edge(x, y, x, y + 1 + 46 * fast, Hue.WHITE, 1f + 1.4f * chance(i, 4), alpha = (1 - day) * (0.4f + 0.5f * chance(i, 5))) }
    hills(60f + up * 0.7f, 40f, 260f, Hue.LEAF, 30f); box(left - 40, F + 40 + up, w + 80, 400f, Hue.BARK)
    // Un pianeta fatto a rete, che sale a salutare.
    val py = -130f - 640 * (1 - soft(part(t, 1.9f, 3.4f)))
    at(112f, py, 1f, 8 * t) { glow(0f, 0f, 84f, Hue.MINT, 0.4f); disc(0f, 0f, 46f, Hue.LEAF); for (i in 0..6) { val (a, b) = TAU * i / 7 to TAU * (i + 2) / 7; edge(34 * sin(a), 34 * cos(a), 34 * sin(b), 34 * cos(b), Hue.WHITE, 2f, alpha = 0.6f); node(34 * sin(a), 34 * cos(a), 6f, Hue.GOLD, Hue.WHITE) } }
    oval(112f, py, 74f, 15f, Hue.GOLD, 0.9f, 4f)
    val shake = if (t in 0.7f..2.2f) 2f * wave(t, 13f) else 0f
    val sway = 7 * wave(t, 0.3f) * part(t, 2.2f, 3.2f)
    for (i in 0..11) { val q = (t * 1.6f + i / 12f) % 1f; if (t > 0.7f) cloud((i % 5 - 2) * 34f * (0.4f + q) * (1 + day), F + 54 + 120 * q * (1 - 0.6f * day) + up * 0.05f * day, (0.3f + 1.1f * q) * (0.45f + 0.55f * day), if (i % 2 == 0) Hue.WHITE else Hue.PEACH, 0.85f * (1 - q)) }
    at(shake + sway, 6f, 1f, sway * 0.9f) {
        if (t > 0.85f) { val f = 46 + 12 * wave(t, 9f) + 30 * fast; for ((c, s) in listOf(Hue.RUST to 1f, Hue.SUN to 0.72f, Hue.WHITE to 0.4f)) shape(c) { go(-20 * s, F + 34); quad(-26 * s, F + 50, 0f, F + 42 + f * (0.5f + s)); quad(26 * s, F + 50, 20 * s, F + 34); close() } }
        for (s in listOf(-1f, 1f)) shape(Hue.RUST) { go(s * 24, F - 12); quad(s * 54, F + 4, s * 50, F + 44); line(s * 22, F + 26); close() }
        shape(Hue.WHITE) { go(-22f, F + 36); quad(-38f, F - 24, -22f, F - 60); line(22f, F - 60); quad(38f, F - 24, 22f, F + 36); close() }
        shape(Hue.TEAL) { go(-30f, F - 16); line(30f, F - 16); line(30f, F - 4); line(-30f, F - 4); close() }
        for ((i, n) in listOf(-9f to F + 12, 10f to F + 6, 0f to F + 24).withIndex()) { val o = listOf(10f to F + 6, 0f to F + 24, -9f to F + 12)[i]; edge(n.first, n.second, o.first, o.second, Hue.TEAL, 2.2f); disc(n.first, n.second, 4.5f, Hue.RUST) }
        disc(0f, F - 35, 12f, Hue.TEAL); disc(0f, F - 35, 8.5f, Hue.ICE)
        oval(0f, F - 60, 24f, 7f, Hue.RUST)
        val act = if (t < 0.7f) Act(rx = 1.2f, ry = -0.9f, smile = 0.8f) else if (t < 3.3f) Act(lx = -1.35f, ly = -0.2f - 1.1f * k, rx = 1.4f, ry = -0.3f - 1f * k, squash = 0.2f * (1 - k) * part(t, 0.9f, 1.2f), smile = 1f, gy = -0.8f, gx = 0.2f, night = day < 0.5f) else blend(Act(lx = -1.35f, ly = -1.3f, ry = -1.3f, night = true), Brave.copy(night = true), spring(part(t, 3.3f, 3.7f))).alive(t)
        ed(0f, F - 60, t, act, 25f)
    }
}

// Quindici di fila: un colpo di cannone attraverso i cerchi.
private fun Pen.cannon(t: Float) {
    sky(Hue.PEACH, Hue.SAND)
    // Il tendone.
    val w = maxOf(abs(left), right) + 40
    for (i in -9..8) { val a = i * 44f; shape(if (i % 2 == 0) Hue.RUST else Hue.WHITE, 0.55f) { go(0f, -330f); line(a * w / 190, -60f); quad((a + 22) * w / 190, -34f, (a + 44) * w / 190, -60f); close() } }
    ground(F + 6, Hue.BROWN); oval(0f, F + 34, 230f, 44f, Hue.GOLD, 0.35f)
    for (i in -7..7) for (r in 0..1) { val x = i * 46f + 23 * r; if (x > left - 20 && x < right + 20) buddy(x, 30f + 32 * r - (if (t > 2.9f) 10 * abs(wave(t, 1.3f, i * 0.17f)) else 2 * abs(wave(t, 0.7f, i * 0.2f))), 14f, listOf(Hue.MINT, Hue.BLUE, Hue.LEAF, Hue.MAUVE, Hue.DUSK)[(i * 2 + r + 20) % 5], ((if (t < 1.25f) -120f else 60 * sin(t)) - x).coerceIn(-120f, 120f) / 120, -0.5f, if (t > 1.25f) 1f else 0.2f) }
    box(left - 40, 78f, right - left + 80, 24f, Hue.RUST); for (i in -8..8) disc(i * 40f, 90f, 5f, Hue.GOLD)
    val fire = 1.25f
    val fly = part(t, fire, 2.6f)
    fun fx(p: Float) = mix(-118f, 76f, p)
    fun fy(p: Float) = mix(F - 34, F - 12, p) - 560 * p * (1 - p) * 0.42f
    val rings = listOf(0.25f, 0.5f, 0.75f)
    for ((i, p) in rings.withIndex()) { val hit = fly > p; val (x, y) = fx(p) to fy(p) - 26; if (hit) glow(x, y, 70f, Hue.SUN, 0.5f); oval(x - 3, y, 17f, 44f, if (hit) Hue.GOLD else Hue.RUST, 1f, 7f); edge(x, y + 44, x, F + 10, Hue.BARK, 2.5f, alpha = 0.35f); for (q in 0..5) { val a = TAU * q / 6 + t * 2; disc(x - 3 + 17 * cos(a), y + 44 * sin(a), 4.5f, if (hit) Hue.WHITE else Hue.GOLD) }; burst(x, y, (fly - p) * 3, 62f, 12) }
    val j = part(t, 2.6f, 3.3f)
    // Il tappeto elastico.
    val dip = if (t > 2.6f) 20 * exp(-5 * (t - 2.6f)) * cosine(t - 2.6f, 2.4f) else 0f
    for (x in listOf(36f, 116f)) edge(x, F - 6, x, F + 22, Hue.BARK, 5f); shape(Hue.TEAL, 1f, 6f) { go(34f, F - 6); quad(76f, F - 6 + 2 * dip, 118f, F - 6) }
    val act = if (fly <= 0) Act(gx = 1f, lid = 0.9f, smile = 0.4f) else if (j < 1) Leap.copy(turn = 720 * (fly + j) * 0.75f) else Cheer.copy(lid = 1f).alive(t)
    val x = if (fly <= 0) -118f else if (j <= 0) fx(fly) else mix(76f, 0f, soft(j))
    val y = if (fly <= 0) F - 34 else if (j <= 0) fy(fly) else mix(F - 12, F + 30, j) - 110 * hump(j)
    if (fly in 0.01f..0.99f) for (q in 1..6) { val pp = (fly - q * 0.035f).coerceAtLeast(0f); disc(fx(pp), fy(pp) - 30, 12f - 1.5f * q, Hue.WHITE, 0.6f - 0.08f * q) }
    val kick = if (t > fire) 15 * exp(-6 * (t - fire)) else 0f
    val back = -300 * part(t, 2f, 2.7f)
    if (fly > 0) ed(x, y, t, act, 26f)
    at(-136f - kick + back, F - 24, 1f, -38f) {
        if (fly <= 0) at(54f - 10 * part(t, 0.9f, 1.2f), 2f, 1f, 38f) { ed(0f, 36f, t, act, 24f) }
        box(-34f, -25f, 86f, 50f, Hue.DEEP); box(44f, -29f, 12f, 58f, Hue.TEAL); disc(-34f, 0f, 25f, Hue.DEEP); for (q in 0..1) box(-12f + 28 * q, -25f, 6f, 50f, Hue.GOLD)
    }
    disc(-142f - kick + back, F + 8, 25f, Hue.BARK); ring(-142f - kick + back, F + 8, 19f, 5f, Hue.GOLD); disc(-142f - kick + back, F + 8, 6f, Hue.GOLD)
    if (t in 0.5f..fire) burst(-182f, F - 20, (t * 4) % 1f, 18f, 7, listOf(Hue.GOLD, Hue.RUST))
    for (i in 0..6) { val q = part(t, fire, fire + 0.9f); if (q > 0 && q < 1) cloud(-84f + 46 * q * (i % 3) + 10 * i, F - 70 - 30 * q * (i % 4), 0.4f + 0.8f * q, Hue.WHITE, 0.9f * (1 - q)) }
    confetti(t - 2.9f)
}

// Venti di fila: un giro che non finisce mai.
private fun Pen.infinity(t: Float) {
    sky(Hue.NIGHT, Hue.PLUM)
    starry(t, 64)
    val cy = 26f
    fun px(a: Float) = 148 * sin(a)
    fun py(a: Float) = cy + 92 * sin(a) * cos(a)
    val run = part(t, 0.35f, 3.1f)
    val a = -TAU * 0.5f + 2 * TAU * (run * 0.6f + run * run * 0.4f) + TAU * 0.5f
    glow(0f, cy, 210f, Hue.SUN, 0.16f + 0.3f * part(t, 3f, 3.5f))
    for (pass in 0..1) shape(if (pass == 0) Hue.DEEP else Hue.BLUE, 1f, if (pass == 0) 34f else 26f) { for (i in 0..80) { val q = TAU * i / 80; if (i == 0) go(px(q), py(q)) else line(px(q), py(q)) } }
    // La scia: più lunga a ogni giro, e alla fine il segno intero si accende.
    val whole = part(t, 2.9f, 3.3f)
    val long = (a * 0.55f).coerceAtMost(TAU)
    val n = 70
    for (i in 0 until n) { val (q1, q2) = a - long * (i + 1) / n to a - long * i / n; edge(px(q1), py(q1), px(q2), py(q2), if (i % 10 < 5) Hue.SUN else Hue.GOLD, 15f * (1 - i / n.toFloat()) + 4, alpha = (1 - i / n.toFloat()) * (1 - whole)) }
    if (whole > 0) { shape(Hue.GOLD, whole, 17f) { for (i in 0..80) { val q = TAU * i / 80; if (i == 0) go(px(q), py(q)) else line(px(q), py(q)) } }; shape(Hue.WHITE, 0.6f * whole, 4f) { for (i in 0..80) { val q = TAU * i / 80; if (i == 0) go(px(q), py(q) - 4) else line(px(q), py(q) - 4) } } }
    for (i in 0..11) { val q = TAU * (i + 0.5f) / 12; val lit = a > q; node(px(q), py(q), (if (lit) 10f else 8f) * (1 + 0.25f * whole * abs(wave(t, 1.1f, i * 0.09f))), if (lit) Hue.WHITE else Hue.DEEP, if (lit) Hue.RUST else Hue.MINT) }
    for (i in 0..1) burst(0f, cy, t - 1.7f - 1.4f * i, 120f, 20)
    val end = part(t, 3.1f, 3.6f)
    val away = 1 - 0.28f * cos(a)
    if (end <= 0) { glow(px(a), py(a) - 26, 52f, Hue.SUN, 0.7f); ed(px(a), py(a) + 4, t, dash(t, 3.6f).copy(turn = if (cos(a) > 0) 12f else -12f, wind = if (cos(a) > 0) 1f else -1f, gx = if (cos(a) > 0) 0.6f else -0.6f, night = true), 20f * away.coerceIn(0.85f, 1.2f)) }
    else { glow(0f, cy - 30, 90f, Hue.WHITE, 0.45f); ed(0f, cy + 6 - 60 * hump(end), t, if (end < 1) Leap.copy(turn = 360 * soft(end), night = true) else Cheer.copy(lid = 1f, night = true).alive(t), mix(20f, 31f, spring(end))) }
    confetti(t - 3.1f)
}

// La serie finisce: la torre crolla, ma sotto c'è una rete. E le reti tengono.
private fun Pen.safetyNet(t: Float) {
    sky(Hue.MIST, Hue.PEACH)
    hills(80f, 50f, 280f, Hue.SAGE, 40f); for (i in 0..3) cloud(-170 + 120f * i + t * 5, -150f + 30 * (i % 3), 1f)
    ground(F + 78, Hue.LEAF)
    val fall = (t - 1.25f).coerceAtLeast(0f)
    val lean = 7 * wave(t, 1.1f) * part(t, 0.3f, 1.2f) + 10 * part(t, 1f, 1.3f)
    // La rete di sicurezza, fatta di nodi e legami.
    val hit = t - 2.05f
    val sink = if (hit > 0) 64 * exp(-2.6f * hit) * cosine(hit, 1.05f, -0.25f).let { abs(it) * (if (hit < 0.5f) 1f else 0.35f) } else 0f
    fun nx(i: Int) = -150f + 50 * i
    fun ny(i: Int, row: Int) = F + 2 + 20 * row + (sink + 16) * hump(i / 6f) * (1 - 0.25f * row)
    for (s in listOf(-1f, 1f)) { edge(s * 152, F - 14, s * 152, F + 90, Hue.BARK, 9f); disc(s * 152, F - 16, 9f, Hue.RUST) }
    for (i in 0..5) { for (r in 0..1) edge(nx(i), ny(i, r), nx(i + 1), ny(i + 1, r), Hue.TEAL, 4f); edge(nx(i), ny(i, 0), nx(i + 1), ny(i + 1, 1), Hue.TEAL, 2.5f); edge(nx(i), ny(i, 1), nx(i + 1), ny(i + 1, 0), Hue.TEAL, 2.5f) }
    for (i in 1..5) for (r in 0..1) node(nx(i), ny(i, r), 6f)
    // I blocchi della serie: il primo resta, gli altri volano via.
    for (i in 0..5) {
        val y0 = F - 14 - 27f * i
        val (vx, vy) = (chance(i, 97) - 0.5f) * 330 + 30 to -60f - 26 * i
        val x = if (fall <= 0) lean * i * 0.55f else 7f * i * 0.55f + vx * fall
        val y = if (fall <= 0) y0 else y0 + vy * fall + 360 * fall * fall
        if (y < bottom + 40) at(x, y, 1f, if (fall <= 0) lean * 0.5f else 190 * fall * (chance(i, 98) - 0.5f) * 2) { box(-24f, -13f, 48f, 26f, listOf(Hue.RUST, Hue.GOLD, Hue.MINT, Hue.BLUE, Hue.MAUVE, Hue.DUSK)[i]); node(0f, 0f, 7f) }
    }
    val y = when { fall <= 0 -> F - 28 - 27 * 5f; hit < 0 -> mix(F - 163, F + 8, part(t, 1.25f, 2.05f).let { it * it }) - 30 * hump(part(t, 1.25f, 2.05f)); else -> 0f }
    val up = part(t, 2.45f, 3.3f)
    val land = if (hit >= 0 && up <= 0) F + 12 + sink else if (up < 1) mix(F + 12 + sink, F + 16, up) - 110 * hump(up) else F + 16 + sink * 0.5f
    val act = when {
        fall <= 0 -> Act(lx = -1.5f, ly = -0.3f + 0.4f * wave(t, 1.8f), rx = 1.5f, ry = -0.3f - 0.4f * wave(t, 1.8f), smile = 0.1f, turn = lean, gy = 0.6f)
        hit < 0 -> Act(lx = -1.4f, ly = -1.2f, rx = 1.4f, ry = -1.2f, air = true, smile = -0.6f, turn = 190 * part(t, 1.25f, 2.05f), gy = 0.5f)
        up <= 0 -> Act(lx = -1.5f, ly = -0.5f, rx = 1.5f, ry = -0.5f, air = true, smile = -0.2f, turn = 190 + 20 * part(hit, 0f, 0.4f), squash = 0.15f)
        up < 1 -> Leap.copy(turn = mix(210f, 360f, soft(up)), smile = 0.6f)
        else -> blend(Act(squash = 0.15f), Brave, spring(part(t, 3.35f, 3.75f))).alive(t)
    }
    ed(if (fall <= 0) lean * 3f else mix(20f, 0f, part(t, 1.25f, 2f)), if (hit < 0) y else land, t, act)
    burst(0f, F + 20, hit * 1.3f, 80f, 14, listOf(Hue.WHITE, Hue.MINT))
}

// Sfida vinta: il sole di oggi lo alza lui.
private fun Pen.liftTheSun(t: Float) {
    val lift = part(t, 1.2f, 2.3f)
    val throwUp = part(t, 2.5f, 3.3f)
    val day = soft(part(t, 1.2f, 3f))
    sky(Hue.DEEP, Hue.PLUM)
    if (day > 0) { box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.PEACH, day); glow(0f, F, 420f, Hue.DUSK, 0.8f * day) }
    if (day < 1) for (i in 0..30) disc(mix(left, right, chance(i, 1)), mix(top, 40f, chance(i, 2)), 1.6f, Hue.WHITE, 0.7f * (1 - day))
    val strain = if (lift in 0.02f..0.95f) wave(t, 10f) else 0f
    val sunY = if (throwUp <= 0) mix(F + 4, F - 126, spring(lift) * 0.9f + 0.1f * lift) else mix(F - 126, -58f, fast(throwUp)) - 40 * hump(throwUp)
    val r = 54f
    val rays = part(t, 2.2f, 3.2f)
    for (i in 0..11) { val a = TAU * i / 12 + 0.25f * t; val l = (26 + 9 * wave(t, 0.8f, i % 2 * 0.5f)) * spring(rays); if (l > 1) edge((r + 13) * sin(a), sunY + (r + 13) * cos(a), (r + 13 + l) * sin(a), sunY + (r + 13 + l) * cos(a), Hue.SUN, 7f) }
    glow(0f, sunY, 110f + 70 * rays, Hue.GOLD, 0.8f)
    disc(0f, sunY, r, Hue.GOLD); oval(-18f, sunY - 24, 17f, 9f, Hue.WHITE, 0.4f)
    val awake = lift > 0.5f
    if (awake) for (s in listOf(-1f, 1f)) { oval(s * 17, sunY - 6, 4.5f, 7f, Hue.INK); oval(s * 30, sunY + 7, 7f, 4f, Hue.RUST, 0.4f) } else for (s in listOf(-1f, 1f)) shape(Hue.INK, 1f, 3.2f) { go(s * 17 - 7, sunY - 4); quad(s * 17f, sunY + 3, s * 17 + 7, sunY - 4) }
    shape(Hue.INK, 1f, 3.6f) { go(-11f, sunY + 12); quad(0f, sunY + (if (awake) 25 else 15), 11f, sunY + 12) }
    hills(F + 34, 26f, 330f, Hue.SAGE, 82f); ground(F + 50, Hue.SAGE)
    shape(Hue.LEAF) { go(-230f, F + 80); quad(-90f, F - 2, 0f, F); quad(90f, F - 2, 230f, F + 80); close() }
    ground(F + 78, Hue.LEAF)
    val come = part(t, 0.3f, 0.9f)
    val act = when {
        come < 1 -> dash(t, 3f).copy(night = true)
        lift <= 0 -> Act(lx = -1.1f, ly = -0.6f, rx = 1.1f, ry = -0.6f, squash = 0.25f * part(t, 0.9f, 1.15f), gy = -0.6f, gx = 0f, smile = 0.3f, night = true)
        throwUp <= 0 -> Act(lx = -0.95f, ly = -1.45f, rx = 0.95f, ry = -1.45f, squash = 0.2f * (1 - lift) + 0.02f * strain, smile = if (lift < 0.9f) -0.2f else 0.9f, lid = if (lift < 0.9f) 0.5f else 1f, gy = -0.6f, gx = 0f, night = day < 0.5f)
        else -> blend(Act(lx = -0.95f, ly = -1.45f, rx = 0.95f, ry = -1.45f, gy = -0.8f, gx = 0f), Cheer.copy(lid = 1f), spring(part(t, 3f, 3.4f))).alive(t)
    }
    ed(mix(-230f, 0f, come) + strain, mix(F + 66, F + 1, soft(come)), t, act)
    burst(0f, sunY, t - 3.1f, 150f, 26, listOf(Hue.WHITE, Hue.GOLD, Hue.SUN))
    confetti(t - 3.1f)
}

// Sfida vinta: l'ultimo scatto, il nastro, il podio.
private fun Pen.finishLine(t: Float) {
    sky(Hue.BLUE, Hue.PEACH)
    val x = 690 * part(t, 0.3f, 2.5f).let { it * 0.8f + it * it * 0.2f } + 260 * fast(part(t, 2.5f, 3.1f))
    val line = 640f
    for (i in 0..4) cloud(left + (i * 120f - x * 0.1f + 900) % (right - left + 100) - 50, -160f + 28 * (i % 3), 1f)
    for (row in 0..2) for (i in -8..16) { val bx = i * 50f + 25 * (row % 2) - x * 0.55f % 50f; if (bx > left - 30 && bx < right + 30) buddy(bx, -34f + 34 * row - (if (t > 2.3f) 12 * abs(wave(t, 1.4f, i * 0.13f + row * 0.2f)) else 4 * abs(wave(t, 0.9f, i * 0.2f))), 15f, listOf(Hue.DUSK, Hue.MINT, Hue.GOLD, Hue.MAUVE, Hue.SAGE)[((i + 20 + (x * 0.55f / 50).toInt()) * 3 + row) % 5], ((-bx) / 130).coerceIn(-1f, 1f), 0.3f, 1f) }
    box(left - 40, 50f, right - left + 80, 22f, Hue.TEAL); for (i in -8..16) { val bx = i * 60f - x % 60f; node(bx, 61f, 5.5f, Hue.GOLD, Hue.WHITE); edge(bx + 8, 61f, bx + 52, 61f, Hue.MINT, 2.5f) }
    ground(72f, Hue.RUST); for (i in 0..2) edge(left - 20, F + 22 + 34 * i, right + 20, F + 22 + 34 * i, Hue.WHITE, 3f, alpha = 0.7f)
    val cut = part(t, 2.25f, 2.9f)
    at(-x, 0f) {
        for (c in 0..3) for (r in 0..9) box(line + 8 * c, 74f + 11 * r, 8f, 11f, if ((c + r) % 2 == 0) Hue.WHITE else Hue.INK)
        for (y in listOf(70f, F + 62)) edge(line + 14, y, line + 14, y - 150, Hue.BARK, 6f)
        box(line - 20, -92f, 70f, 26f, Hue.DEEP); for (i in 0..6) box(line - 20 + 10 * i, -92f + 13 * (i % 2), 10f, 13f, Hue.WHITE)
        if (cut <= 0) edge(line + 2, F - 44, line + 26, F - 30, Hue.GOLD, 6f)
    }
    if (cut > 0 && cut < 1) for (s in listOf(-1f, 1f)) shape(Hue.GOLD, 1 - cut, 6f) { go(10f - 60 * cut, F - 40 + s * 14 * cut); quad(-40 - 130 * cut, F - 50 + s * 70 * cut + 14 * wave(t, 3f), -80 - 190 * cut, F - 30 + s * 40 * cut) }
    val podium = spring(part(t, 2.75f, 3.25f))
    val jump = part(t, 2.65f, 3.25f)
    val hh = 62 * podium
    if (podium > 0) { for ((px, ph, c) in listOf(Triple(-62f, 0.55f, Hue.MINT), Triple(62f, 0.4f, Hue.DUSK))) { box(px - 31, F + 56 - hh * ph, 62f, hh * ph + 20, c); edge(px, F + 76 - hh * ph, px, F + 66 - hh * ph, Hue.WHITE, 3f) }; box(-33f, F + 56 - hh, 66f, hh + 20, Hue.GOLD); node(0f, F + 78 - hh, 9f, Hue.WHITE, Hue.RUST) }
    for (k in 1..5) if (t in 0.5f..2.4f) edge(-34f - 15 * k, F - 22 - 9 * (k % 3), -20f - 15 * k, F - 22 - 9 * (k % 3), Hue.WHITE, 3f, alpha = 0.8f - 0.13f * k)
    val y = if (jump <= 0) F + 12 else mix(F + 12, F + 56 - hh, jump) - 70 * hump(jump)
    ed(mix(-190f, 0f, fast(part(t, 0.3f, 0.9f))), y, t, if (jump <= 0) dash(t, 3.7f).copy(turn = 15f, smile = if (cut > 0) 1f else 0.5f) else if (jump < 1) Leap.copy(turn = 360 * soft(jump)) else Cheer.copy(lid = 1f).alive(t), 28f)
    if (jump >= 1) { val my = F + 56 - hh - 28; shape(Hue.TEAL, 1f, 4f) { go(-13f, my - 20); line(0f, my); line(13f, my - 20) }; disc(0f, my + 4, 10f, Hue.GOLD); ring(0f, my + 4, 10f, 2.5f, Hue.WHITE) }
    burst(0f, F, t - 3.25f, 120f, 22)
    confetti(t - 2.3f)
}

// Sfida vinta: la cima, di sporgenza in sporgenza.
private fun Pen.summit(t: Float) {
    sky(Hue.BLUE, Hue.LILAC)
    val steps = 5
    val each = 0.5f
    val p = ((t - 0.5f) / each).coerceIn(0f, steps.toFloat())
    val i0 = p.toInt().coerceAtMost(steps - 1)
    val u = soft(part(p - i0, 0.1f, 0.95f))
    fun sx(i: Int) = listOf(-110f, -40f, -96f, -22f, -52f, 0f)[i]
    fun sy(i: Int) = F - 92f * i
    val (x, y) = mix(sx(i0), sx(i0 + 1), u) to mix(sy(i0), sy(i0 + 1), u)
    val up = F - y
    glow(70f, -90f + up * 0.1f, 150f, Hue.WHITE, 0.8f); disc(70f, -90f + up * 0.1f, 32f, Hue.GOLD)
    hills(70f + up * 0.35f, 90f, 300f, Hue.MIST, 20f); hills(130f + up * 0.5f, 70f, 240f, Hue.BLUE, 130f, 0.6f)
    for (i in 0..6) cloud(listOf(-140f, 130f, 60f, -90f)[i % 4] + 12 * wave(t, 0.1f, i * 0.2f), 150f - 120 * i + up * 0.8f, 1.3f, alpha = 0.85f)
    at(0f, up) {
        val peak = sy(5)
        shape(Hue.DEEP) { go(0f, peak + 4); line(44f, peak + 90); line(74f, peak + 120); line(150f, peak + 330); line(320f, F + 420); line(-330f, F + 420); line(-190f, peak + 420); line(-130f, peak + 250); line(-44f, peak + 84); close() }
        shape(Hue.TEAL) { go(0f, peak + 4); line(-44f, peak + 84); line(-130f, peak + 250); line(-190f, peak + 420); line(-330f, F + 420); line(20f, F + 420); line(-18f, peak + 300); line(14f, peak + 150); close() }
        shape(Hue.WHITE) { go(0f, peak); line(34f, peak + 70); line(18f, peak + 58); line(6f, peak + 82); line(-10f, peak + 60); line(-26f, peak + 76); line(-38f, peak + 68); close() }
        for (i in 0..4) { edge(sx(i) - 26, sy(i) + 5, sx(i) + 26, sy(i) + 5, Hue.BARK, 12f); edge(sx(i) - 26, sy(i) + 2, sx(i) + 26, sy(i) + 2, Hue.SAND, 7f); if (i < i0 || p >= steps) edge(sx(i), sy(i) - 4, sx(i + 1), sy(i + 1) + 4, Hue.GOLD, 4f, alpha = 0.9f); burst(sx(i), sy(i), (t - 0.5f - each * i) * 1.8f * (if (i > 0) 1 else 0), 36f, 9, listOf(Hue.WHITE, Hue.SAND)) }
        val k = spring(part(t, 3.05f, 3.45f))
        if (k > 0) { edge(34f, peak + 50, 34f, peak + 50 - 124 * k, Hue.BARK, 5f); shape(Hue.RUST) { go(34f, peak + 50 - 124 * k); quad(58f, peak + 40 - 124 * k + 8 * wave(t, 1f), 88f, peak + 54 - 124 * k + 7 * wave(t, 1f, 0.2f)); line(86f, peak + 88 - 124 * k + 7 * wave(t, 1f, 0.2f)); quad(58f, peak + 76 - 124 * k + 8 * wave(t, 1f), 34f, peak + 88 - 124 * k); close() }; for ((q, n) in listOf(48f to 62f, 66f to 58f, 58f to 76f).withIndex()) { val o = listOf(66f to 58f, 58f to 76f, 48f to 62f)[q]; edge(n.first, peak + n.second - 124 * k + 7 * wave(t, 1f, 0.1f), o.first, peak + o.second - 124 * k + 7 * wave(t, 1f, 0.1f), Hue.WHITE, 2f); disc(n.first, peak + n.second - 124 * k + 7 * wave(t, 1f, 0.1f), 3.5f, Hue.WHITE) } }
        val flying = p > 0 && p < steps && (p - i0) > 0.1f
        ed(x, y + (if (p >= steps) 6 else 0) - 46 * hump(u), t, if (flying) Leap.copy(turn = (if (sx(i0 + 1) > sx(i0)) 1 else -1) * 14f, wind = if (sx(i0 + 1) > sx(i0)) 1f else -1f) else if (p >= steps) blend(Act(squash = 0.16f), Brave, spring(part(t, 3.05f, 3.45f))).alive(t) else Act(lx = -1.3f, ly = -0.2f, rx = 1.3f, ry = -0.2f, gy = -0.6f, squash = 0.1f))
        burst(0f, peak, t - 3.1f, 120f, 22)
    }
    for (i in 0..3) { val bx = left - 30 + ((t * 46 + i * 90 + 60) % (right - left + 80)); val by = -120f + 20 * (i % 3) + 5 * wave(t, 0.5f, i * 0.2f); val f = 6 * wave(t, 2.2f, i * 0.2f); if (t > 2f) shape(Hue.INK, 0.6f, 2.4f) { go(bx - 10, by - f); quad(bx - 4, by - 4, bx, by); quad(bx + 4, by - 4, bx + 10, by - f) } }
    confetti(t - 3.2f)
}

// Sfida persa: piove, ma l'ombrello c'è. E dietro la nuvola, l'arcobaleno.
private fun Pen.umbrella(t: Float) {
    val clear = soft(part(t, 2.5f, 3.6f))
    sky(Hue.GREY, Hue.MIST)
    if (clear > 0) { box(left - 20, top - 20, right - left + 40, bottom - top + 40, Hue.ICE, clear); glow(110f, -110f, 170f, Hue.WHITE, clear); disc(110f, -110f, 34f, Hue.GOLD, clear) }
    for ((i, c) in listOf(Hue.RUST, Hue.SUN, Hue.GOLD, Hue.LEAF, Hue.BLUE).withIndex()) { val k = part(t, 2.8f + 0.08f * i, 3.6f + 0.08f * i); if (k > 0) shape(c, 0.75f, 9f) { for (q in 0..(40 * k).toInt()) { val a = PI.toFloat() * q / 40; val r = 172f - 9 * i; if (q == 0) go(-r, F + 20) else line(-r * cos(a), F + 20 - r * sin(a)) } } }
    hills(70f, 40f, 300f, Hue.SAGE, 60f); ground(F, Hue.LEAF)
    val open = spring(part(t, 1.55f, 1.95f))
    val rain = 1 - clear
    for (i in 0..54) { val x = left - 20 + chance(i, 20) * (right - left + 40); val q = (chance(i, 21) + t * (1.3f + 0.4f * chance(i, 22))) % 1f; val y = mix(top, F + 14, q); val blocked = open > 0.5f && abs(x) < 58 && y > F - 104; if (!blocked) edge(x, y, x - 1.5f, y + 14, Hue.BLUE, 2f, alpha = 0.6f * rain); if (q > 0.96f && abs(x) > 60) oval(x, F + 12, 8f, 2.5f, Hue.WHITE, 0.6f * rain, 1.5f) }
    for (i in 0..4) cloud(-150f + 76 * i + (if (i < 2) -1 else 1) * 190 * clear + 6 * wave(t, 0.2f, i * 0.2f), -112f + 16 * (i % 2), 1.9f, if (i % 2 == 0) 0xFF77858C else Hue.GREY, 1f - 0.5f * clear)
    for ((x, r) in listOf(-96f to 30f, 82f to 38f)) { oval(x, F + 24, r, r * 0.22f, Hue.BLUE, 0.5f); oval(x, F + 24, r * ((t * 0.8f) % 1f), r * 0.22f * ((t * 0.8f) % 1f), Hue.WHITE, 0.6f * rain, 1.5f) }
    val droop = Act(lx = -1.1f, ly = 0.95f, rx = 1.1f, ry = 0.95f, squash = 0.1f, smile = -0.6f, gy = 0.8f, gx = 0f, lid = 0.6f)
    val hold = Act(lx = -1.25f, ly = 0.6f, rx = 1.0f, ry = -0.55f, smile = 0.3f, gy = -0.3f, gx = 0.2f)
    val act = if (t < 1.35f) droop else if (t < 2.7f) blend(droop, hold, spring(part(t, 1.35f, 1.7f))) else blend(hold, hold.copy(smile = 1f, gx = 0.7f, gy = -0.5f, ly = -0.9f, lx = -1.3f), spring(part(t, 2.9f, 3.4f))).alive(t).copy(ry = -0.55f)
    shade(0f, F + 2)
    val (ux, uy) = 26f to F - 62
    if (t > 1.35f) {
        edge(ux, uy + 22, ux - 8, uy - 62 * part(t, 1.35f, 1.6f), Hue.BARK, 4f)
        val s = 62 * open
        if (open > 0.05f) { shape(Hue.RUST) { go(ux - 8 - s, uy - 44); quad(ux - 8 - s * 0.8f, uy - 44 - 56 * open, ux - 8, uy - 44 - 58 * open); quad(ux - 8 + s * 0.8f, uy - 44 - 56 * open, ux - 8 + s, uy - 44); for (q in 0..3) quad(ux - 8 + s - s * (q + 0.5f) / 2, uy - 54, ux - 8 + s - s * (q + 1) / 2, uy - 44); close() }
            for (q in listOf(-0.5f, 0f, 0.5f)) shape(Hue.PEACH, 0.8f, 2.5f) { go(ux - 8, uy - 44 - 58 * open); quad(ux - 8 + s * q * 0.9f, uy - 44 - 40 * open, ux - 8 + s * q, uy - 46) }
            for (q in -2..2) disc(ux - 8 + s * q / 2, uy - 45, 4.5f, Hue.GOLD); disc(ux - 8, uy - 46 - 58 * open, 4.5f, Hue.GOLD) }
    }
    ed(0f, F + 1, t, act)
    for (i in 0..4) burst(mix(-120f, 120f, chance(i, 99)), -20f + 30 * i, t - 3f - 0.12f * i, 34f, 8, listOf(Hue.WHITE, Hue.GOLD))
}

// Sfida persa: la notte al campo, il fuoco acceso e una stella che passa. Domani si riparte.
private fun Pen.campfire(t: Float) {
    sky(Hue.NIGHT, 0xFF54466A)
    starry(t, 70)
    // La costellazione del giorno dopo si disegna piano.
    val cons = listOf(-92f to -96f, -44f to -128f, 6f to -98f, 52f to -132f, 104f to -92f)
    for (i in 0..3) { val k = part(t, 2f + 0.3f * i, 2.3f + 0.3f * i); edge(cons[i].first, cons[i].second, cons[i + 1].first, cons[i + 1].second, Hue.GOLD, 2.5f, k, 0.8f) }
    for ((i, c) in cons.withIndex()) { val on = t > 2f + 0.3f * (i - 1).coerceAtLeast(0); glow(c.first, c.second, if (on) 20f + 4 * wave(t, 0.7f, i * 0.2f) else 9f, Hue.WHITE, 0.6f); disc(c.first, c.second, if (on) 4.5f else 2.5f, if (on) Hue.GOLD else Hue.WHITE) }
    val star = part(t, 1.5f, 2.2f)
    if (star > 0 && star < 1) { val (x, y) = mix(190f, -190f, star) to mix(-170f, -40f, star); for (q in 0..11) disc(x + 7f * q, y - 2.4f * q, 4f - 0.3f * q, Hue.WHITE, (1 - q / 12f) * hump(star)) }
    hills(64f, 44f, 300f, Hue.DEEP, 100f); ground(F, 0xFF20313A)
    for ((x, s) in listOf(-168f to 1.2f, 150f to 1f, 184f to 1.4f, -206f to 0.9f)) { edge(x, F + 2, x, F - 20 * s, Hue.BARK, 7 * s); for (q in 0..2) shape(0xFF17363A) { go(x - (34 - 7 * q) * s, F - (14 + 24 * q) * s); line(x, F - (58 + 24 * q) * s); line(x + (34 - 7 * q) * s, F - (14 + 24 * q) * s); close() } }
    val flame = 0.35f + 0.65f * spring(part(t, 1.1f, 1.7f))
    glow(56f, F - 8, 130f * flame + 8 * wave(t, 3f), Hue.SUN, 0.5f * flame)
    shape(Hue.RUST) { go(-150f, F + 4); line(-98f, F - 76); line(-46f, F + 4); close() }; shape(Hue.PEACH, 0.9f) { go(-116f, F + 4); line(-98f, F - 62); line(-80f, F + 4); close() }; shape(Hue.BARK) { go(-108f, F + 4); line(-98f, F - 46); line(-88f, F + 4); close() }
    edge(34f, F + 12, 80f, F + 4, Hue.BROWN, 9f); edge(34f, F + 4, 80f, F + 12, Hue.BARK, 9f)
    for ((c, s) in listOf(Hue.RUST to 1f, Hue.SUN to 0.7f, Hue.GOLD to 0.42f)) shape(c) { val f = flame * s; go(57 - 21 * f, F + 4); quad(57 - 27 * f, F - 22 * f, 57 - 6 * f + 5 * wave(t, 2.1f, s), F - 62 * f - 5 * wave(t, 3.1f, s)); quad(57 + 27 * f, F - 24 * f, 57 + 21 * f, F + 4); close() }
    for (i in 0..9) { val q = (t * 0.5f + i / 10f) % 1f; disc(57 + 22 * wave(t, 0.4f, i * 0.3f) * q, F - 40 - 120 * q, 2.4f * (1 - q), Hue.GOLD, flame * (1 - q)) }
    val sad = Act(lx = -1.0f, ly = 0.95f, rx = 1.0f, ry = 0.95f, squash = 0.12f, smile = -0.5f, gy = 0.8f, gx = 0.3f, lid = 0.6f, night = true)
    val poke = Act(lx = -1.1f, ly = 0.7f, rx = 1.6f, ry = 0.5f, smile = 0.1f, gy = 0.5f, gx = 1f, night = true)
    val look = Act(lx = -1.2f, ly = 0.7f, rx = 1.2f, ry = 0.7f, smile = 0.7f, gy = -1.1f, gx = -0.2f, night = true)
    val act = if (t < 0.9f) sad else if (t < 1.6f) blend(sad, poke, spring(part(t, 0.9f, 1.2f))) else if (t < 3.2f) blend(poke, look, spring(part(t, 1.6f, 1.95f))) else blend(look, Brave.copy(night = true, gy = -0.6f), spring(part(t, 3.2f, 3.6f)))
    shade(-10f, F + 3, 28f, 0.3f)
    ed(-10f, F + 2, t, if (t > 3.6f) act.alive(t) else act)
}
