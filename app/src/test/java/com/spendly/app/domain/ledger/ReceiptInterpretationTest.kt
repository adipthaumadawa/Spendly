package com.spendly.app.domain.ledger

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ReceiptInterpretationTest {
    private val today = LocalDate.of(2026, 12, 6)

    @Test
    fun recognizesGrandTotalMerchantAndDateWithoutUsingPaymentOrTax() {
        val receipt = read("""
            TAX INVOICE
            SAMPLE CAFE
            Date: 2026-11-24 14:16
            Lunch 1,000.00
            Subtotal 1,000.00
            Total VAT 200.05
            Grand total LKR 1,200.05
            Card paid 2,000.00
            Change 799.95
        """)
        assertEquals(listOf(120005L), receipt.totals)
        assertNull(receipt.totalIssue)
        assertEquals("SAMPLE CAFE", receipt.merchant)
        assertEquals(LocalDate.of(2026, 11, 24), receipt.date)
    }

    @Test
    fun recognizesSingleColumnReceiptWithLabeledTotal() {
        val receipt = read("""
            TEST MART
            Tea 120.00
            Bread 220.00
            Subtotal 340.00
            Grand total LKR 340.00
        """)
        assertEquals(listOf(34000L), receipt.totals)
        assertNull(receipt.totalIssue)
    }

    @Test
    fun associatesTwoColumnGrandTotalByBoundingBoxWhenFlattenedColumnsSeparate() {
        val text = "TEST MART\nTea\nBread\nSubtotal\nGrand total\n120.00\n220.00\n340.00\n340.00"
        val lines = listOf(
            ocr("TEST MART", 20, 10, 180, 32),
            ocr("Tea", 20, 60, 70, 82), ocr("120.00", 300, 60, 390, 82),
            ocr("Bread", 20, 95, 90, 117), ocr("220.00", 300, 95, 390, 117),
            ocr("Subtotal", 20, 140, 120, 162), ocr("340.00", 300, 140, 390, 162),
            ocr("Grand total", 20, 175, 165, 197), ocr("340.00", 300, 175, 390, 197)
        )
        val receipt = interpretReceipt(text, today, lines)
        assertEquals(listOf(34000L), receipt.totals)
        assertNull(receipt.totalIssue)
        assertEquals("TEST MART", receipt.merchant)
    }

    @Test
    fun twoColumnMerchantUsesHeaderInsteadOfFirstPurchasedItem() {
        val receipt = interpretReceipt(
            "Tea\n120.00\nTEST MART\nBread\n220.00\nGrand total\n340.00",
            today,
            listOf(
                ocr("TEST MART", 20, 10, 180, 32),
                ocr("Tea", 20, 60, 70, 82), ocr("120.00", 300, 60, 390, 82),
                ocr("Bread", 20, 95, 90, 117), ocr("220.00", 300, 95, 390, 117),
                ocr("Grand total", 20, 140, 165, 162), ocr("340.00", 300, 140, 390, 162)
            )
        )
        assertEquals("TEST MART", receipt.merchant)
        assertEquals(listOf(34000L), receipt.totals)
    }

    @Test
    fun itemNameWithAlignedPriceIsNotSuggestedAsMerchantWithoutHeader() {
        val receipt = interpretReceipt(
            "Tea\n120.00\nGrand total\n120.00",
            today,
            listOf(ocr("Tea", 20, 60, 70, 82), ocr("120.00", 300, 60, 390, 82),
                ocr("Grand total", 20, 100, 165, 122), ocr("120.00", 300, 100, 390, 122))
        )
        assertNull(receipt.merchant)
        assertEquals(listOf(12000L), receipt.totals)
    }

    @Test
    fun doesNotAssociateAnAmountFromAnotherRowWithTheTotalLabel() {
        val receipt = interpretReceipt(
            "TEST MART\nGrand total\n340.00",
            today,
            listOf(ocr("TEST MART", 20, 10, 180, 32), ocr("Grand total", 20, 100, 160, 122),
                ocr("340.00", 300, 160, 390, 182))
        )
        assertTrue(receipt.totals.isEmpty())
        assertEquals(ReceiptTotalIssue.Invalid, receipt.totalIssue)
    }

    @Test
    fun keepsMultipleAmountsOnTheSameTotalRowAmbiguous() {
        val receipt = interpretReceipt(
            "TEST MART\nTOTAL\n340.00\n350.00",
            today,
            listOf(ocr("TEST MART", 20, 10, 180, 32), ocr("TOTAL", 20, 100, 90, 122),
                ocr("340.00", 300, 100, 390, 122), ocr("350.00", 420, 100, 510, 122))
        )
        assertEquals(listOf(34000L, 35000L), receipt.totals)
        assertEquals(ReceiptTotalIssue.Ambiguous, receipt.totalIssue)
    }

    @Test
    fun ignoresTwoColumnSubtotalAndUsesGrandTotalRowOnly() {
        val receipt = interpretReceipt(
            "TEST MART\nSubtotal\nGrand total\n340.00\n355.00",
            today,
            listOf(ocr("TEST MART", 20, 10, 180, 32), ocr("Subtotal", 20, 100, 120, 122),
                ocr("340.00", 300, 100, 390, 122), ocr("Grand total", 20, 140, 165, 162),
                ocr("355.00", 300, 140, 390, 162))
        )
        assertEquals(listOf(35500L), receipt.totals)
        assertNull(receipt.totalIssue)
    }

    @Test
    fun acceptsWrappedAndRepeatedTotalsAndWholeRupeeSuffix() {
        val receipt = read("""
            Date: 25/11/2026
            AMOUNT PAYABLE
            Rs. 1,250/-
            NET TOTAL LKR 1250.00
        """)
        assertEquals(listOf(125000L), receipt.totals)
        assertNull(receipt.totalIssue)
        assertNull(receipt.merchant)
        assertEquals(LocalDate.of(2026, 11, 25), receipt.date)
    }

    @Test
    fun preservesCompetingTotalsForExplicitSelection() {
        val receipt = read("TOTAL 250.00\nBALANCE DUE Rs. 450.50")
        assertEquals(listOf(25000L, 45050L), receipt.totals)
        assertEquals(ReceiptTotalIssue.Ambiguous, receipt.totalIssue)
        assertEquals(ReceiptTotalIssue.Ambiguous, read("TOTAL 250.00 450.50").totalIssue)
        assertEquals(ReceiptTotalIssue.Ambiguous, read("TOTAL 250.00\nTOTAL 450.OO").totalIssue)
    }

    @Test
    fun doesNotDeriveMissingTotalsFromNonPayableLines() {
        val receipt = read("""
            SUBTOTAL 490.00
            TOTAL BEFORE TAX 480.00
            TOTAL DISCOUNT 50.00
            TOTAL VAT 12.00
            TOTAL PAID 500.00
            TOTAL ITEMS 5
            TAX 12.00
            CASH TENDERED 1000.00
            CHANGE 500.00
        """)
        assertTrue(receipt.totals.isEmpty())
        assertEquals(ReceiptTotalIssue.Missing, receipt.totalIssue)
    }

    @Test
    fun rejectsMalformedNonPositiveOverflowAndForeignAmounts() {
        listOf("-50.00", "0", "25,00", "250.123", "92233720368547758.08", "25O.50").forEach {
            val result = read("GRAND TOTAL Rs. $it")
            assertEquals(it, ReceiptTotalIssue.Invalid, result.totalIssue)
            assertTrue(result.totals.isEmpty())
        }
        assertEquals(ReceiptTotalIssue.Currency, read("USD\nTOTAL 250.00").totalIssue)
        assertEquals(ReceiptTotalIssue.Currency, read("TOTAL ₹250").totalIssue)
        assertEquals(listOf(Long.MAX_VALUE), read("TOTAL 92233720368547758.07").totals)
    }

    @Test
    fun leavesAmbiguousInvalidAndFutureDatesForTheUser() {
        listOf("05/06/2026", "2029-01-01", "2026-02-30", "23/11/26").forEach {
            assertNull(read("Date: $it\nTotal 250.00").date)
        }
        assertNull(read("DATE 2026-11-23\nDATE 2026-11-24\nTOTAL 200.50").date)
        assertNull(read("TOTAL 100").date)
    }

    private fun read(text: String) = interpretReceipt(text.trimIndent(), today)

    private fun ocr(text: String, left: Int, top: Int, right: Int, bottom: Int) =
        ReceiptOcrLine(text, left, top, right, bottom)
}
