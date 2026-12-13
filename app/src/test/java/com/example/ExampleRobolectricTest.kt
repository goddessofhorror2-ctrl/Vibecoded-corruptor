package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.ApkBinaryEngine
import com.example.engine.ParallelSpaceManager
import com.example.model.CorruptionMode
import com.example.model.TabAccent
import com.example.model.TargetScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("HexSplit Lab", appName)
    }

    @Test
    fun `parallel space isolates cloned tabs and apk corruption mutates bytes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ParallelSpaceManager(context)

        val tab1 = manager.loadSelfApkIntoTab(
            manager.createEmptyTab("Test Tab 1", TabAccent.CYAN)
        )
        val report = tab1.report
        assertTrue(report != null)
        assertTrue(report!!.entries.isNotEmpty())
        assertEquals(100, report.integrityScore)

        val cloned = manager.cloneTab(tab1, "Clone Tab 2", TabAccent.CRIMSON)
        assertNotEquals(tab1.workspaceDirName, cloned.workspaceDirName)

        val corrupted = manager.corruptTab(
            tab = cloned,
            mode = CorruptionMode.HEADER_MANGLE,
            scope = TargetScope.ZIP_HEADERS,
            intensityPercent = 50,
            seed = 42L
        )
        assertTrue(corrupted.mutations.isNotEmpty())
        assertTrue(corrupted.report!!.integrityScore < 100)

        val diff = manager.compareTabs(tab1, corrupted)
        assertTrue(diff.byteDifferenceCount > 0)

        val restored = manager.restoreCleanTab(corrupted)
        assertEquals(100, restored.report!!.integrityScore)
        assertTrue(restored.mutations.isEmpty())

        manager.deleteTabWorkspace(tab1)
        manager.deleteTabWorkspace(restored)
    }

    @Test
    fun `apk binary engine supports all corruption modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ParallelSpaceManager(context)
        val tab = manager.loadSelfApkIntoTab(manager.createEmptyTab("Fuzz Tab", TabAccent.VIOLET))
        val workingFile = java.io.File(tab.workingApkPath!!)

        for (mode in CorruptionMode.entries) {
            val out = java.io.File(workingFile.parentFile, "out_${mode.name}.apk")
            val outcome = ApkBinaryEngine.corruptApk(
                sourceFile = workingFile,
                targetFile = out,
                mode = mode,
                scope = TargetScope.CLASSES_DEX,
                intensityPercent = 25,
                seed = 99L
            )
            assertTrue("Expected mutations for $mode", outcome.bytesMutated > 0)
            out.delete()
        }
        manager.deleteTabWorkspace(tab)
    }
}
