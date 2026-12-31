package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Metric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NudgeTest {
    private val day = 20270101
    private val epoch = 20819
    private val on = Progress(seen = Metric.entries.toSet(), stars = (1..10).associate { "1-$it" to 3 }, lastOpen = epoch - 1, settings = Settings(dailyReminder = true))

    @Test
    fun `la sfida si ricorda solo se non e stata aperta`() {
        assertEquals(Nudge(true, 0), Nudge.of(on, day, epoch))
        assertNull("Spento", Nudge.of(on.copy(settings = Settings()), day, epoch))
        assertNull("Vinta", Nudge.of(on.copy(daily = mapOf(day to DailyResult(60, 1, true))), day, epoch))
        assertNull("Persa", Nudge.of(on.copy(daily = mapOf(day to DailyResult(300, 3, false))), day, epoch))
        assertNull("La sfida non c'e ancora", Nudge.of(Progress(settings = Settings(dailyReminder = true)), day, epoch))
    }

    @Test
    fun `chi non torna riceve sempre meno avvisi, poi nessuno`() {
        val days = (0..60).filter { Nudge.of(on.copy(lastOpen = epoch - it), day, epoch) != null }
        assertEquals(listOf(0, 1, 2, 3, 5, 7, 14), days)
    }

    @Test
    fun `le scelte si salvano`() {
        val p = on.copy(settings = on.settings.copy(reminderOffered = true))
        assertEquals(p.settings, Codec.progress(Codec.encode(p)).settings)
        assertEquals(p.lastOpen, Codec.progress(Codec.encode(p)).lastOpen)
    }
}
