package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Metric
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyTest {
    /** 120 storie di ripassi calcolate con py-fsrs, la libreria ufficiale. */
    @Test
    fun `FSRS-6 coincide con la libreria di riferimento`() {
        val stories = Json.parseToJsonElement(checkNotNull(javaClass.getResource("/golden_fsrs.json")).readText()).jsonArray
        assertEquals(120, stories.size)
        for (story in stories) {
            var m: Memory? = null
            var day = 1000
            for (step in story.jsonArray) {
                val (gap, g, s, d, wait) = step.jsonArray.map { it.jsonPrimitive.double }
                day += gap.toInt()
                m = Fsrs.review(m, Grade.entries[g.toInt() - 1], day)
                assertEquals("stabilità", s, m.stability, 1e-9 * maxOf(1.0, s))
                assertEquals("difficoltà", d, m.difficulty, 1e-9)
                // Dopo un errore la scheda torna subito, invece che dopo un giorno.
                if (g > 1) assertEquals("intervallo", wait.toInt(), m.due - day)
                else assertEquals(day, m.due)
            }
        }
    }

    @Test
    fun `alla scadenza la probabilita di ricordare e circa il novanta per cento`() {
        for (g in listOf(Grade.GOOD, Grade.EASY)) {
            var m = Fsrs.review(null, g, 0)
            repeat(6) {
                assertEquals(0.9, Fsrs.retrievability(m, m.due), 0.03)
                assertEquals(1.0, Fsrs.retrievability(m, m.last), 1e-9)
                m = Fsrs.review(m, g, m.due)
            }
            assertTrue("Gli intervalli si allungano", m.due - m.last > 60)
        }
    }

    @Test
    fun `la coda parte dalle schede piu a rischio e limita le nuove`() {
        val seen = Metric.PLAYED.take(20).toSet()
        var p = Progress(seen = seen)
        assertEquals(Study.NEW_A_DAY, Study.queue(p, 100).size)
        assertEquals(Metric.EDGES, Study.queue(p, 100).first())
        for (m in Study.queue(p, 100)) p = p.studied(m, if (m == Metric.EDGES) Grade.HARD else Grade.EASY, 100)
        assertTrue("Finite le nuove di oggi", Study.queue(p, 100).isEmpty())
        assertEquals(1, Study.next(p, 100))
        assertEquals("Il giorno dopo tornano la più fragile e altre nuove", Metric.EDGES, Study.queue(p, 101).first())
        assertEquals(1 + Study.NEW_A_DAY, Study.queue(p, 101).size)
        assertTrue(Metric.EDGES in p.studied(Metric.EDGES, Grade.GOOD, 101).known)
        assertTrue(Metric.EDGES !in p.studied(Metric.EDGES, Grade.AGAIN, 101).known)
        assertEquals(p, Codec.progress(Codec.encode(p)))
    }

    @Test
    fun `le schede da leggere si aprono con la misura che le precede`() {
        val p = Progress(seen = setOf(Metric.HOMOPHILY))
        assertTrue(Metric.CONFORMITY in p.pool)
        assertTrue(Metric.WEIGHTED !in p.pool)
        assertTrue("Non si giocano mai", Metric.entries.filter { it.note }.none { it in Content.tutorials })
        for (m in Metric.entries.filter { it.note }) assertEquals("$m", m.world, m.opener.world)
        assertEquals(Metric.entries.toSet(), Progress(seen = Metric.PLAYED.toSet()).pool)
    }

    @Test
    fun `le domande hanno una sola risposta giusta e opzioni diverse`() {
        val kinds = mutableSetOf<Ask>()
        for (language in listOf("it", "en")) {
            val cards = Content.flashcards(language)
            val all = Metric.entries.toSet()
            for (m in Metric.entries) for (seed in 1..12) {
                val q = checkNotNull(Quiz.question(m, all, cards, seed) { "Titolo" })
                kinds += q.ask
                assertEquals("$m", Quiz.OPTIONS, q.size)
                if (q.ask == Ask.SYMBOL) {
                    assertEquals("$m", Quiz.OPTIONS, q.meanings.toSet().size)
                    assertTrue(cards.getValue(m).legend.any { it.first == q.symbol && it.second == q.meanings[q.right] })
                } else {
                    assertEquals(m, q.options[q.right])
                    assertEquals(Quiz.OPTIONS, q.options.toSet().size)
                    if (q.ask == Ask.FORMULA || q.ask == Ask.NAME_OF_FORMULA) assertEquals("$m: due formule uguali", 1, q.options.count { cards.getValue(it).formula == cards.getValue(m).formula })
                }
                assertEquals(q, Quiz.question(m, all, cards, seed) { "Titolo" })
            }
        }
        assertEquals(Ask.entries.toSet(), kinds)
        assertEquals("Con una scheda sola si chiedono solo i simboli", setOf(Ask.SYMBOL), (1..9).map { Quiz.question(Metric.EDGES, setOf(Metric.EDGES), Content.flashcards, it) { "" }!!.ask }.toSet())
        val simple = Content.flashcards.getValue(Metric.K_CORE).simple
        assertNotEquals("Se il testo contiene il nome non si usa", Ask.NAME, (1..40).map { s -> Quiz.question(Metric.K_CORE, Metric.entries.toSet(), Content.flashcards, s) { simple }!!.ask }.first { it == Ask.NAME || s(it) })
    }

    private fun s(a: Ask) = a != Ask.NAME
}
