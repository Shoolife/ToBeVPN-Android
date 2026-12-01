package com.tobevpn.app.router

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeeneticModelsTest {

    @Test
    fun `the list has the 33 models of XKeen's table`() {
        // 10 aarch64 + 17 mipsel + 6 mips.
        assertEquals(33, KeeneticModels.count)
    }

    @Test
    fun `model numbers are read however they are typed`() {
        assertEquals("1610", KeeneticModels.parse("KN-1610"))
        assertEquals("1012", KeeneticModels.parse("nc 1012"))
        assertEquals("1810", KeeneticModels.parse(" 1810 "))
        assertEquals("1711", KeeneticModels.parse("kn1711"))
        assertNull(KeeneticModels.parse("KN-161"))
        assertNull(KeeneticModels.parse("Giga"))
        assertNull(KeeneticModels.parse("TP-1012"))
    }

    @Test
    fun `the model is shown with the label's prefix`() {
        assertEquals("NC-1012", KeeneticModels.label("nc 1012"))
        assertEquals("KN-1012", KeeneticModels.label("1012"))
        assertEquals("KN-1610", KeeneticModels.label("kn-1610"))
        assertNull(KeeneticModels.label("Giga"))
    }

    @Test
    fun `listed models get their family, others none`() {
        assertEquals(KeeneticModels.Arch.AARCH64, KeeneticModels.archOf("1012"))
        assertEquals(KeeneticModels.Arch.MIPSEL, KeeneticModels.archOf("1711"))
        assertEquals(KeeneticModels.Arch.MIPS, KeeneticModels.archOf("2410"))
        // Air and the first Extra are not in the list.
        assertNull(KeeneticModels.archOf("1610"))
        assertNull(KeeneticModels.archOf("1710"))
    }
}
