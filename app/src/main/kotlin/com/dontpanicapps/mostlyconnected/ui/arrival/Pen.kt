package com.dontpanicapps.mostlyconnected.ui.arrival

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * La penna delle scene di arrivo. Non conosce Android: le scene si provano anche fuori dall'app.
 * L'origine è il centro dell'azione, 360 unità sono la larghezza di un telefono, y cresce verso il basso.
 */
interface Pen {
    val left: Float
    val right: Float
    val top: Float
    val bottom: Float
    /** Ed è nascosto nelle impostazioni: al suo posto viaggia un nodo. */
    val plain: Boolean

    fun sky(high: Long, low: Long)
    /** Una forma piena, oppure un tratto se [width] è maggiore di zero. */
    fun shape(color: Long, alpha: Float = 1f, width: Float = 0f, draw: Track.() -> Unit)
    fun oval(x: Float, y: Float, rx: Float, ry: Float, color: Long, alpha: Float = 1f, width: Float = 0f)
    fun glow(x: Float, y: Float, r: Float, color: Long, alpha: Float = 1f)
    fun at(x: Float, y: Float, scale: Float = 1f, turn: Float = 0f, draw: () -> Unit)
    fun inside(x: Float, y: Float, r: Float, draw: () -> Unit)
}

interface Track {
    fun go(x: Float, y: Float)
    fun line(x: Float, y: Float)
    fun quad(cx: Float, cy: Float, x: Float, y: Float)
    fun close()
}

/** I colori delle schede, più qualche tinta per la notte. */
internal object Hue {
    const val INK = 0xFF2E2825
    const val SUN = 0xFFF0A35B
    const val TEAL = 0xFF23605F
    const val WHITE = 0xFFFFFDF9
    const val RUST = 0xFFC8674B
    const val MINT = 0xFF97CEC6
    const val BROWN = 0xFF8A5A3C
    const val GREY = 0xFF8F9BA0
    const val GOLD = 0xFFE9BE62
    const val ICE = 0xFFDCE9E5
    const val PEACH = 0xFFF6DFC6
    const val LILAC = 0xFFE8DDE9
    const val BARK = 0xFF4A3F3A
    const val MIST = 0xFFC4D6DB
    const val LEAF = 0xFF6FA287
    const val SAGE = 0xFFBFD8B8
    const val BLUE = 0xFF5B93A6
    const val SAND = 0xFFE9D9BF
    const val NIGHT = 0xFF122A33
    const val DEEP = 0xFF1D4450
    const val PLUM = 0xFF43384F
    const val MAUVE = 0xFF9581AE
    const val DUSK = 0xFFE39A78
}

// --- Tempo -----------------------------------------------------------------------------------

/** Avanzamento da 0 a 1 tra gli istanti [a] e [b]. */
internal fun part(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
internal fun soft(x: Float) = x * x * (3 - 2 * x)
internal fun fast(x: Float) = 1 - (1 - x).pow(3)
/** Arriva un po' oltre e torna. */
internal fun spring(x: Float) = if (x <= 0f) 0f else if (x >= 1f) 1f else 1 + 2.7f * (x - 1).pow(3) + 1.7f * (x - 1).pow(2)
internal fun hump(x: Float) = 4 * x * (1 - x)
internal fun mix(a: Float, b: Float, x: Float) = a + (b - a) * x
internal fun wave(t: Float, hz: Float = 1f, phase: Float = 0f) = sin(2 * PI.toFloat() * (hz * t + phase))
internal fun cosine(t: Float, hz: Float = 1f, phase: Float = 0f) = cos(2 * PI.toFloat() * (hz * t + phase))
/** Un numero tra 0 e 1, sempre lo stesso per lo stesso [i]. */
internal fun chance(i: Int, salt: Int = 0): Float = (sin(i * 127.1f + salt * 311.7f) * 43758.547f).let { it - floor(it) }

// --- Forme comuni ----------------------------------------------------------------------------

internal fun Pen.disc(x: Float, y: Float, r: Float, color: Long, alpha: Float = 1f) = oval(x, y, r, r, color, alpha)
internal fun Pen.ring(x: Float, y: Float, r: Float, width: Float, color: Long, alpha: Float = 1f) = oval(x, y, r, r, color, alpha, width)
internal fun Pen.box(x: Float, y: Float, w: Float, h: Float, color: Long, alpha: Float = 1f) =
    shape(color, alpha) { go(x, y); line(x + w, y); line(x + w, y + h); line(x, y + h); close() }

/** Un arco della rete, disegnato fino alla frazione [p]. */
internal fun Pen.edge(x1: Float, y1: Float, x2: Float, y2: Float, color: Long, width: Float = 4f, p: Float = 1f, alpha: Float = 1f) {
    if (p > 0f) shape(color, alpha, width) { go(x1, y1); line(mix(x1, x2, p), mix(y1, y2, p)) }
}

internal fun Pen.dots(x1: Float, y1: Float, x2: Float, y2: Float, color: Long, r: Float = 1.8f, gap: Float = 9f, alpha: Float = 1f, shift: Float = 0f) {
    val n = (hypot(x2 - x1, y2 - y1) / gap).toInt().coerceAtLeast(1)
    for (i in 0..n) ((i + shift % 1f) / n).let { if (it <= 1f) disc(mix(x1, x2, it), mix(y1, y2, it), r, color, alpha) }
}

internal fun Pen.arrow(x1: Float, y1: Float, x2: Float, y2: Float, color: Long, width: Float = 4f, head: Float = 11f, p: Float = 1f, alpha: Float = 1f) {
    if (p <= 0.02f) return
    val d = hypot(x2 - x1, y2 - y1).coerceAtLeast(0.01f)
    val (ux, uy) = (x2 - x1) / d to (y2 - y1) / d
    val (x, y) = mix(x1, x2, p) to mix(y1, y2, p)
    shape(color, alpha, width) { go(x1, y1); line(x - ux * head * 0.7f, y - uy * head * 0.7f) }
    shape(color, alpha) { go(x, y); line(x - ux * head - uy * head * 0.62f, y - uy * head + ux * head * 0.62f); line(x - ux * head + uy * head * 0.62f, y - uy * head - ux * head * 0.62f); close() }
}

internal fun Pen.node(x: Float, y: Float, r: Float, fill: Long = Hue.WHITE, rim: Long = Hue.TEAL, alpha: Float = 1f) {
    if (r <= 0.3f) return
    disc(x, y, r, fill, alpha)
    ring(x, y, r, r * 0.24f, rim, alpha)
}

/** Un nodo con la faccia. [gx] è dove guarda, [smile] negativo è un broncio. */
internal fun Pen.buddy(x: Float, y: Float, r: Float, fill: Long, gx: Float = 0f, gy: Float = 0f, smile: Float = 0.7f, ink: Long = Hue.INK) {
    disc(x, y, r, fill)
    for (s in listOf(-1f, 1f)) oval(x + (s * 0.33f + gx * 0.16f) * r, y + (-0.12f + gy * 0.16f) * r, r * 0.11f, r * 0.17f, ink)
    shape(ink, 1f, r * 0.1f) { go(x + (gx * 0.1f - 0.24f) * r, y + 0.3f * r); quad(x + gx * 0.1f * r, y + (0.3f + smile * 0.36f) * r, x + (gx * 0.1f + 0.24f) * r, y + 0.3f * r) }
}

internal fun Pen.cloud(x: Float, y: Float, s: Float, color: Long = Hue.WHITE, alpha: Float = 0.9f) {
    // Una sola sagoma: in trasparenza le parti sovrapposte si vedrebbero.
    shape(color, alpha) {
        go(x - 30 * s, y + 10 * s)
        quad(x - 44 * s, y + 8 * s, x - 36 * s, y - 4 * s); quad(x - 30 * s, y - 16 * s, x - 16 * s, y - 9 * s)
        quad(x - 4 * s, y - 27 * s, x + 11 * s, y - 11 * s); quad(x + 27 * s, y - 17 * s, x + 30 * s, y - 3 * s)
        quad(x + 44 * s, y + 7 * s, x + 30 * s, y + 10 * s); close()
    }
}

/** Colline che si ripetono all'infinito; [shift] le fa scorrere. */
internal fun Pen.hills(y: Float, high: Float, length: Float, color: Long, shift: Float = 0f, alpha: Float = 1f) {
    val start = left - length - ((shift % length) + length) % length
    shape(color, alpha) {
        go(start, bottom + 20); line(start, y)
        var x = start
        while (x < right + length) { quad(x + length * 0.25f, y - high, x + length * 0.5f, y); quad(x + length * 0.75f, y + high * 0.5f, x + length, y); x += length }
        line(x, bottom + 20); close()
    }
}

internal fun Pen.ground(y: Float, color: Long, alpha: Float = 1f) = box(left - 40, y, right - left + 80, bottom - y + 40, color, alpha)

internal fun Pen.starry(t: Float, count: Int = 46, drift: Float = 0f) {
    val w = right - left
    for (i in 0 until count) {
        val x = left + (chance(i, 1) * w - drift * (0.5f + chance(i, 4)) + 40 * w) % w
        disc(x, mix(top, bottom * 0.75f, chance(i, 2)), 0.7f + 1.3f * chance(i, 3), Hue.WHITE, 0.35f + 0.5f * abs(wave(t, 0.25f + 0.3f * chance(i, 5), chance(i, 6))))
    }
}

/** Scintille che partono da un punto all'istante 0 e svaniscono entro un secondo. */
internal fun Pen.burst(x: Float, y: Float, t: Float, size: Float = 60f, count: Int = 14, colors: List<Long> = listOf(Hue.GOLD, Hue.SUN, Hue.MINT)) {
    if (t <= 0f || t >= 1f) return
    for (i in 0 until count) {
        val a = 2 * PI.toFloat() * (i + chance(i, 7) * 0.6f) / count
        val r = size * (0.55f + 0.45f * chance(i, 8)) * fast(t)
        disc(x + cos(a) * r, y + sin(a) * r + 26 * t * t, (1 - t) * (2.5f + 2.5f * chance(i, 9)), colors[i % colors.size])
    }
}

/** Onde che si allargano da un punto. */
internal fun Pen.pulse(x: Float, y: Float, t: Float, size: Float, color: Long, every: Float = 1.6f) {
    if (t <= 0f) return
    for (i in 0..1) ((t / every + i * 0.5f) % 1f).let { if (t / every + 0.02f > i * 0.5f) ring(x, y, size * it, 3f * (1 - it) + 0.5f, color, 0.7f * (1 - it)) }
}

internal fun Pen.confetti(t: Float, colors: List<Long> = listOf(Hue.SUN, Hue.MINT, Hue.GOLD, Hue.RUST, Hue.LILAC)) {
    if (t <= 0f) return
    for (i in 0 until 44) {
        val fall = (chance(i, 11) + t * (0.16f + 0.14f * chance(i, 12)))
        if (fall - chance(i, 11) < 0.02f) continue
        val y = mix(top - 30, bottom + 30, fall % 1f)
        at(mix(left, right, chance(i, 13)) + 16 * wave(t, 0.4f, chance(i, 14)), y, 1f, 360 * (t * 0.7f + chance(i, 15))) { box(-3.5f, -2f, 7f, 4f * abs(wave(t, 0.8f, chance(i, 16))) + 1f, colors[i % colors.size]) }
    }
}

// --- Ed in viaggio ---------------------------------------------------------------------------

/** Una posa di Ed: mani e piedi in unità del suo raggio, rispetto al centro del corpo. */
internal data class Act(
    val lx: Float = -1.45f, val ly: Float = 0.45f, val rx: Float = 1.45f, val ry: Float = 0.45f,
    /** La fase della corsa; nulla se sta fermo. */
    val run: Float? = null,
    /** In aria: le gambe si raccolgono. */
    val air: Boolean = false,
    val turn: Float = 0f, val smile: Float = 0.7f, val lid: Float = 1f, val gx: Float = 0.5f, val gy: Float = 0f,
    val squash: Float = 0f,
    /** Dove va la sciarpa: 1 a sinistra, come nella corsa verso destra. */
    val wind: Float = 1f,
    val hat: Boolean = false,
    /** Braccia e gambe chiare, per le scene notturne. */
    val night: Boolean = false,
)

internal val Brave = Act(lx = -1.25f, ly = 0.55f, rx = 1.15f, ry = -1.3f, smile = 1f, gx = 0.2f, gy = -0.3f)
internal val Cheer = Act(lx = -1.3f, ly = -1.25f, rx = 1.3f, ry = -1.25f, smile = 1f, lid = 0.15f, gx = 0f)
internal val Leap = Act(lx = -1.4f, ly = -0.7f, rx = 1.45f, ry = -0.85f, air = true, smile = 1f, turn = 8f)
internal fun dash(t: Float, hz: Float = 2.6f) = Act(run = t * hz, turn = 10f, smile = 0.8f)

internal fun blend(a: Act, b: Act, x: Float) = if (x <= 0f) a else if (x >= 1f) b else b.copy(
    lx = mix(a.lx, b.lx, x), ly = mix(a.ly, b.ly, x), rx = mix(a.rx, b.rx, x), ry = mix(a.ry, b.ry, x), turn = mix(a.turn, b.turn, x),
    smile = mix(a.smile, b.smile, x), gx = mix(a.gx, b.gx, x), gy = mix(a.gy, b.gy, x), squash = mix(a.squash, b.squash, x),
    air = if (x < 0.5f) a.air else b.air, run = if (x < 0.5f) a.run else b.run, lid = if (x < 0.5f) a.lid else b.lid,
)

/** Da fermo Ed respira, batte le ciglia e fa ondeggiare la mano alzata. */
internal fun Act.alive(t: Float) = copy(ry = ry + 0.07f * wave(t, 0.9f), ly = ly + 0.05f * wave(t, 0.5f), lid = if (t % 2.7f in 1.2f..1.32f) 0.1f else lid, squash = squash + 0.025f * wave(t, 0.5f))

/** Ed con i piedi in ([x], [y]) e il corpo di raggio [s]. La sciarpa è la sua divisa da esploratore. */
internal fun Pen.ed(x: Float, y: Float, t: Float, act: Act, s: Float = 27f) {
    val limb = if (act.night) Hue.SAND else Hue.INK
    val hand = if (act.night) Hue.MINT else Hue.TEAL
    val bob = act.run?.let { -0.14f * abs(wave(it)) } ?: 0f
    if (plain) return at(x, y - 1.2f * s, s) {
        glow(0f, 0f, 2.4f, Hue.SUN, 0.5f); disc(0f, bob, 1f, Hue.SUN); ring(0f, bob, 1f, 0.16f, Hue.WHITE)
    }
    at(x, y - 1.62f * s, s, act.turn) {
        fun limb(ax: Float, ay: Float, bx: Float, by: Float, bend: Float, r: Float) {
            shape(limb, 1f, 0.16f) { go(ax, ay); quad((ax + bx) / 2 + bend, (ay + by) / 2 + 0.26f, bx, by) }
            disc(bx, by, r, hand)
        }
        // La sciarpa vola dietro al corpo.
        val flap = if (act.run != null || act.air) 2.6f else 0.9f
        for ((k, long) in listOf(0 to 2.1f, 1 to 1.55f)) shape(if (k == 0) Hue.RUST else 0xFFB0553C, 1f, 0.3f) {
            val w = act.wind
            go(-0.45f * w, 0.72f)
            quad(-(0.5f + long * 0.3f) * w, 0.45f + 0.3f * k + 0.3f * wave(t, flap, 0.1f * k), -(0.5f + long * 0.55f) * w, 0.6f + 0.25f * k + 0.18f * wave(t, flap, 0.35f + 0.1f * k))
            quad(-(0.5f + long * 0.8f) * w, 0.75f + 0.25f * k - 0.3f * wave(t, flap, 0.35f + 0.1f * k), -(0.5f + long) * w, 0.6f + 0.35f * k + 0.25f * wave(t, flap, 0.7f))
        }
        val run = act.run
        if (run != null) for (f in listOf(0f, 0.5f)) {
            val fx = wave(run, 1f, f) * 0.85f
            limb(if (f == 0f) -0.35f else 0.35f, 0.7f + bob, fx, 1.5f - 0.55f * maxOf(0f, cosine(run, 1f, f)), 0.22f, 0.23f)
        } else if (act.air) { limb(-0.45f, 0.7f, -0.95f, 1.15f, 0f, 0.23f); limb(0.45f, 0.7f, 0.75f, 1.38f, 0.2f, 0.23f) }
        else { limb(-0.45f, 0.75f, -0.58f, 1.5f, 0f, 0.23f); limb(0.45f, 0.75f, 0.58f, 1.5f, 0f, 0.23f) }
        val swing = if (run != null) wave(run) * 0.75f else 0f
        if (run != null) limb(-0.8f, 0.1f + bob, -1.15f + swing * 0.5f, 0.35f - abs(swing) * 0.5f, 0f, 0.25f) else limb(-0.85f, 0.1f, act.lx, act.ly, 0f, 0.25f)
        if (run != null) limb(0.8f, 0.1f + bob, 1.2f - swing * 0.5f, 0.2f - abs(swing) * 0.6f, 0f, 0.25f) else limb(0.85f, 0.1f, act.rx, act.ry, 0f, 0.25f)
        val (w, h) = 1f + act.squash to 1f - act.squash
        val y0 = bob + act.squash * 0.8f
        oval(0f, y0, w, h, Hue.SUN)
        shape(Hue.WHITE, 0.4f, 0.11f) { go(-0.7f * w, y0 - 0.28f * h); quad(-0.58f * w, y0 - 0.66f * h, -0.16f * w, y0 - 0.77f * h) }
        shape(Hue.RUST, 1f, 0.3f) { go(-0.83f * w, y0 + 0.46f * h); quad(0f, y0 + 1.08f * h, 0.83f * w, y0 + 0.46f * h) }
        for (e in listOf(-1f, 1f)) {
            val (ex, ey) = e * 0.33f + act.gx * 0.13f to y0 - 0.2f + act.gy * 0.12f
            if (act.lid < 0.3f) shape(Hue.INK, 1f, 0.085f) { go(ex - 0.14f, ey + 0.03f); quad(ex, ey - 0.16f, ex + 0.14f, ey + 0.03f) }
            else { oval(ex, ey, 0.13f, 0.2f * act.lid, Hue.INK); disc(ex + 0.05f, ey - 0.08f, 0.045f, Hue.WHITE) }
        }
        val mx = act.gx * 0.1f
        if (act.smile > 0.85f) shape(Hue.INK) { go(mx - 0.22f, y0 + 0.14f); quad(mx, y0 + 0.2f, mx + 0.22f, y0 + 0.14f); quad(mx, y0 + 0.62f, mx - 0.22f, y0 + 0.14f); close() }
        else shape(Hue.INK, 1f, 0.085f) { go(mx - 0.2f, y0 + 0.18f); quad(mx, y0 + 0.18f + act.smile * 0.3f, mx + 0.2f, y0 + 0.18f) }
        if (act.hat) {
            oval(0f, y0 - 0.72f, 1.25f, 0.2f, Hue.BARK)
            shape(Hue.BROWN) { go(-0.68f, y0 - 0.74f); quad(-0.6f, y0 - 1.5f, -0.22f, y0 - 1.42f); quad(0f, y0 - 1.28f, 0.22f, y0 - 1.42f); quad(0.6f, y0 - 1.5f, 0.68f, y0 - 0.74f); close() }
        }
    }
}

internal fun Pen.shade(x: Float, y: Float, w: Float = 26f, alpha: Float = 0.16f) = oval(x, y, w, w * 0.16f, Hue.INK, alpha)
