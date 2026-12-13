package com.example.model

import android.graphics.Bitmap

enum class EntryCategory {
    MANIFEST,
    DEX,
    RESOURCES,
    SIGNATURE,
    NATIVE,
    ASSETS,
    OTHER
}

data class ApkEntryInfo(
    val name: String,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val crc32: Long,
    val compressionMethod: Int,
    val headerOffset: Int,
    val dataOffset: Int,
    val dataLength: Int,
    val category: EntryCategory,
    val isHealthy: Boolean = true
)

data class HexRow(
    val offset: Int,
    val bytes: List<Int>,
    val ascii: String,
    val mutatedIndices: Set<Int> = emptySet()
)

data class ApkPackageMetadata(
    val appLabel: String,
    val packageName: String,
    val versionName: String,
    val minSdk: Int,
    val targetSdk: Int,
    val activityNames: List<String>,
    val permissionNames: List<String>,
    val iconBitmap: Bitmap? = null
)

data class DeviceApkItem(
    val appLabel: String,
    val packageName: String,
    val versionName: String,
    val apkPath: String,
    val apkSizeBytes: Long,
    val iconBitmap: Bitmap? = null
)

data class SubsystemHealth(
    val containerOk: Boolean,
    val manifestOk: Boolean,
    val dexOk: Boolean,
    val resourcesOk: Boolean,
    val signatureOk: Boolean
)

data class ApkInspectionReport(
    val fileName: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val entries: List<ApkEntryInfo>,
    val validZipContainer: Boolean,
    val hasManifest: Boolean,
    val hasDex: Boolean,
    val dexCount: Int,
    val dexHeaderValid: Boolean,
    val signatureEntries: Int,
    val integrityScore: Int,
    val diagnostics: List<String>,
    val hexPreviewOffset: Int,
    val hexRows: List<HexRow>,
    val totalMutatedSampleBytes: Int = 0,
    val subsystemHealth: SubsystemHealth = SubsystemHealth(
        containerOk = validZipContainer,
        manifestOk = hasManifest,
        dexOk = hasDex && dexHeaderValid,
        resourcesOk = true,
        signatureOk = signatureEntries > 0
    ),
    val dexChecksumHex: String? = null,
    val dexStringCount: Int = 0
)

enum class CorruptionMode(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    BIT_FLIP(
        label = "Bit-Flip Fuzzer",
        shortLabel = "Bit-Flip",
        description = "Flips pseudo-random bits inside targeted APK slices"
    ),
    ENTROPY_SCRAMBLE(
        label = "Entropy Scramble",
        shortLabel = "Scramble",
        description = "Overwrites targeted offsets with seeded high-entropy bytes"
    ),
    ZERO_WIPE(
        label = "Zero-Byte Wipe",
        shortLabel = "Zero Wipe",
        description = "Nullifies contiguous byte ranges inside payloads or headers"
    ),
    HEADER_MANGLE(
        label = "ZIP / DEX Header Mangle",
        shortLabel = "Header",
        description = "Damages PKZIP local headers, CRC32, or DEX magic bytes"
    ),
    SIGNATURE_STRIP(
        label = "Signature / META-INF Break",
        shortLabel = "Sig Break",
        description = "Corrupts v1 JAR manifest digests and signing blocks"
    ),
    TAIL_TRUNCATE(
        label = "Archive Tail Truncate",
        shortLabel = "Truncate",
        description = "Slices trailing EOCD and central directory bytes"
    )
}

enum class TargetScope(
    val label: String,
    val description: String
) {
    ALL_BYTES("Full Binary", "Targets the entire APK byte stream"),
    CLASSES_DEX("classes*.dex", "Targets Dalvik bytecode DEX payloads"),
    ANDROID_MANIFEST("AndroidManifest.xml", "Targets compiled binary AXML manifest"),
    RESOURCES_ARSC("resources.arsc", "Targets compiled resource table"),
    SIGNATURE_META("META-INF/*", "Targets JAR signature & digest entries"),
    ZIP_HEADERS("ZIP / EOCD Headers", "Targets PKZIP headers and Central Directory")
}

data class MutationEvent(
    val id: String,
    val timestampMillis: Long,
    val mode: CorruptionMode,
    val scope: TargetScope,
    val intensityPercent: Int,
    val bytesMutated: Int,
    val seed: Long,
    val summary: String
)

enum class TabAccent(val label: String) {
    CYAN("Cyan"),
    CRIMSON("Crimson"),
    VIOLET("Violet"),
    AMBER("Amber"),
    EMERALD("Emerald")
}

data class ParallelTab(
    val id: String,
    val title: String,
    val accent: TabAccent,
    val isPinned: Boolean = false,
    val workspaceDirName: String,
    val sourceName: String? = null,
    val workingApkPath: String? = null,
    val cleanBackupPath: String? = null,
    val packageMetadata: ApkPackageMetadata? = null,
    val report: ApkInspectionReport? = null,
    val mutations: List<MutationEvent> = emptyList(),
    val selectedMode: CorruptionMode = CorruptionMode.BIT_FLIP,
    val selectedScope: TargetScope = TargetScope.ALL_BYTES,
    val intensityPercent: Int = 15,
    val seed: Long = 1337L,
    val hexOffset: Int = 0,
    val isRealTimeStreaming: Boolean = false,
    val streamIntervalMs: Long = 650L,
    val totalMutationsCount: Int = 0,
    val lastUpdatedMillis: Long = System.currentTimeMillis()
) {
    val isCorrupted: Boolean
        get() = mutations.isNotEmpty() || (report != null && report.integrityScore < 100)
}

enum class LabSection(val label: String) {
    CORRUPTER("Live Lab"),
    HEX_INSPECTOR("Inspector"),
    PARALLEL_SPACE("Parallel Space")
}

data class TabComparisonResult(
    val leftTab: ParallelTab,
    val rightTab: ParallelTab,
    val byteDifferenceCount: Int,
    val comparedLength: Int,
    val integrityDelta: Int,
    val entryDiffSummaries: List<String>
)
