package com.spendly.app.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AllowanceAmountTest {
    @Test
    fun parsesMinorUnitsExactly() {
        assertEquals(1L, allowanceAmount("0.01"))
        assertEquals(1200L, allowanceAmount("12"))
        assertEquals(1230L, allowanceAmount(" 12.3 "))
        assertEquals(Long.MAX_VALUE, allowanceAmount("92233720368547758.07"))
        assertEquals("12.03", allowanceInput(1203))
        assertEquals("12", allowanceInput(1200))
    }

    @Test
    fun rejectsInvalidAmounts() {
        listOf("", "0", "0.00", "-1", "1e2", "1,000", ".", ".50", "1.", "1.001",
            "92233720368547758.08", "9223372036854775808").forEach {
            assertNull(it, allowanceAmount(it))
        }
    }
}
