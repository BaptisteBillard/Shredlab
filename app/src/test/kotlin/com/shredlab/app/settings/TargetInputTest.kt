package com.shredlab.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TargetInputTest {
    @Test
    fun aPlausibleWholeNumberIsRead() {
        assertEquals(2400, parseTargetKcal(" 2400 "))
        assertEquals(500, parseTargetKcal("500"))
        assertEquals(10_000, parseTargetKcal("10000"))
    }

    @Test
    fun anythingElseIsRefused() {
        listOf("", "abc", "2400,5", "-2400", "499", "10001", "99999999999").forEach {
            assertNull(it, parseTargetKcal(it))
        }
    }
}
