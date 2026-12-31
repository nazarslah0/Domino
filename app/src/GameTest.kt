package com.example.dominoscore

import org.junit.Assert.*
import org.junit.Test

class GameTest {
    @Test fun addSubtractRemove() {
        val g = Game(listOf("أ", "ب"))
        assertNull(g.add(0, "40", false, 0))
        assertNull(g.add(0, "25", false, 0))
        assertNull(g.add(0, "20", true, 0))
        assertEquals(45, g.score(0))
        assertEquals(0, g.score(1))
        assertNull(g.remove(2))
        assertEquals(65, g.score(0))
    }

    @Test fun rejectsBadInput() {
        val g = Game(listOf("أ", "ب"))
        for (s in listOf("", "0", "-5", "x", "99999999999")) assertNotNull(g.add(0, s, false, 0))
        assertNotNull(g.add(0, "1", true, 0))
    }
}
