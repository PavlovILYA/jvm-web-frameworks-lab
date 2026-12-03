package dev.jvm.lab.contracts

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DelayTest {
    @Test fun `default and inclusive bounds`() {
        assertEquals(1000L, parseDelay(null))
        assertEquals(0L, parseDelay("0"))
        assertEquals(10000L, parseDelay("10000"))
    }
    @Test fun `malformed and out of range values are rejected`() {
        listOf("", "-1", "10001", "1.5", "hello", "99999999999999999999").forEach {
            assertThrows(IllegalArgumentException::class.java) { parseDelay(it) }
        }
    }
}
