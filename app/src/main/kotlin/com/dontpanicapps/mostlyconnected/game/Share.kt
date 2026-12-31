package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Generator
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Shape
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.CRC32

/** Com'è andato un livello di una raccolta. Dopo la prima vittoria non cambia più. */
data class Attempt(val won: Boolean = false, val seconds: Int = 0, val tries: Int = 0, val hints: Int = 0) {
    fun then(s: GameState): Attempt = if (won) this else Attempt(
        s.status == Status.WON, seconds + s.elapsed.toInt(), tries + Game.ATTEMPTS - s.attemptsLeft + (if (s.status == Status.WON) 1 else 0), hints + s.hintsUsed,
    )
}

/** Il risultato ricevuto da un giocatore. */
data class Report(val name: String, val results: List<Attempt>) {
    val won get() = results.count { it.won }
}

/** Una lista di livelli da condividere. [mine] se l'ha creata chi usa il telefono. */
data class Pack(
    val title: String,
    val levels: List<Level>,
    /** Chi la riceve può rimandare il risultato. */
    val report: Boolean = false,
    val mine: Boolean = false,
    val results: Map<Int, Attempt> = emptyMap(),
    val received: List<Report> = emptyList(),
) {
    /** Dipende solo dal contenuto: la stessa raccolta ricevuta due volte resta una. */
    val id: String by lazy { Share.fingerprint(this) }
    val won get() = results.values.count { it.won }

    companion object {
        const val MAX_LEVELS = 20
        const val MAX_TITLE = 40
        const val MAX_NAME = 30
        /** Raccolte tenute sul telefono. */
        const val KEPT = 60
        const val MAX_REPORTS = 200
        fun clean(s: String, max: Int) = s.filter { !it.isISOControl() }.replace(Regex("\\s+"), " ").trim().take(max)
    }
}

/** Ciò che può arrivare da un link o da un QR. */
sealed interface Received {
    data class Levels(val pack: Pack) : Received
    data class Result(val packId: String, val report: Report) : Received
    /** Fatta con una versione più recente dell'app. */
    data object Newer : Received
    data object Broken : Received
}

/** Livelli creati nel laboratorio. */
object Workshelf {
    const val MAX_RULES = 6
    const val KEPT = 60
    private val WITHIN = 3..10

    /** Un livello dalla rete disegnata: la rete stessa è la soluzione. */
    fun level(shape: Shape, edges: List<Edge>, rules: List<Constraint>, spare: Int): Level {
        val level = Level("", shape, minOf(shape.allowedEdges.size, edges.size + spare), rules.sortedBy { it.type.ordinal }, edges.sortedWith(compareBy({ it.u }, { it.v })))
        return level.copy(id = "own-" + Share.fingerprint(Pack("", listOf(level))))
    }

    fun isOwn(level: Level) = level.id.startsWith("own-")
    /** Una rete vuota, una catena o una stella bastano già. */
    fun isTooEasy(level: Level) = Generator.isTrivial(level)

    /** Un livello arrivato da fuori non si dà per buono: deve essere piccolo, con regole note, e la sua soluzione deve funzionare. */
    fun isValid(l: Level): Boolean = l.play == Play.BUILD && l.shape.n in WITHIN && l.constraints.size in 1..MAX_RULES &&
        l.solution.size in 1..l.maxEdges && l.maxEdges <= l.shape.allowedEdges.size && l.solution.toSet().size == l.solution.size &&
        l.solution.all { it in l.shape.allowedEdges } &&
        l.constraints.all { c -> c.type in Generator.typesFor(l.shape.kind) && (c.a == 0 || c.a in 1..l.shape.n) && (c.b == 0 || c.b in 1..l.shape.n) } &&
        runCatching { Checker.isSolved(Graph(l.shape, l.solution), l) }.getOrDefault(false)
}

/**
 * Il testo dei link: pochi byte in base64, così il QR resta leggibile. Prima un numero di versione, in fondo una somma di
 * controllo. Quella dei risultati scoraggia i ritocchi a mano, ma chi studia l'app può rifarla: non è una prova.
 */
object Share {
    const val BASE = "https://don-t-panic-apps.github.io/Mostly-Connected/apri/"
    const val SCHEME = "mostlyconnected"
    /** Cambia se i livelli del viaggio cambiano numero: gli identificativi vecchi indicherebbero altro. */
    private const val CAMPAIGN = 1
    private const val LEVELS = 1
    private const val RESULT = 2
    private const val MAX_BYTES = 4096

    fun link(pack: Pack) = BASE + "#" + encode(LEVELS, body(pack))
    fun link(pack: Pack, report: Report) = BASE + "#" + encode(RESULT, bytes {
        raw(pack.id.toLong(16), 4)
        text(report.name)
        number(report.results.size)
        for (r in report.results) { number(if (r.won) 1 else 0); number(r.seconds); number(r.tries); number(r.hints) }
    })

    fun fingerprint(pack: Pack): String = "%08x".format(crc(body(pack)))

    /** Cerca un link nel testo: chi lo riceve può averlo incollato con tutto il messaggio. */
    fun read(text: String): Received? {
        val code = Regex("(?:/apri/?|$SCHEME://apri/?)#([A-Za-z0-9_-]{8,6000})").find(text)?.groupValues?.get(1) ?: Regex("^\\s*([A-Za-z0-9_-]{12,6000})\\s*$").find(text)?.groupValues?.get(1) ?: return null
        return runCatching { decode(code) }.getOrDefault(Received.Broken)
    }

    private fun decode(code: String): Received {
        val all = Base64.getUrlDecoder().decode(code)
        require(all.size in 6..MAX_BYTES)
        val body = all.copyOfRange(0, all.size - 4)
        val sum = Reader(all.copyOfRange(all.size - 4, all.size)).raw(4)
        if (body[0].toInt() !in listOf(LEVELS, RESULT)) return if (sum == crc(body)) Received.Newer else Received.Broken
        require(sum == crc(body))
        val r = Reader(body.copyOfRange(1, body.size))
        return if (body[0].toInt() == LEVELS) levels(r) else Received.Result(
            "%08x".format(r.raw(4)),
            Report(Pack.clean(r.text(), Pack.MAX_NAME), List(r.number().also { require(it in 1..Pack.MAX_LEVELS) }) { Attempt(r.number() == 1, r.number(), r.number(), r.number()) }),
        )
    }

    private fun levels(r: Reader): Received {
        if (r.number() > CAMPAIGN) return Received.Newer
        val report = r.number() == 1
        val title = Pack.clean(r.text(), Pack.MAX_TITLE)
        val count = r.number().also { require(it in 1..Pack.MAX_LEVELS) }
        val levels = List(count) {
            if (r.number() == 0) r.number().let { Content.level("${it / 10}-${it % 10 + 1}") ?: return Received.Newer }
            else own(r) ?: return Received.Newer
        }
        require(levels.all { !Workshelf.isOwn(it) || Workshelf.isValid(it) })
        return Received.Levels(Pack(title, levels, report))
    }

    private fun own(r: Reader): Level? {
        val n = r.number()
        val directed = r.number() == 1
        fun set() = r.number().let { m -> (1..n).filter { m shr it and 1 == 1 }.toSet() }
        val shape = Shape(n, directed, set(), set())
        val spare = r.number()
        val edges = shape.allowedEdges.let { all -> val bits = r.bytes((all.size + 7) / 8); all.filterIndexed { i, _ -> bits[i / 8].toInt() shr (i % 8) and 1 == 1 } }
        val rules = List(r.number().also { require(it in 1..Workshelf.MAX_RULES) }) {
            val key = r.text()
            val type = ConstraintType.entries.firstOrNull { it.key == key } ?: return null
            Constraint(type, r.number(), r.number(), r.number(), r.number(), r.number())
        }
        return Workshelf.level(shape, edges, rules, spare)
    }

    private fun body(p: Pack) = bytes {
        number(CAMPAIGN)
        number(if (p.report) 1 else 0)
        text(p.title)
        number(p.levels.size)
        for (l in p.levels) {
            if (l.id.isNotEmpty() && !Workshelf.isOwn(l)) {
                number(0)
                number(l.id.substringBefore('-').toInt() * 10 + l.id.substringAfter('-').toInt() - 1)
                continue
            }
            number(1)
            number(l.shape.n)
            number(if (l.shape.directed) 1 else 0)
            number(l.shape.sideA.fold(0) { m, i -> m or (1 shl i) })
            number(l.shape.typeB.fold(0) { m, i -> m or (1 shl i) })
            number(l.maxEdges - l.solution.size)
            val all = l.shape.allowedEdges
            val bits = ByteArray((all.size + 7) / 8)
            all.forEachIndexed { i, e -> if (e in l.solution) bits[i / 8] = (bits[i / 8].toInt() or (1 shl i % 8)).toByte() }
            out.write(bits)
            number(l.constraints.size)
            for (c in l.constraints) { text(c.type.key); for (x in listOf(c.a, c.b, c.v, c.p, c.q)) number(x) }
        }
    }

    private fun encode(kind: Int, body: ByteArray): String {
        val all = byteArrayOf(kind.toByte()) + body
        return Base64.getUrlEncoder().withoutPadding().encodeToString(all + bytes { raw(crc(all), 4) })
    }

    private fun crc(b: ByteArray): Long = CRC32().run { update("Ed".toByteArray()); update(b); value }

    private class Writer { val out = ByteArrayOutputStream()
        /** Numeri piccoli in un byte solo. */
        fun number(x: Int) { require(x >= 0); var v = x; while (v > 127) { out.write(v and 127 or 128); v = v ushr 7 }; out.write(v) }
        fun raw(x: Long, size: Int) { for (i in size - 1 downTo 0) out.write((x shr 8 * i and 255).toInt()) }
        fun text(s: String) = s.toByteArray().let { number(it.size); out.write(it) }
    }

    private fun bytes(write: Writer.() -> Unit): ByteArray = Writer().apply(write).out.toByteArray()

    private class Reader(b: ByteArray) {
        private val input = ByteArrayInputStream(b)
        fun byte() = input.read().also { require(it >= 0) { "Testo incompleto" } }
        fun number(): Int { var v = 0L; var shift = 0; while (true) { val b = byte(); v = v or ((b and 127).toLong() shl shift); if (b < 128) break; shift += 7; require(shift < 35) }; require(v <= Int.MAX_VALUE); return v.toInt() }
        fun raw(size: Int): Long { var v = 0L; repeat(size) { v = v shl 8 or byte().toLong() }; return v }
        fun bytes(size: Int) = ByteArray(size) { byte().toByte() }
        fun text(): String = number().let { require(it <= 200); String(bytes(it)) }
    }
}
