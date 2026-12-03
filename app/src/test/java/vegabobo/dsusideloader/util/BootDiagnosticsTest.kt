package vegabobo.dsusideloader.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BootDiagnosticsTest {
    @Test
    fun reportsGuestMountErrorWithItsSourceAndIgnoresRoutineMessages() {
        val port = """
            --- Port file: /metadata/gsi/sample_boot.log ---
            mounted system image
            --- Port file: /metadata/gsi/sample_probe_report.txt ---
            UserdataGSI: unformatted/mount err (Invalid argument)
        """.trimIndent()
        assertEquals(
            listOf("sample_probe_report.txt: UserdataGSI: unformatted/mount err (Invalid argument)"),
            BootDiagnostics.failureEvidence(port, "", "", ""),
        )
        assertEquals(emptyList<String>(), BootDiagnostics.failureEvidence("SwitchRoot complete", "", "", ""))
    }

    @Test
    fun archiveReturnsNewestReadableKernelRecord() {
        val output = """
            Drop box contents: 3 entries
            Searching for: SYSTEM_LAST_KMSG

            =========================================
            2026-12-02 09:00:00 SYSTEM_LAST_KMSG (text, 16 bytes)
            Old kernel log

            =========================================
            2026-12-03 10:00:00 SYSTEM_LAST_KMSG (compressed text, 26 bytes)
            Latest kernel log
            Another line

            =========================================
            2026-12-03 10:01:00 SYSTEM_LAST_KMSG (contents lost)
        """.trimIndent()

        assertEquals(
            "2026-12-03 10:00:00 SYSTEM_LAST_KMSG (compressed text, 26 bytes)\nLatest kernel log\nAnother line",
            BootDiagnostics.latestArchivedKernelRecord(output),
        )
    }

    @Test
    fun archiveIgnoresMissingAndUnreadableRecords() {
        val empty = "Searching for: SYSTEM_LAST_KMSG\n\n(No entries found.)"
        val unreadable = """
            2026-12-03 10:00:00 SYSTEM_LAST_KMSG (text, 26 bytes)
            *** java.io.IOException
        """.trimIndent()

        assertEquals("", BootDiagnostics.latestArchivedKernelRecord(empty))
        assertEquals("", BootDiagnostics.latestArchivedKernelRecord(unreadable))
    }
}
