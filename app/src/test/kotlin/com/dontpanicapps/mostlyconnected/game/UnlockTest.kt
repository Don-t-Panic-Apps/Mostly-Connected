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
        assertEquals(emptyList<Unlock>(), Unlock.between(solved(5), solved(6)).filterIsInstance<Unlock.World>())
        assertEquals(listOf(Unlock.World(2)), Unlock.between(solved(6), solved(7)).filterIsInstance<Unlock.World>())
        assertEquals(listOf(1), solved(6).openWorlds)
        assertEquals(2 to 1, solved(6).nextWorld)
        assertEquals(3 to 7, solved(7).nextWorld)
        assertEquals(null, solved(200).nextWorld)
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
        assertEquals(p.fresh, Codec.progress(Codec.progress(p)).fresh)
        assertEquals(setOf("card:deg"), p.seen(Unlock.WORLD).fresh)
    }
}
