package com.andreas.repbook.core.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class RestTimerTest {
    @Test
    fun `seconds left is counted from the end time and never below zero`() {
        assertEquals(90, RestTimer.secondsLeft(endsAt = 90_000, now = 0))
        assertEquals(1, RestTimer.secondsLeft(endsAt = 90_000, now = 89_001)) // rounded up
        assertEquals(0, RestTimer.secondsLeft(endsAt = 90_000, now = 90_000))
        // Two minutes in the background: still correct, no ticking needed.
        assertEquals(0, RestTimer.secondsLeft(endsAt = 90_000, now = 210_000))
    }
}
