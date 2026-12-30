package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {
    private fun type(keys: String) = keys.fold(Calculator()) { c, k -> c.press(k) }
    private fun result(keys: String) = type(keys).value?.let { "${it.p}/${it.q}" }

    @Test
    fun `conti esatti con le precedenze giuste`() {
        assertEquals("5/3", result("2×5÷6"))
        assertEquals("3/5", result("6÷(5×4÷2)"))
        assertEquals("7/1", result("1+2×3"))
        assertEquals("1/2", result("0.5"))
        assertEquals("-3/1", result("2−5"))
        assertEquals("Le parentesi aperte si chiudono da sole", "2/3", result("4÷(2×3"))
        assertEquals("Un segno in fondo si ignora", "4/1", result("4×"))
        assertEquals("2/1", result("10÷5"))
        assertEquals("Diviso si legge da sinistra", "1/1", result("8÷4÷2"))
    }

    @Test
    fun `divisione per zero e tasti fuori posto`() {
        assertEquals(null, result("5÷0"))
        assertTrue(type("5÷0").byZero)
        assertFalse(type("").byZero)
        assertEquals("", type("×÷)").text)
        assertEquals("L'ultimo segno sostituisce il precedente", "3×", type("3+×").text)
        assertEquals("1.5", type("1.5.").text)
        assertEquals("12", type("123⌫").text)
        assertEquals("", type("123C").text)
        assertTrue(type("9".repeat(200)).text.length <= 40)
    }

    @Test
    fun `uguale lascia continuare, e i numeri della rete si moltiplicano`() {
        assertEquals("5÷3", type("10÷6=").text)
        assertEquals("10/3", type("10÷6=×2").value!!.let { "${it.p}/${it.q}" })
        assertEquals("Una cifra dopo uguale ricomincia", "7", type("10÷6=7").text)
        assertEquals("2×5", type("2").insert(5).text)
        assertEquals("2×5÷6", type("2").insert(5).press('÷').insert(6).text)
        assertEquals("(1+2)×6", type("(1+2)").insert(6).text)
    }

    @Test
    fun `serve dal livello con la densita, non prima`() {
        assertEquals("1-5", Content.levels.first { Calculator.helps(it) }.id)
    }

    @Test
    fun `suggerimenti - una quota al giorno per mondo`() {
        var p = Progress()
        repeat(Progress.HINTS_A_DAY) { p = p.hintUsed(20270101, 1) }
        assertEquals(0, p.hintsLeft(20270101, 1))
        assertEquals("Gli altri mondi hanno la loro", Progress.HINTS_A_DAY, p.hintsLeft(20270101, 2))
        assertEquals("Anche sfida, serie e ripasso", Progress.HINTS_A_DAY, p.hintsLeft(20270101, 0))
        assertEquals("Il giorno dopo tornano", Progress.HINTS_A_DAY, p.hintsLeft(20270102, 1))
        assertEquals(mapOf(3 to 1), p.hintUsed(20270102, 3).hints)
        assertEquals(p.copy(calculatorSeen = true), Codec.progress(Codec.encode(p.copy(calculatorSeen = true))))
    }
}
