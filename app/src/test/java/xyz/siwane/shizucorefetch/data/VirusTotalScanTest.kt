package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VirusTotalScanTest {
    private fun entry(url: String, status: String = "scanned", level: String = "clean", report: String = "https://www.virustotal.com/gui/file/abc") =
        """{"apkUrl":"$url","status":"$status","level":"$level","vtUrl":"$report",
            "engines":{"malicious":1,"suspicious":2,"harmless":3,"undetected":60,"total":66},"scannedAt":"2026-12-21T10:00:00Z"}"""

    private fun doc(vararg entries: String, version: Int = 1) = """{"schemaVersion":$version,"apps":[${entries.joinToString(",")}]}"""

    @Test fun parsesOnlyFinishedReports() {
        val r = VirusTotalScan.parse(doc(entry("https://a/1.apk"), entry("https://a/2.apk", status = "pending")))
        assertEquals(setOf("https://a/1.apk"), r.keys)
        val v = r.getValue("https://a/1.apk")
        assertEquals(3, v.flagged)
        assertEquals(66, v.total)
    }

    @Test fun rejectsUnknownLevelAndForeignReportLinks() {
        val r = VirusTotalScan.parse(doc(entry("https://a/1.apk", level = "weird"), entry("https://a/2.apk", report = "https://evil.example/x")))
        assertTrue(r.isEmpty())
    }

    @Test fun readsEngineDetections() {
        val withList = entry("https://a/1.apk").dropLast(1) + ""","detections":[{"engine":"Google","result":"Detected"}]}"""
        val r = VirusTotalScan.parse(doc(withList))
        assertEquals(listOf(VtDetection("Google", "Detected")), r.getValue("https://a/1.apk").detections)
    }

    @Test fun ignoresUnknownSchemaVersion() {
        assertTrue(VirusTotalScan.parse(doc(entry("https://a/1.apk"), version = 2)).isEmpty())
    }

    @Test fun lookupUsesFirstScannedUrlAndNeverGuesses() {
        val r = VirusTotalScan.parse(doc(entry("https://a/2.apk")))
        assertNull(VirusTotalScan.lookup(r, "", "https://a/1.apk"))
        assertEquals("clean", VirusTotalScan.lookup(r, "https://a/1.apk", "https://a/2.apk")?.level)
    }
}
