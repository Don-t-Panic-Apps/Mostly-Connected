package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Metric
import kotlin.math.roundToInt

/** Come è andata: dimenticata, a fatica, bene, subito. L'ordine è quello dei voti di FSRS, da 1 a 4. */
enum class Grade { AGAIN, HARD, GOOD, EASY }

/**
 * Ciò che si sa della memoria di una scheda. I giorni si contano da un'epoca fissa.
 * [stability]: dopo quanti giorni la probabilità di ricordarla scende al 90%. [difficulty]: da 1 a 10.
 */
data class Memory(val stability: Double, val difficulty: Double, val first: Int, val last: Int, val due: Int, val reps: Int = 1, val lapses: Int = 0)

/**
 * FSRS-6 (Free Spaced Repetition Scheduler), con i 21 parametri predefiniti pubblicati dal progetto open-spaced-repetition.
 * Le formule sono quelle dell'implementazione di riferimento: un test le confronta con la libreria ufficiale.
 * Qui si ragiona a giorni interi: una scheda sbagliata torna nella stessa sessione invece che dopo qualche minuto.
 */
object Fsrs {
    private val W = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796, 1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
    )
    /** La probabilità di ricordare a cui si punta: più è alta, più spesso si ripassa. */
    const val RETENTION = 0.9
    private const val LONGEST = 36500
    private const val LEAST = 0.001
    /** Da questa stabilità, in giorni, una scheda è consolidata. */
    const val MATURE = 21.0

    private val DECAY = -W[20]
    private val FACTOR = pow(0.9, 1 / DECAY) - 1

    private fun pow(x: Double, y: Double) = StrictMath.pow(x, y)
    private fun exp(x: Double) = StrictMath.exp(x)

    /** La probabilità di ricordarla dopo [days] giorni: R(t) = (1 + F · t / S)^(−w20). */
    fun retrievability(m: Memory, day: Int): Double = pow(1 + FACTOR * maxOf(0, day - m.last) / m.stability, DECAY)

    /** Tra quanti giorni la probabilità scende a [RETENTION]. */
    fun interval(stability: Double): Int = (stability / FACTOR * (pow(RETENTION, 1 / DECAY) - 1)).let { StrictMath.rint(it) }.coerceIn(1.0, LONGEST.toDouble()).toInt()

    private fun firstDifficulty(g: Int) = W[4] - exp(W[5] * (g - 1)) + 1

    private fun difficulty(d: Double, g: Int): Double {
        val moved = d + (10 - d) * (-W[6] * (g - 3)) / 9
        return (W[7] * firstDifficulty(4) + (1 - W[7]) * moved).coerceIn(1.0, 10.0)
    }

    private fun stability(m: Memory, g: Int, day: Int): Double {
        val s = m.stability
        val d = m.difficulty
        // Due ripassi nello stesso giorno contano poco: vale la formula a breve termine.
        if (day <= m.last) return s * (exp(W[17] * (g - 3 + W[18])) * pow(s, -W[19])).let { if (g > 1) maxOf(1.0, it) else it }
        val r = retrievability(m, day)
        if (g == 1) return minOf(W[11] * pow(d, -W[12]) * (pow(s + 1, W[13]) - 1) * exp((1 - r) * W[14]), s / exp(W[17] * W[18]))
        return s * (1 + exp(W[8]) * (11 - d) * pow(s, -W[9]) * (exp((1 - r) * W[10]) - 1) * (if (g == 2) W[15] else 1.0) * (if (g == 4) W[16] else 1.0))
    }

    fun review(m: Memory?, grade: Grade, day: Int): Memory {
        val g = grade.ordinal + 1
        val s = maxOf(LEAST, if (m == null) W[g - 1] else stability(m, g, day))
        val d = if (m == null) firstDifficulty(g).coerceIn(1.0, 10.0) else difficulty(m.difficulty, g)
        return Memory(
            s, d, m?.first ?: day, day, due = if (grade == Grade.AGAIN) day else day + interval(s),
            reps = (m?.reps ?: 0) + 1, lapses = (m?.lapses ?: 0) + if (grade == Grade.AGAIN && m != null) 1 else 0,
        )
    }
}

/** Cosa ripassare oggi. */
object Study {
    /** Schede mai studiate proposte ogni giorno. */
    const val NEW_A_DAY = 10
    /** Quante schede si propongono a chi vuole ripassare anche se nulla è in scadenza. */
    const val EXTRA = 10

    /** Le schede scadute, dalla più a rischio di essere dimenticata. */
    fun due(p: Progress, day: Int): List<Metric> = p.memory.filter { (m, x) -> x.due <= day && m in p.pool }.entries.sortedBy { Fsrs.retrievability(it.value, day) }.map { it.key }

    /** Le nuove di oggi, nell'ordine in cui si incontrano nel viaggio. */
    fun fresh(p: Progress, day: Int): List<Metric> {
        val left = NEW_A_DAY - p.memory.values.count { it.first == day }
        return Metric.entries.filter { it in p.pool && it !in p.memory }.take(maxOf(0, left))
    }

    fun queue(p: Progress, day: Int): List<Metric> = due(p, day) + fresh(p, day)

    /** Se non c'è nulla in scadenza: le più vicine a essere dimenticate. */
    fun extra(p: Progress, day: Int): List<Metric> = Metric.entries.filter { it in p.pool && it in p.memory }.sortedBy { Fsrs.retrievability(p.memory.getValue(it), day) }.take(EXTRA)

    /** Tra quanti giorni c'è qualcosa da ripassare; null se non si è ancora studiato nulla. */
    fun next(p: Progress, day: Int): Int? = p.memory.filterKeys { it in p.pool }.values.minOfOrNull { it.due }?.let { maxOf(0, it - day) }
}
