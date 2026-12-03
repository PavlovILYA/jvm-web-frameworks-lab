package dev.jvm.lab.contracts

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class QueryDelayTest {
    @Test fun `missing parameter defaults but names remain case sensitive`() {
        assertEquals(1000L, parseDelayQuery(null))
        assertEquals(1000L, parseDelayQuery("DelayMs=bad"))
        assertEquals(0L, parseDelayQuery("delayMs=0&DelayMs=bad"))
        assertEquals(0L, parseDelayQuery("%64elayMs=%30"))
    }
    @Test fun `bare empty duplicated and malformed delay parameters are rejected`() {
        listOf("delayMs", "delayMs=", "delayMs&delayMs=1", "delayMs=1&delayMs=2", "delayMs=bad", "delayMs=%").forEach {
            assertThrows(IllegalArgumentException::class.java) { parseDelayQuery(it) }
        }
    }
}
