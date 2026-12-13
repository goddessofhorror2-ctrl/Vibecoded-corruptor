package com.example.engine

import com.example.model.ApkEntryInfo
import com.example.model.ApkInspectionReport
import com.example.model.CorruptionMode
import com.example.model.EntryCategory
import com.example.model.HexRow
import com.example.model.SubsystemHealth
import com.example.model.TargetScope
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class CorruptionOutcome(
    val bytesMutated: Int,
    val summary: String,
    val firstMutatedOffset: Int
)

data class ByteCorruptionResult(
    val mutatedBytes: ByteArray,
    val outcome: CorruptionOutcome
)

object ApkBinaryEngine {

    private const val HEX_PREVIEW_ROW_COUNT = 20
    private const val HEX_BYTES_PER_ROW = 8

    fun isValidApkZip(file: File): Boolean {
        if (!file.exists() || file.length() < 22) return false
        return runCatching {
            java.util.zip.ZipFile(file).use { zip ->
                val manifest = zip.getEntry("AndroidManifest.xml") ?: return@use false
                zip.getInputStream(manifest).use { input ->
                    val hdr = ByteArray(4)
                    val read = input.read(hdr)
                    read == 4 &&
                        hdr[0] == 0x03.toByte() &&
                        hdr[1] == 0x00.toByte() &&
                        hdr[2] == 0x08.toByte() &&
                        hdr[3] == 0x00.toByte()
                }
            }
        }.getOrDefault(false)
    }

    fun inspectApk(
        workingFile: File,
        cleanBackupFile: File? = null,
        hexOffset: Int = 0
    ): ApkInspectionReport {
        val rawBytes = if (workingFile.exists()) workingFile.readBytes() else ByteArray(0)
        val baselineBytes = if (
            cleanBackupFile != null &&
            cleanBackupFile.exists() &&
            cleanBackupFile.absolutePath != workingFile.absolutePath
        ) {
            cleanBackupFile.readBytes()
        } else {
            null
        }
        return inspectBytes(
            rawBytes = rawBytes,
            fileName = workingFile.name,
            baselineBytes = baselineBytes,
            hexOffset = hexOffset,
            backingFile = workingFile
        )
    }

    fun inspectBytes(
        rawBytes: ByteArray,
        fileName: String,
        baselineBytes: ByteArray? = null,
        hexOffset: Int = 0,
        backingFile: File? = null
    ): ApkInspectionReport {
        val sha256 = sha256Hex(rawBytes)
        val diagnostics = mutableListOf<String>()
        val scannedLocalEntries = scanLocalFileHeaders(rawBytes)

        var validZipContainer = false
        val entries = mutableListOf<ApkEntryInfo>()

        if (backingFile != null && backingFile.exists()) {
            try {
                ZipFile(backingFile).use { zip ->
                    validZipContainer = true
                    val enumEntries = zip.entries()
                    while (enumEntries.hasMoreElements()) {
                        val entry = enumEntries.nextElement()
                        val matchedScan = scannedLocalEntries.firstOrNull { it.name == entry.name }
                        var crcValid = true
                        if (!entry.isDirectory && entry.crc != -1L && entry.size in 0..(4 * 1024 * 1024)) {
                            crcValid = runCatching {
                                zip.getInputStream(entry).use { input ->
                                    val crc = CRC32()
                                    val buf = ByteArray(8192)
                                    var read: Int
                                    while (input.read(buf).also { read = it } != -1) {
                                        crc.update(buf, 0, read)
                                    }
                                    crc.value == entry.crc
                                }
                            }.getOrDefault(false)
                        }
                        entries.add(
                            ApkEntryInfo(
                                name = entry.name,
                                compressedSize = entry.compressedSize,
                                uncompressedSize = entry.size,
                                crc32 = entry.crc,
                                compressionMethod = entry.method,
                                headerOffset = matchedScan?.headerOffset ?: 0,
                                dataOffset = matchedScan?.dataOffset ?: 0,
                                dataLength = matchedScan?.dataLength ?: entry.compressedSize.toInt().coerceAtLeast(0),
                                category = categorizeEntry(entry.name),
                                isHealthy = crcValid
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                validZipContainer = false
                diagnostics.add("ZIP Central Directory / EOCD error: ${e.message ?: "corrupted container"}")
            }
        } else {
            // Fast in-memory ZIP validation via EOCD + local entries
            validZipContainer = findEocdOffset(rawBytes) >= 0 && scannedLocalEntries.isNotEmpty()
        }

        if (entries.isEmpty()) {
            if (scannedLocalEntries.isNotEmpty()) {
                entries.addAll(scannedLocalEntries.map { entry ->
                    val crcHealthy = if (entry.compressionMethod == ZipEntry.STORED &&
                        entry.dataOffset >= 0 &&
                        entry.dataOffset + entry.dataLength <= rawBytes.size &&
                        entry.dataLength > 0
                    ) {
                        val crc = CRC32().apply { update(rawBytes, entry.dataOffset, entry.dataLength) }
                        crc.value == entry.crc32
                    } else {
                        validZipContainer
                    }
                    entry.copy(isHealthy = crcHealthy)
                })
            } else {
                runCatching {
                    ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                        var ze: ZipEntry? = zis.nextEntry
                        while (ze != null) {
                            entries.add(
                                ApkEntryInfo(
                                    name = ze.name,
                                    compressedSize = ze.compressedSize,
                                    uncompressedSize = ze.size,
                                    crc32 = ze.crc,
                                    compressionMethod = ze.method,
                                    headerOffset = 0,
                                    dataOffset = 0,
                                    dataLength = ze.compressedSize.toInt().coerceAtLeast(0),
                                    category = categorizeEntry(ze.name),
                                    isHealthy = false
                                )
                            )
                            ze = zis.nextEntry
                        }
                    }
                }.onFailure { zisErr ->
                    diagnostics.add("ZIP stream parser halted: ${zisErr.message ?: "invalid header"}")
                }
            }
        }

        val manifestEntry = entries.firstOrNull { it.name == "AndroidManifest.xml" }
        val dexEntries = entries.filter { it.category == EntryCategory.DEX }
        val resourceEntry = entries.firstOrNull { it.name == "resources.arsc" }
        val signatureEntriesList = entries.filter { it.category == EntryCategory.SIGNATURE }

        val hasManifest = manifestEntry != null
        val hasDex = dexEntries.isNotEmpty()
        var dexHeaderValid = false
        var dexChecksumHex: String? = null
        var dexStringCount = 0

        var manifestHealthy = hasManifest && (manifestEntry?.isHealthy == true)
        if (manifestEntry == null) {
            diagnostics.add("Missing or unreadable AndroidManifest.xml")
        } else if (!manifestEntry.isHealthy) {
            diagnostics.add("AndroidManifest.xml CRC32 verification failed")
        } else if (manifestEntry.compressionMethod == ZipEntry.STORED && manifestEntry.dataOffset + 4 <= rawBytes.size) {
            val axmlMagic = readIntLE(rawBytes, manifestEntry.dataOffset)
            if (axmlMagic != 0x00080003) {
                manifestHealthy = false
                diagnostics.add("AndroidManifest.xml binary AXML magic mismatch (0x${axmlMagic.toUInt().toString(16)})")
            }
        }

        if (!hasDex) {
            diagnostics.add("No classes*.dex bytecode payload detected")
        } else {
            val primaryDex = dexEntries.first()
            dexHeaderValid = primaryDex.isHealthy
            if (primaryDex.compressionMethod == ZipEntry.STORED && primaryDex.dataOffset + 64 <= rawBytes.size) {
                val magicStr = String(rawBytes, primaryDex.dataOffset, 4, Charsets.US_ASCII)
                val adlerChecksum = readIntLE(rawBytes, primaryDex.dataOffset + 8)
                dexChecksumHex = "%08X".format(adlerChecksum)
                dexStringCount = readIntLE(rawBytes, primaryDex.dataOffset + 56).coerceAtLeast(0)
                if (magicStr != "dex\n") {
                    dexHeaderValid = false
                    diagnostics.add("Primary DEX magic corrupted (expected 'dex\\n', found '${magicStr.replace("\n", "\\n")}')")
                }
            } else if (!primaryDex.isHealthy) {
                diagnostics.add("${primaryDex.name} failed CRC32 integrity check")
            }
        }

        val resourcesHealthy = (resourceEntry?.isHealthy != false) &&
            entries.filter { it.category == EntryCategory.RESOURCES }.all { it.isHealthy }
        if (!resourcesHealthy) {
            diagnostics.add("Resource table / asset CRC32 corruption detected")
        }

        val signatureHealthy = signatureEntriesList.isNotEmpty() && signatureEntriesList.all { it.isHealthy }
        if (signatureEntriesList.isEmpty()) {
            diagnostics.add("No v1 META-INF signature entries detected")
        } else if (!signatureHealthy) {
            diagnostics.add("META-INF JAR signature / manifest digest corrupted")
        }

        val unhealthyEntries = entries.count { !it.isHealthy }
        if (unhealthyEntries > 0) {
            diagnostics.add("$unhealthyEntries archive entries failed CRC32/stream integrity")
        }

        var score = 100
        if (!validZipContainer) score -= 42
        if (!hasManifest) score -= 22 else if (!manifestHealthy) score -= 18
        if (!hasDex) score -= 24 else if (!dexHeaderValid) score -= 20
        if (!resourcesHealthy) score -= 14
        if (!signatureHealthy) score -= 10
        score -= (unhealthyEntries * 6).coerceAtMost(24)

        val clampedOffset = if (rawBytes.isEmpty()) 0 else hexOffset.coerceIn(0, max(0, rawBytes.size - 1))
        val alignedOffset = (clampedOffset / HEX_BYTES_PER_ROW) * HEX_BYTES_PER_ROW

        var totalDiffs = 0
        if (baselineBytes != null) {
            val minLen = min(rawBytes.size, baselineBytes.size)
            for (i in 0 until minLen) {
                if (rawBytes[i] != baselineBytes[i]) totalDiffs++
            }
            totalDiffs += abs(rawBytes.size - baselineBytes.size)
        }
        if (totalDiffs > 0 && score == 100) {
            score = (98 - (totalDiffs / 64)).coerceIn(65, 98)
            diagnostics.add("Detected $totalDiffs mutated byte(s) relative to clean snapshot")
        }
        if (diagnostics.isEmpty()) {
            diagnostics.add("All ZIP headers, DEX payloads, and CRC32 digests verified intact")
        }

        val hexRows = buildHexRows(
            bytes = rawBytes,
            baselineBytes = baselineBytes,
            startOffset = alignedOffset,
            rowCount = HEX_PREVIEW_ROW_COUNT
        )

        return ApkInspectionReport(
            fileName = fileName,
            fileSizeBytes = rawBytes.size.toLong(),
            sha256 = sha256,
            entries = entries.sortedBy { it.headerOffset },
            validZipContainer = validZipContainer,
            hasManifest = hasManifest,
            hasDex = hasDex,
            dexCount = dexEntries.size,
            dexHeaderValid = dexHeaderValid,
            signatureEntries = signatureEntriesList.size,
            integrityScore = score.coerceIn(0, 100),
            diagnostics = diagnostics,
            hexPreviewOffset = alignedOffset,
            hexRows = hexRows,
            totalMutatedSampleBytes = totalDiffs,
            subsystemHealth = SubsystemHealth(
                containerOk = validZipContainer,
                manifestOk = manifestHealthy,
                dexOk = hasDex && dexHeaderValid,
                resourcesOk = resourcesHealthy,
                signatureOk = signatureHealthy
            ),
            dexChecksumHex = dexChecksumHex,
            dexStringCount = dexStringCount
        )
    }

    fun corruptApk(
        sourceFile: File,
        targetFile: File,
        mode: CorruptionMode,
        scope: TargetScope,
        intensityPercent: Int,
        seed: Long
    ): CorruptionOutcome {
        val bytes = sourceFile.readBytes()
        val res = corruptBytes(bytes, mode, scope, intensityPercent, seed)
        targetFile.writeBytes(res.mutatedBytes)
        return res.outcome
    }

    fun corruptBytes(
        bytes: ByteArray,
        mode: CorruptionMode,
        scope: TargetScope,
        intensityPercent: Int,
        seed: Long
    ): ByteCorruptionResult {
        if (bytes.isEmpty()) {
            return ByteCorruptionResult(
                mutatedBytes = bytes,
                outcome = CorruptionOutcome(0, "Empty file — 0 bytes mutated", 0)
            )
        }

        val random = Random(seed)
        val scannedEntries = scanLocalFileHeaders(bytes)
        val ranges = resolveTargetRanges(bytes, scannedEntries, scope)

        if (mode == CorruptionMode.TAIL_TRUNCATE) {
            val fraction = (intensityPercent.coerceIn(1, 75) / 100.0) * 0.20
            val cutBytes = max(22, (bytes.size * fraction).toInt()).coerceAtMost(bytes.size - 16)
            val truncated = bytes.copyOf(max(16, bytes.size - cutBytes))
            return ByteCorruptionResult(
                mutatedBytes = truncated,
                outcome = CorruptionOutcome(
                    bytesMutated = cutBytes,
                    summary = "Truncated $cutBytes trailing bytes (EOCD & tail entries severed)",
                    firstMutatedOffset = truncated.size
                )
            )
        }

        val mutable = bytes.copyOf()
        var mutatedCount = 0
        var firstOffset = -1
        val fraction = (intensityPercent.coerceIn(1, 100) / 100.0) * 0.18

        for (range in ranges) {
            val start = range.first.coerceIn(0, mutable.size - 1)
            val end = range.last.coerceIn(start, mutable.size - 1)
            val length = end - start + 1
            if (length <= 0) continue

            when (mode) {
                CorruptionMode.BIT_FLIP -> {
                    val flips = max(4, (length * fraction * 0.45).toInt()).coerceAtMost(length)
                    repeat(flips) {
                        val pos = start + random.nextInt(length)
                        val bit = 1 shl random.nextInt(8)
                        mutable[pos] = (mutable[pos].toInt() xor bit).toByte()
                        if (firstOffset == -1 || pos < firstOffset) firstOffset = pos
                        mutatedCount++
                    }
                }

                CorruptionMode.ENTROPY_SCRAMBLE -> {
                    val chunkSize = max(8, (length * fraction).toInt()).coerceAtMost(length)
                    val offset = start + if (length > chunkSize) random.nextInt(length - chunkSize) else 0
                    for (i in offset until (offset + chunkSize)) {
                        mutable[i] = random.nextInt(256).toByte()
                    }
                    if (firstOffset == -1 || offset < firstOffset) firstOffset = offset
                    mutatedCount += chunkSize
                }

                CorruptionMode.ZERO_WIPE -> {
                    val chunkSize = max(8, (length * fraction).toInt()).coerceAtMost(length)
                    val offset = start + if (length > chunkSize) random.nextInt(length - chunkSize) else 0
                    for (i in offset until (offset + chunkSize)) {
                        mutable[i] = 0
                    }
                    if (firstOffset == -1 || offset < firstOffset) firstOffset = offset
                    mutatedCount += chunkSize
                }

                CorruptionMode.HEADER_MANGLE -> {
                    val hdrCount = min(length, max(12, (intensityPercent * 0.64).toInt()))
                    for (i in start until (start + hdrCount)) {
                        mutable[i] = (mutable[i].toInt() xor 0xA5).toByte()
                    }
                    if (firstOffset == -1 || start < firstOffset) firstOffset = start
                    mutatedCount += hdrCount
                }

                CorruptionMode.SIGNATURE_STRIP -> {
                    val wipeLen = min(length, max(16, (length * (intensityPercent / 100.0)).toInt()))
                    for (i in start until (start + wipeLen)) {
                        mutable[i] = 0xFF.toByte()
                    }
                    if (firstOffset == -1 || start < firstOffset) firstOffset = start
                    mutatedCount += wipeLen
                }

                CorruptionMode.TAIL_TRUNCATE -> Unit
            }
        }

        val safeFirst = if (firstOffset >= 0) firstOffset else 0
        return ByteCorruptionResult(
            mutatedBytes = mutable,
            outcome = CorruptionOutcome(
                bytesMutated = mutatedCount,
                summary = "${mode.shortLabel} on ${scope.label}: $mutatedCount B @ 0x${safeFirst.toString(16).uppercase()}",
                firstMutatedOffset = safeFirst
            )
        )
    }

    fun compareFiles(leftFile: File?, rightFile: File?): Pair<Int, Int> {
        if (leftFile == null || rightFile == null || !leftFile.exists() || !rightFile.exists()) {
            return 0 to 0
        }
        val left = leftFile.readBytes()
        val right = rightFile.readBytes()
        val minLen = min(left.size, right.size)
        var diffs = 0
        for (i in 0 until minLen) {
            if (left[i] != right[i]) diffs++
        }
        diffs += abs(left.size - right.size)
        return diffs to max(left.size, right.size)
    }

    private fun resolveTargetRanges(
        bytes: ByteArray,
        entries: List<ApkEntryInfo>,
        scope: TargetScope
    ): List<IntRange> {
        if (bytes.isEmpty()) return emptyList()
        val matched = when (scope) {
            TargetScope.ALL_BYTES -> listOf(0 until bytes.size)
            TargetScope.CLASSES_DEX -> entries.filter { it.category == EntryCategory.DEX }
                .map { it.dataOffset until (it.dataOffset + it.dataLength).coerceAtMost(bytes.size) }
            TargetScope.ANDROID_MANIFEST -> entries.filter { it.category == EntryCategory.MANIFEST }
                .map { it.dataOffset until (it.dataOffset + it.dataLength).coerceAtMost(bytes.size) }
            TargetScope.RESOURCES_ARSC -> entries.filter { it.category == EntryCategory.RESOURCES }
                .map { it.dataOffset until (it.dataOffset + it.dataLength).coerceAtMost(bytes.size) }
            TargetScope.SIGNATURE_META -> entries.filter { it.category == EntryCategory.SIGNATURE }
                .map { it.headerOffset until (it.dataOffset + it.dataLength).coerceAtMost(bytes.size) }
            TargetScope.ZIP_HEADERS -> {
                val eocdOffset = findEocdOffset(bytes)
                val headerRanges = entries.take(6).map {
                    it.headerOffset until min(bytes.size, it.headerOffset + 30)
                }.toMutableList()
                if (eocdOffset >= 0) {
                    headerRanges.add(eocdOffset until min(bytes.size, eocdOffset + 22))
                }
                headerRanges
            }
        }.filter { !it.isEmpty() }

        return matched.ifEmpty {
            listOf(0 until min(bytes.size, max(64, bytes.size / 4)))
        }
    }

    private fun findEocdOffset(bytes: ByteArray): Int {
        val minSearch = max(0, bytes.size - 65557)
        for (i in (bytes.size - 22) downTo minSearch) {
            if (i >= 0 &&
                bytes[i] == 0x50.toByte() &&
                bytes[i + 1] == 0x4B.toByte() &&
                bytes[i + 2] == 0x05.toByte() &&
                bytes[i + 3] == 0x06.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun scanLocalFileHeaders(bytes: ByteArray): List<ApkEntryInfo> {
        val result = mutableListOf<ApkEntryInfo>()
        var offset = 0
        while (offset + 30 <= bytes.size && result.size < 450) {
            if (bytes[offset] == 0x50.toByte() &&
                bytes[offset + 1] == 0x4B.toByte() &&
                bytes[offset + 2] == 0x03.toByte() &&
                bytes[offset + 3] == 0x04.toByte()
            ) {
                val method = readShortLE(bytes, offset + 8)
                val crc = readIntLE(bytes, offset + 14).toLong() and 0xFFFFFFFFL
                val compSize = readIntLE(bytes, offset + 18)
                val uncompSize = readIntLE(bytes, offset + 22)
                val nameLen = readShortLE(bytes, offset + 26)
                val extraLen = readShortLE(bytes, offset + 28)

                val nameStart = offset + 30
                val dataStart = nameStart + nameLen + extraLen
                if (nameLen in 1..512 && dataStart <= bytes.size) {
                    val name = String(bytes, nameStart, nameLen, Charsets.UTF_8)
                    val safeComp = if (compSize > 0 && dataStart + compSize <= bytes.size) compSize else 0
                    result.add(
                        ApkEntryInfo(
                            name = name,
                            compressedSize = compSize.toLong(),
                            uncompressedSize = uncompSize.toLong(),
                            crc32 = crc,
                            compressionMethod = method,
                            headerOffset = offset,
                            dataOffset = dataStart,
                            dataLength = safeComp,
                            category = categorizeEntry(name),
                            isHealthy = true
                        )
                    )
                    offset = if (safeComp > 0) dataStart + safeComp else dataStart
                } else {
                    offset += 4
                }
            } else {
                offset++
            }
        }
        return result
    }

    private fun buildHexRows(
        bytes: ByteArray,
        baselineBytes: ByteArray?,
        startOffset: Int,
        rowCount: Int
    ): List<HexRow> {
        if (bytes.isEmpty()) return emptyList()
        val rows = mutableListOf<HexRow>()
        var offset = startOffset
        for (r in 0 until rowCount) {
            if (offset >= bytes.size) break
            val rowBytes = mutableListOf<Int>()
            val asciiBuilder = StringBuilder()
            val mutated = mutableSetOf<Int>()
            for (c in 0 until HEX_BYTES_PER_ROW) {
                val idx = offset + c
                if (idx >= bytes.size) break
                val b = bytes[idx].toInt() and 0xFF
                rowBytes.add(b)
                asciiBuilder.append(if (b in 32..126) b.toChar() else '.')
                if (baselineBytes != null && (idx >= baselineBytes.size || bytes[idx] != baselineBytes[idx])) {
                    mutated.add(c)
                }
            }
            rows.add(
                HexRow(
                    offset = offset,
                    bytes = rowBytes,
                    ascii = asciiBuilder.toString(),
                    mutatedIndices = mutated
                )
            )
            offset += HEX_BYTES_PER_ROW
        }
        return rows
    }

    fun categorizeEntry(name: String): EntryCategory = when {
        name == "AndroidManifest.xml" -> EntryCategory.MANIFEST
        name.startsWith("classes") && name.endsWith(".dex") -> EntryCategory.DEX
        name == "resources.arsc" || name.startsWith("res/") -> EntryCategory.RESOURCES
        name.startsWith("META-INF/") -> EntryCategory.SIGNATURE
        name.startsWith("lib/") -> EntryCategory.NATIVE
        name.startsWith("assets/") -> EntryCategory.ASSETS
        else -> EntryCategory.OTHER
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun readShortLE(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
    }
}
