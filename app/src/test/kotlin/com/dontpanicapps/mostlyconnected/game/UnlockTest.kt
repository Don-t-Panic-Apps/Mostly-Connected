package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Metric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cosa si annuncia, e quando. */
class UnlockTest {
    private fun solved(n: Int) = Progress(stars = Content.levels.take(n).associate { it.id to 1 }, seen = Content.levels.take(n).flatMap { it.metrics }.toSet())

    @Test
    fun `un mondo si annuncia quando si apre, non prima`() {
        assertEquals(emptyList<Unlock>(), Unlock.between(solved(8), solved(9)).filterIsInstance<Unlock.World>())
        assertEquals(listOf(Unlock.World(2)), Unlock.between(solved(9), solved(10)).filterIsInstance<Unlock.World>())
        assertEquals(listOf(1), solved(9).openWorlds)
        assertEquals(2 to 1, solved(9).nextWorld)
        assertEquals(3 to 10, solved(10).nextWorld)
        // Chi aveva già cominciato un mondo con la regola di prima non lo perde.
        val started = solved(7).let { it.copy(stars = it.stars + ("2-1" to 1)) }
        assertEquals(listOf(1, 2), started.openWorlds)
        assertEquals(null, solved(280).nextWorld)
    }

    @Test
    fun `schede, modi di giocare e laboratorio`() {
        assertEquals(listOf(Unlock.Card(Metric.EDGES)), Unlock.between(Progress(), Progress(seen = setOf(Metric.EDGES))))
        val basics = Metric.entries.filter { it.world == 1 }.toSet()
        assertTrue(Unlock.Daily in Unlock.between(Progress(seen = basics - Metric.DENSITY), Progress(seen = basics)))
        assertTrue(Unlock.Tool(LabTool.OPINIONS) in Unlock.between(Progress(seen = setOf(Metric.VOTER)), Progress(seen = setOf(Metric.VOTER, Metric.MAJORITY))))
        assertTrue(Unlock.Board(BoardStyle.DOTS) in Unlock.between(solved(14), solved(15)))
        // Lo sblocco di prova non annuncia tutto insieme.
        assertEquals(emptyList<Unlock>(), Unlock.between(Progress(), Progress(unlockAll = true)))
    }

    @Test
    fun `le novita non viste si conservano`() {
        val p = Progress(fresh = setOf("world:2", "card:deg"))
        assertEquals(p.fresh, Codec.progress(Codec.encode(p)).fresh)
        assertEquals(setOf("card:deg"), p.seen(Unlock.WORLD).fresh)
    }
}
