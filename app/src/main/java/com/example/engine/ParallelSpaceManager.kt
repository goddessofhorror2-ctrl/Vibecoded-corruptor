package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.CorruptionMode
import com.example.model.MutationEvent
import com.example.model.ParallelTab
import com.example.model.TabAccent
import com.example.model.TabComparisonResult
import com.example.model.TargetScope
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class PersistedWorkspace(
    val tabs: List<ParallelTab>,
    val activeTabId: String
)

private data class TabMemoryBuffer(
    val cleanBytes: ByteArray,
    var workingBytes: ByteArray
)

class ParallelSpaceManager(private val context: Context) {

    private val memoryBuffers = ConcurrentHashMap<String, TabMemoryBuffer>()

    private val rootDir: File
        get() = File(context.filesDir, "parallel_spaces").apply { mkdirs() }

    private val indexFile: File
        get() = File(rootDir, "workspace_index.json")

    fun initializeOrLoad(): PersistedWorkspace {
        if (indexFile.exists()) {
            val loaded = runCatching { readIndex() }.getOrNull()
            if (loaded != null && loaded.tabs.isNotEmpty()) {
                val hydrated = loaded.tabs.map { tab ->
                    val working = tab.workingApkPath?.let { File(it) }?.takeIf { it.exists() }
                    val clean = tab.cleanBackupPath?.let { File(it) }?.takeIf { it.exists() }
                    val report = if (working != null) {
                        val cleanBytes = clean?.readBytes() ?: working.readBytes()
                        val workingBytes = working.readBytes()
                        memoryBuffers[tab.id] = TabMemoryBuffer(cleanBytes, workingBytes)
                        ApkBinaryEngine.inspectApk(working, clean, tab.hexOffset)
                    } else null
                    val metadata = clean?.let {
                        if (ApkBinaryEngine.isValidApkZip(it)) ApkPackageLoader.extractApkMetadata(context, it) else null
                    } ?: working?.let {
                        if (report?.validZipContainer == true) ApkPackageLoader.extractApkMetadata(context, it) else null
                    }
                    tab.copy(report = report, packageMetadata = metadata)
                }
                val activeId = if (hydrated.any { it.id == loaded.activeTabId }) {
                    loaded.activeTabId
                } else {
                    hydrated.first().id
                }
                return PersistedWorkspace(hydrated, activeId)
            }
        }

        val tab1 = createEmptyTab(
            title = "Space 01 • Primary",
            accent = TabAccent.CYAN,
            isPinned = true
        )
        val loadedTab1 = runCatching { loadSelfApkIntoTab(tab1) }.getOrDefault(tab1)

        val tab2 = createEmptyTab(
            title = "Space 02 • Live Sandbox",
            accent = TabAccent.CRIMSON,
            isPinned = false
        )

        val initialTabs = listOf(loadedTab1, tab2)
        saveIndex(initialTabs, loadedTab1.id)
        return PersistedWorkspace(initialTabs, loadedTab1.id)
    }

    fun createEmptyTab(
        title: String,
        accent: TabAccent,
        isPinned: Boolean = false
    ): ParallelTab {
        val id = UUID.randomUUID().toString().take(8)
        val dirName = "tab_$id"
        File(rootDir, dirName).mkdirs()
        return ParallelTab(
            id = id,
            title = title,
            accent = accent,
            isPinned = isPinned,
            workspaceDirName = dirName
        )
    }

    fun cloneTab(
        source: ParallelTab,
        newTitle: String,
        newAccent: TabAccent
    ): ParallelTab {
        val id = UUID.randomUUID().toString().take(8)
        val dirName = "tab_$id"
        val destDir = File(rootDir, dirName).apply { mkdirs() }

        var newWorkingPath: String? = null
        var newCleanPath: String? = null

        source.cleanBackupPath?.let { srcClean ->
            val srcFile = File(srcClean)
            if (srcFile.exists()) {
                val destClean = File(destDir, "clean_backup.apk")
                srcFile.copyTo(destClean, overwrite = true)
                newCleanPath = destClean.absolutePath
            }
        }

        source.workingApkPath?.let { srcWork ->
            val srcFile = File(srcWork)
            if (srcFile.exists()) {
                val destWork = File(destDir, "working.apk")
                srcFile.copyTo(destWork, overwrite = true)
                newWorkingPath = destWork.absolutePath
            }
        }

        val workingFile = newWorkingPath?.let { File(it) }
        val cleanFile = newCleanPath?.let { File(it) }
        if (workingFile != null && workingFile.exists()) {
            val cleanB = cleanFile?.takeIf { it.exists() }?.readBytes() ?: workingFile.readBytes()
            val workB = workingFile.readBytes()
            memoryBuffers[id] = TabMemoryBuffer(cleanB, workB)
        }

        val report = if (workingFile != null && workingFile.exists()) {
            ApkBinaryEngine.inspectApk(workingFile, cleanFile, source.hexOffset)
        } else null
        val metadata = source.packageMetadata ?: cleanFile?.takeIf { it.exists() && ApkBinaryEngine.isValidApkZip(it) }?.let {
            ApkPackageLoader.extractApkMetadata(context, it)
        }

        return source.copy(
            id = id,
            title = newTitle,
            accent = newAccent,
            isPinned = false,
            isRealTimeStreaming = false,
            workspaceDirName = dirName,
            workingApkPath = newWorkingPath,
            cleanBackupPath = newCleanPath,
            packageMetadata = metadata ?: source.packageMetadata,
            report = report,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun loadUriIntoTab(tab: ParallelTab, uri: Uri): ParallelTab {
        val tabDir = File(rootDir, tab.workspaceDirName).apply { mkdirs() }
        val cleanFile = File(tabDir, "clean_backup.apk")
        val workingFile = File(tabDir, "working.apk")
        val fileName = resolveDisplayName(uri) ?: "imported_package.apk"

        context.contentResolver.openInputStream(uri)?.use { input ->
            cleanFile.outputStream().use { out ->
                input.copyTo(out)
            }
        } ?: error("Unable to open selected file stream")

        cleanFile.copyTo(workingFile, overwrite = true)
        val bytes = cleanFile.readBytes()
        memoryBuffers[tab.id] = TabMemoryBuffer(bytes, bytes.copyOf())

        val report = ApkBinaryEngine.inspectBytes(bytes, fileName, bytes, 0, workingFile)
        val metadata = if (report.validZipContainer) ApkPackageLoader.extractApkMetadata(context, cleanFile) else null

        return tab.copy(
            sourceName = fileName,
            workingApkPath = workingFile.absolutePath,
            cleanBackupPath = cleanFile.absolutePath,
            packageMetadata = metadata,
            report = report,
            mutations = emptyList(),
            totalMutationsCount = 0,
            isRealTimeStreaming = false,
            hexOffset = 0,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun loadApkFilePathIntoTab(tab: ParallelTab, sourceApkPath: String, displayName: String): ParallelTab {
        val sourceFile = File(sourceApkPath)
        if (!sourceFile.exists() || !sourceFile.canRead()) {
            error("Cannot read APK at $sourceApkPath")
        }
        val tabDir = File(rootDir, tab.workspaceDirName).apply { mkdirs() }
        val cleanFile = File(tabDir, "clean_backup.apk")
        val workingFile = File(tabDir, "working.apk")

        sourceFile.copyTo(cleanFile, overwrite = true)
        cleanFile.copyTo(workingFile, overwrite = true)
        val bytes = cleanFile.readBytes()
        memoryBuffers[tab.id] = TabMemoryBuffer(bytes, bytes.copyOf())

        val report = ApkBinaryEngine.inspectBytes(bytes, displayName, bytes, 0, workingFile)
        val metadata = if (report.validZipContainer) ApkPackageLoader.extractApkMetadata(context, cleanFile) else null

        return tab.copy(
            sourceName = displayName,
            workingApkPath = workingFile.absolutePath,
            cleanBackupPath = cleanFile.absolutePath,
            packageMetadata = metadata,
            report = report,
            mutations = emptyList(),
            totalMutationsCount = 0,
            isRealTimeStreaming = false,
            hexOffset = 0,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun loadSelfApkIntoTab(tab: ParallelTab): ParallelTab {
        val selfApkPath = context.applicationInfo.sourceDir
        val sourceFile = File(selfApkPath)
        val tabDir = File(rootDir, tab.workspaceDirName).apply { mkdirs() }
        val cleanFile = File(tabDir, "clean_backup.apk")
        val workingFile = File(tabDir, "working.apk")

        if (sourceFile.exists()) {
            sourceFile.copyTo(cleanFile, overwrite = true)
            cleanFile.copyTo(workingFile, overwrite = true)
        } else {
            val fallbackBytes = buildSyntheticTestApk()
            cleanFile.writeBytes(fallbackBytes)
            workingFile.writeBytes(fallbackBytes)
        }

        val bytes = cleanFile.readBytes()
        memoryBuffers[tab.id] = TabMemoryBuffer(bytes, bytes.copyOf())

        val report = ApkBinaryEngine.inspectBytes(bytes, "hexsplit_lab_self.apk", bytes, 0, workingFile)
        val metadata = if (report.validZipContainer) ApkPackageLoader.extractApkMetadata(context, cleanFile) else null
        return tab.copy(
            sourceName = "hexsplit_lab_self.apk",
            workingApkPath = workingFile.absolutePath,
            cleanBackupPath = cleanFile.absolutePath,
            packageMetadata = metadata,
            report = report,
            mutations = emptyList(),
            totalMutationsCount = 0,
            isRealTimeStreaming = false,
            hexOffset = 0,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun corruptTab(
        tab: ParallelTab,
        mode: CorruptionMode,
        scope: TargetScope,
        intensityPercent: Int,
        seed: Long
    ): ParallelTab {
        val workingPath = tab.workingApkPath ?: return tab
        val workingFile = File(workingPath)
        if (!workingFile.exists()) return tab
        val cleanFile = tab.cleanBackupPath?.let { File(it) }?.takeIf { it.exists() }

        val buffer = memoryBuffers.getOrPut(tab.id) {
            val cleanB = cleanFile?.readBytes() ?: workingFile.readBytes()
            val workB = workingFile.readBytes()
            TabMemoryBuffer(cleanB, workB)
        }

        val result = ApkBinaryEngine.corruptBytes(
            bytes = buffer.workingBytes,
            mode = mode,
            scope = scope,
            intensityPercent = intensityPercent,
            seed = seed
        )
        buffer.workingBytes = result.mutatedBytes
        workingFile.writeBytes(result.mutatedBytes)

        val newHexOffset = result.outcome.firstMutatedOffset.coerceAtLeast(0)
        // Fast in-memory inspection when streaming, or full inspection
        val report = ApkBinaryEngine.inspectBytes(
            rawBytes = buffer.workingBytes,
            fileName = tab.sourceName ?: workingFile.name,
            baselineBytes = buffer.cleanBytes,
            hexOffset = newHexOffset,
            backingFile = if (buffer.workingBytes.size <= 16 * 1024 * 1024) workingFile else null
        )

        // Keep baseline package metadata without invoking native ApkAssets on mutated working.apk
        val liveMetadata = tab.packageMetadata

        val event = MutationEvent(
            id = UUID.randomUUID().toString().take(8),
            timestampMillis = System.currentTimeMillis(),
            mode = mode,
            scope = scope,
            intensityPercent = intensityPercent,
            bytesMutated = result.outcome.bytesMutated,
            seed = seed,
            summary = result.outcome.summary
        )

        val updatedMutations = (listOf(event) + tab.mutations).take(40)

        return tab.copy(
            report = report,
            packageMetadata = liveMetadata,
            mutations = updatedMutations,
            totalMutationsCount = tab.totalMutationsCount + 1,
            selectedMode = mode,
            selectedScope = scope,
            intensityPercent = intensityPercent,
            seed = seed,
            hexOffset = newHexOffset,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun restoreCleanTab(tab: ParallelTab): ParallelTab {
        val cleanPath = tab.cleanBackupPath ?: return tab
        val workingPath = tab.workingApkPath ?: return tab
        val cleanFile = File(cleanPath)
        val workingFile = File(workingPath)
        if (!cleanFile.exists()) return tab

        cleanFile.copyTo(workingFile, overwrite = true)
        val cleanBytes = cleanFile.readBytes()
        memoryBuffers[tab.id] = TabMemoryBuffer(cleanBytes, cleanBytes.copyOf())

        val report = ApkBinaryEngine.inspectBytes(
            rawBytes = cleanBytes,
            fileName = tab.sourceName ?: workingFile.name,
            baselineBytes = cleanBytes,
            hexOffset = 0,
            backingFile = workingFile
        )
        val metadata = tab.packageMetadata ?: if (report.validZipContainer) {
            ApkPackageLoader.extractApkMetadata(context, cleanFile)
        } else null

        return tab.copy(
            report = report,
            packageMetadata = metadata,
            mutations = emptyList(),
            totalMutationsCount = 0,
            isRealTimeStreaming = false,
            hexOffset = 0,
            lastUpdatedMillis = System.currentTimeMillis()
        )
    }

    fun updateHexOffset(tab: ParallelTab, newOffset: Int): ParallelTab {
        val workingFile = tab.workingApkPath?.let { File(it) }?.takeIf { it.exists() } ?: return tab
        val cleanFile = tab.cleanBackupPath?.let { File(it) }?.takeIf { it.exists() }
        val buffer = memoryBuffers.getOrPut(tab.id) {
            TabMemoryBuffer(
                cleanBytes = cleanFile?.readBytes() ?: workingFile.readBytes(),
                workingBytes = workingFile.readBytes()
            )
        }
        val clamped = newOffset.coerceIn(0, (buffer.workingBytes.size - 1).coerceAtLeast(0))
        val report = ApkBinaryEngine.inspectBytes(
            rawBytes = buffer.workingBytes,
            fileName = tab.sourceName ?: workingFile.name,
            baselineBytes = buffer.cleanBytes,
            hexOffset = clamped,
            backingFile = null
        )
        return tab.copy(hexOffset = clamped, report = report)
    }

    fun exportTabApk(tab: ParallelTab, destinationUri: Uri): Boolean {
        val workingFile = tab.workingApkPath?.let { File(it) }?.takeIf { it.exists() } ?: return false
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            workingFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: return false
        return true
    }

    fun deleteTabWorkspace(tab: ParallelTab) {
        memoryBuffers.remove(tab.id)
        val dir = File(rootDir, tab.workspaceDirName)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    fun compareTabs(left: ParallelTab, right: ParallelTab): TabComparisonResult {
        val leftFile = left.workingApkPath?.let { File(it) }
        val rightFile = right.workingApkPath?.let { File(it) }
        val (diffs, maxLen) = ApkBinaryEngine.compareFiles(leftFile, rightFile)
        val leftScore = left.report?.integrityScore ?: 0
        val rightScore = right.report?.integrityScore ?: 0

        val summaries = mutableListOf<String>()
        val leftEntries = left.report?.entries?.associateBy { it.name }.orEmpty()
        val rightEntries = right.report?.entries?.associateBy { it.name }.orEmpty()
        val allNames = (leftEntries.keys + rightEntries.keys).sorted().take(40)
        for (name in allNames) {
            val l = leftEntries[name]
            val r = rightEntries[name]
            when {
                l == null -> summaries.add("+ Only in ${right.title}: $name")
                r == null -> summaries.add("- Missing in ${right.title}: $name")
                l.crc32 != r.crc32 || l.isHealthy != r.isHealthy -> {
                    summaries.add("Δ Diverged: $name (CRC ${l.crc32.toString(16)} vs ${r.crc32.toString(16)})")
                }
            }
        }
        if (summaries.isEmpty()) {
            summaries.add(
                if (diffs == 0) "Bit-for-bit identical workspace payloads"
                else "$diffs raw byte differences across headers/streams"
            )
        }

        return TabComparisonResult(
            leftTab = left,
            rightTab = right,
            byteDifferenceCount = diffs,
            comparedLength = maxLen,
            integrityDelta = rightScore - leftScore,
            entryDiffSummaries = summaries
        )
    }

    fun saveIndex(tabs: List<ParallelTab>, activeTabId: String) {
        val root = JSONObject()
        root.put("activeTabId", activeTabId)
        val arr = JSONArray()
        for (t in tabs) {
            val obj = JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("accent", t.accent.name)
                put("isPinned", t.isPinned)
                put("workspaceDirName", t.workspaceDirName)
                put("sourceName", t.sourceName ?: JSONObject.NULL)
                put("workingApkPath", t.workingApkPath ?: JSONObject.NULL)
                put("cleanBackupPath", t.cleanBackupPath ?: JSONObject.NULL)
                put("selectedMode", t.selectedMode.name)
                put("selectedScope", t.selectedScope.name)
                put("intensityPercent", t.intensityPercent)
                put("seed", t.seed)
                put("hexOffset", t.hexOffset)
                put("streamIntervalMs", t.streamIntervalMs)
                put("totalMutationsCount", t.totalMutationsCount)
                put("lastUpdatedMillis", t.lastUpdatedMillis)
                val mutArr = JSONArray()
                for (m in t.mutations.take(25)) {
                    mutArr.put(
                        JSONObject().apply {
                            put("id", m.id)
                            put("timestampMillis", m.timestampMillis)
                            put("mode", m.mode.name)
                            put("scope", m.scope.name)
                            put("intensityPercent", m.intensityPercent)
                            put("bytesMutated", m.bytesMutated)
                            put("seed", m.seed)
                            put("summary", m.summary)
                        }
                    )
                }
                put("mutations", mutArr)
            }
            arr.put(obj)
        }
        root.put("tabs", arr)
        indexFile.writeText(root.toString(2))
    }

    private fun readIndex(): PersistedWorkspace {
        val json = JSONObject(indexFile.readText())
        val activeTabId = json.optString("activeTabId", "")
        val arr = json.optJSONArray("tabs") ?: JSONArray()
        val tabs = mutableListOf<ParallelTab>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val mutArr = obj.optJSONArray("mutations") ?: JSONArray()
            val mutations = mutableListOf<MutationEvent>()
            for (j in 0 until mutArr.length()) {
                val m = mutArr.getJSONObject(j)
                mutations.add(
                    MutationEvent(
                        id = m.getString("id"),
                        timestampMillis = m.getLong("timestampMillis"),
                        mode = runCatching { CorruptionMode.valueOf(m.getString("mode")) }
                            .getOrDefault(CorruptionMode.BIT_FLIP),
                        scope = runCatching { TargetScope.valueOf(m.getString("scope")) }
                            .getOrDefault(TargetScope.ALL_BYTES),
                        intensityPercent = m.optInt("intensityPercent", 15),
                        bytesMutated = m.optInt("bytesMutated", 0),
                        seed = m.optLong("seed", 1337L),
                        summary = m.optString("summary", "")
                    )
                )
            }
            tabs.add(
                ParallelTab(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    accent = runCatching { TabAccent.valueOf(obj.optString("accent")) }
                        .getOrDefault(TabAccent.CYAN),
                    isPinned = obj.optBoolean("isPinned", false),
                    workspaceDirName = obj.getString("workspaceDirName"),
                    sourceName = obj.optString("sourceName").takeIf { it.isNotEmpty() && it != "null" },
                    workingApkPath = obj.optString("workingApkPath").takeIf { it.isNotEmpty() && it != "null" },
                    cleanBackupPath = obj.optString("cleanBackupPath").takeIf { it.isNotEmpty() && it != "null" },
                    mutations = mutations,
                    selectedMode = runCatching { CorruptionMode.valueOf(obj.optString("selectedMode")) }
                        .getOrDefault(CorruptionMode.BIT_FLIP),
                    selectedScope = runCatching { TargetScope.valueOf(obj.optString("selectedScope")) }
                        .getOrDefault(TargetScope.ALL_BYTES),
                    intensityPercent = obj.optInt("intensityPercent", 15),
                    seed = obj.optLong("seed", 1337L),
                    hexOffset = obj.optInt("hexOffset", 0),
                    streamIntervalMs = obj.optLong("streamIntervalMs", 650L),
                    totalMutationsCount = obj.optInt("totalMutationsCount", mutations.size),
                    lastUpdatedMillis = obj.optLong("lastUpdatedMillis", System.currentTimeMillis())
                )
            )
        }
        return PersistedWorkspace(tabs, activeTabId)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    private fun buildSyntheticTestApk(): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(java.util.zip.ZipEntry("AndroidManifest.xml"))
            zos.write(byteArrayOf(0x03, 0x00, 0x08, 0x00, 0x20, 0x00, 0x00, 0x00))
            zos.closeEntry()

            zos.putNextEntry(java.util.zip.ZipEntry("classes.dex"))
            val dex = ByteArray(112)
            "dex\n035\u0000".toByteArray(Charsets.US_ASCII).copyInto(dex, 0)
            zos.write(dex)
            zos.closeEntry()

            zos.putNextEntry(java.util.zip.ZipEntry("resources.arsc"))
            zos.write(ByteArray(64) { (it % 256).toByte() })
            zos.closeEntry()

            zos.putNextEntry(java.util.zip.ZipEntry("META-INF/MANIFEST.MF"))
            zos.write("Manifest-Version: 1.0\nCreated-By: HexSplit Lab\n".toByteArray())
            zos.closeEntry()
        }
        return baos.toByteArray()
    }
}
