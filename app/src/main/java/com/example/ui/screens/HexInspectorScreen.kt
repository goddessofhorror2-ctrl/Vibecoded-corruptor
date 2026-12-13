package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ApkEntryInfo
import com.example.model.EntryCategory
import com.example.model.ParallelTab
import com.example.model.TargetScope
import com.example.ui.components.formatByteSize
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonCorrupt
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldIntact
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletParallel

@Composable
fun HexInspectorScreen(
    activeTab: ParallelTab?,
    onShiftHexOffset: (Int) -> Unit,
    onJumpToOffset: (Int) -> Unit,
    onCorruptEntryScope: (TargetScope) -> Unit,
    onLoadSampleApk: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeTab == null) return
    val report = activeTab.report

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (report == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderZip,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "No APK Loaded in ${activeTab.title}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Load the built-in sample APK or import an APK to inspect raw hex bytes and ZIP entries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onLoadSampleApk,
                    border = BorderStroke(1.dp, CyberCyan)
                ) {
                    Text("Load Sample APK", color = CyberCyan)
                }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hex Dump Viewer Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Code, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("BINARY HEX INSPECTOR", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    Text(
                                        text = "Offset 0x${report.hexPreviewOffset.toString(16).uppercase().padStart(6, '0')} • ${report.totalMutatedSampleBytes} diffs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (report.totalMutatedSampleBytes > 0) CrimsonCorrupt else TextMuted
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onJumpToOffset(0) }) {
                                    Text("0x0", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                                }
                                IconButton(
                                    onClick = { onShiftHexOffset(-192) },
                                    modifier = Modifier.testTag("hex_prev_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous hex page", tint = TextPrimary)
                                }
                                IconButton(
                                    onClick = { onShiftHexOffset(192) },
                                    modifier = Modifier.testTag("hex_next_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next hex page", tint = TextPrimary)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GraphiteCard,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                report.hexRows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = row.offset.toString(16).uppercase().padStart(6, '0'),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            modifier = Modifier.width(54.dp)
                                        )
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            row.bytes.forEachIndexed { idx, b ->
                                                val isMutated = idx in row.mutatedIndices
                                                Text(
                                                    text = "%02X".format(b),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isMutated) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isMutated) CrimsonCorrupt else CyberCyan,
                                                    modifier = if (isMutated) {
                                                        Modifier
                                                            .background(CrimsonDim, RoundedCornerShape(3.dp))
                                                            .padding(horizontal = 2.dp)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                            }
                                        }
                                        Text(
                                            text = row.ascii,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Entry Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APK ARCHIVE ENTRIES (${report.entries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    Text(
                        text = "Tap entry to jump or corrupt",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            items(report.entries.take(80), key = { "${it.name}_${it.headerOffset}" }) { entry ->
                ApkEntryRow(
                    entry = entry,
                    onJumpToOffset = { onJumpToOffset(entry.headerOffset) },
                    onCorruptTarget = {
                        val scope = when (entry.category) {
                            EntryCategory.DEX -> TargetScope.CLASSES_DEX
                            EntryCategory.MANIFEST -> TargetScope.ANDROID_MANIFEST
                            EntryCategory.RESOURCES -> TargetScope.RESOURCES_ARSC
                            EntryCategory.SIGNATURE -> TargetScope.SIGNATURE_META
                            else -> TargetScope.ZIP_HEADERS
                        }
                        onCorruptEntryScope(scope)
                    }
                )
            }
        }
    }
}

@Composable
private fun ApkEntryRow(
    entry: ApkEntryInfo,
    onJumpToOffset: () -> Unit,
    onCorruptTarget: () -> Unit
) {
    val catColor = when (entry.category) {
        EntryCategory.MANIFEST -> AmberWarning
        EntryCategory.DEX -> CrimsonCorrupt
        EntryCategory.RESOURCES -> CyberCyan
        EntryCategory.SIGNATURE -> VioletParallel
        EntryCategory.NATIVE -> EmeraldIntact
        else -> TextSecondary
    }
    Surface(
        onClick = onJumpToOffset,
        shape = RoundedCornerShape(12.dp),
        color = GraphiteCard,
        border = BorderStroke(
            1.dp,
            if (entry.isHealthy) HairlineBorder else CrimsonCorrupt.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (entry.isHealthy) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (entry.isHealthy) EmeraldIntact else CrimsonCorrupt,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.category.name} • ${formatByteSize(entry.uncompressedSize.coerceAtLeast(0))} • CRC ${entry.crc32.toString(16).uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = catColor
                )
            }
            IconButton(
                onClick = onCorruptTarget,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = "Corrupt ${entry.name}",
                    tint = CrimsonCorrupt,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
