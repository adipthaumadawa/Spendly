package com.spendly.app.ui.screens.ledger

import org.junit.Assert.assertEquals
import org.junit.Test

class GroupedAmountLinesTest {
    @Test
    fun keepsWesternDigitGroupsAndFractionIntact() {
        assertEquals(listOf("Rs. 8,641,", "975,320,", "864,197.54"),
            groupedAmountLines("Rs. 8,641,975,320,864,197.54", ',') { it.length <= 11 })
    }

    @Test
    fun keepsIndianDigitGroupsAndLocalizedPrefixIntact() {
        assertEquals(listOf("ரூ. -8,64,", "19,75,32,", "08,64,", "197.54"),
            groupedAmountLines("ரூ. -8,64,19,75,32,08,64,197.54", ',') { it.length <= 10 })
    }

    @Test
    fun keepsLocaleSpecificSeparatorsAndDoesNotSplitAnUngroupedNumber() {
        assertEquals(listOf("Rs. 8\u202f", "641\u202f", "975,54"),
            groupedAmountLines("Rs. 8\u202f641\u202f975,54", '\u202f') { it.length <= 8 })
        assertEquals(listOf("Rs. -197.54"), groupedAmountLines("Rs. -197.54", ',') { false })
    }
}
