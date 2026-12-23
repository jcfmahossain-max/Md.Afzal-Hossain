package com.example

import com.example.data.model.LedgerSnapshot
import com.example.data.model.WorkerSummary
import com.example.util.BengaliFormat
import com.example.util.ExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerLogicTest {

    @Test
    fun bangladeshiGroupingAndBengaliDigits() {
        assertEquals("৳ ০", BengaliFormat.formatBdt(0.0))
        assertEquals("৳ ১,২৫০", BengaliFormat.formatBdt(1250.0))
        assertEquals("৳ ১২,৩৪,৫৬৭", BengaliFormat.formatBdt(1234567.0))
        assertEquals("৪৫.৫০%", BengaliFormat.formatPercentBn(45.5, 2))
    }

    @Test
    fun parseAmountSupportsBengaliAndEnglishDigits() {
        assertEquals(0.0, BengaliFormat.parseAmount("")!!, 0.001)
        assertEquals(1500.0, BengaliFormat.parseAmount("১৫০০")!!, 0.001)
        assertEquals(2500.0, BengaliFormat.parseAmount("৳ 2,500")!!, 0.001)
        assertNull(BengaliFormat.parseAmount("-50"))
        assertNull(BengaliFormat.parseAmount("abc"))
    }

    @Test
    fun dateParsingValidatesCalendarDates() {
        assertEquals("2026-12-31", BengaliFormat.parseUserDateToIso("31/12/2026"))
        assertEquals("2026-12-31", BengaliFormat.parseUserDateToIso("৩১/১২/২০২৬"))
        assertEquals("2026-01-05", BengaliFormat.parseUserDateToIso("5-1-2026"))
        assertNull(BengaliFormat.parseUserDateToIso("31/02/2026"))
        assertNull(BengaliFormat.parseUserDateToIso("not-a-date"))
    }

    @Test
    fun snapshotTotalsAndRecoveryRateMatchSpec() {
        val dates = listOf("2026-12-17", "2026-12-20")
        val workers = listOf(
            WorkerSummary(1, "মোঃ এনামুল হক", 10000.0, mapOf("2026-12-17" to 3000.0, "2026-12-20" to 2000.0), 0),
            WorkerSummary(2, "দীপক কুমার", 5000.0, mapOf("2026-12-17" to 6000.0), 1), // over-collected caps remaining at 0
        )
        val snap = LedgerSnapshot(dates = dates, workers = workers)
        assertEquals(15000.0, snap.totalOpening, 0.001)
        assertEquals(11000.0, snap.totalCollected, 0.001)
        assertEquals(4000.0, snap.totalRemaining, 0.001)
        assertEquals(0.0, workers[1].balanceFor(dates), 0.001)
        assertEquals(9000.0, snap.dateTotal("2026-12-17"), 0.001)
        assertEquals(2000.0, snap.dateTotal("2026-12-20"), 0.001)
    }

    @Test
    fun csvIncludesBomAndHeaders() {
        val snap = LedgerSnapshot(
            dates = listOf("2026-12-17"),
            workers = listOf(WorkerSummary(1, "সুকুমার কর্মকার", 1000.0, mapOf("2026-12-17" to 250.0), 0)),
        )
        val csv = ExportHelper.buildCsv(snap)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("কর্মীর নাম"))
        assertTrue(csv.contains("সুকুমার কর্মকার"))
        assertTrue(csv.contains("17/12/2026"))
        assertTrue(csv.contains("250"))
    }
}
