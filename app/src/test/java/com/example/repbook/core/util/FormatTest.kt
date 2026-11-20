package com.example.repbook.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {
    @Test
    fun `weights and sets`() {
        assertEquals("14", Format.weight(14.0))
        assertEquals("12.5", Format.weight(12.5))
        assertEquals("", Format.weight(null))
        assertEquals("14×10", Format.set(14.0, 10))
        assertEquals("–×9", Format.set(null, 9))
    }

    @Test
    fun clock() {
        assertEquals("1:30", Format.clock(90))
        assertEquals("0:05", Format.clock(5))
    }

    @Test
    fun `parse accepts a comma as decimal point`() {
        assertEquals(12.5, Parse.weight("12,5")!!, 0.0)
        assertEquals(14.0, Parse.weight(" 14 ")!!, 0.0)
        assertNull(Parse.weight(""))
        assertNull(Parse.weight("abc"))
        assertEquals(10, Parse.reps("10"))
        assertNull(Parse.reps("1.5"))
    }
}
