package com.example

import com.example.engine.ApkBinaryEngine
import com.example.model.CorruptionMode
import com.example.model.TargetScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExampleUnitTest {

    private fun buildSyntheticApkFile(dir: File, name: String = "sample.apk"): File {
        val file = File(dir, name)
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("AndroidManifest.xml"))
            zos.write(byteArrayOf(0x03, 0x00, 0x08, 0x00, 0x20, 0x00, 0x00, 0x00))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("classes.dex"))
            val dex = ByteArray(256)
            "dex\n035\u0000".toByteArray(Charsets.US_ASCII).copyInto(dex, 0)
            zos.write(dex)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("resources.arsc"))
            zos.write(ByteArray(128) { (it % 256).toByte() })
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("META-INF/MANIFEST.MF"))
            zos.write("Manifest-Version: 1.0\nCreated-By: HexSplit Lab\n".toByteArray())
            zos.closeEntry()
        }
        file.writeBytes(baos.toByteArray())
        return file
    }

    @Test
    fun `inspects valid apk with 100 integrity score`() {
        val tempDir = kotlin.io.path.createTempDirectory("hexsplit_test").toFile()
        try {
            val apk = buildSyntheticApkFile(tempDir)
            val report = ApkBinaryEngine.inspectApk(apk, apk, 0)
            assertTrue(report.validZipContainer)
            assertTrue(report.hasManifest)
            assertTrue(report.hasDex)
            assertEquals(1, report.dexCount)
            assertEquals(1, report.signatureEntries)
            assertEquals(100, report.integrityScore)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `corrupts apk across all modes and detects byte diffs`() {
        val tempDir = kotlin.io.path.createTempDirectory("hexsplit_fuzz").toFile()
        try {
            val clean = buildSyntheticApkFile(tempDir, "clean.apk")
            for (mode in CorruptionMode.entries) {
                val corrupted = File(tempDir, "corrupt_${mode.name}.apk")
                val outcome = ApkBinaryEngine.corruptApk(
                    sourceFile = clean,
                    targetFile = corrupted,
                    mode = mode,
                    scope = TargetScope.CLASSES_DEX,
                    intensityPercent = 40,
                    seed = 1337L
                )
                assertTrue("Expected mutated bytes for $mode", outcome.bytesMutated > 0)
                val (diffs, len) = ApkBinaryEngine.compareFiles(clean, corrupted)
                assertTrue("Expected file diffs for $mode", diffs > 0)
                assertTrue(len > 0)

                val report = ApkBinaryEngine.inspectApk(corrupted, clean, outcome.firstMutatedOffset)
                assertTrue("Expected integrity drop for $mode", report.integrityScore < 100)
                assertFalse(report.hexRows.isEmpty())
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `real-time in-memory corruption stream degrades subsystem health progressively`() {
        val tempDir = kotlin.io.path.createTempDirectory("hexsplit_stream").toFile()
        try {
            val cleanFile = buildSyntheticApkFile(tempDir, "stream.apk")
            val cleanBytes = cleanFile.readBytes()
            var liveBytes = cleanBytes.copyOf()

            val initial = ApkBinaryEngine.inspectBytes(liveBytes, "stream.apk", cleanBytes, 0, cleanFile)
            assertTrue(initial.subsystemHealth.containerOk)
            assertTrue(initial.subsystemHealth.dexOk)

            // Simulate 3 real-time corruption pulses targeting DEX and ZIP headers
            val scopes = listOf(TargetScope.CLASSES_DEX, TargetScope.SIGNATURE_META, TargetScope.ZIP_HEADERS)
            scopes.forEachIndexed { idx, scope ->
                val res = ApkBinaryEngine.corruptBytes(
                    bytes = liveBytes,
                    mode = CorruptionMode.HEADER_MANGLE,
                    scope = scope,
                    intensityPercent = 45,
                    seed = 200L + idx
                )
                liveBytes = res.mutatedBytes
                val report = ApkBinaryEngine.inspectBytes(liveBytes, "stream.apk", cleanBytes, res.outcome.firstMutatedOffset)
                assertTrue(report.totalMutatedSampleBytes > 0)
                if (scope == TargetScope.ZIP_HEADERS) {
                    assertFalse(report.subsystemHealth.containerOk)
                }
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
