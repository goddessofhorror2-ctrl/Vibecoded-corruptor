package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CorruptionMode
import com.example.model.ParallelTab
import com.example.model.TargetScope
import com.example.ui.components.IntegrityBadge
import com.example.ui.components.SubsystemPillRow
import com.example.ui.components.formatByteSize
import com.example.ui.components.toColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonCorrupt
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldIntact
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletParallel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorrupterScreen(
    activeTab: ParallelTab?,
    onOpenDeviceApkPicker: () -> Unit,
    onImportApk: () -> Unit,
    onToggleRealTimeStream: () -> Unit,
    onOpenCorruptMenu: () -> Unit,
    onOpenParallelMenu: () -> Unit,
    onSelectMode: (CorruptionMode) -> Unit,
    onSelectScope: (TargetScope) -> Unit,
    onIntensityChange: (Int) -> Unit,
    onRestoreClean: () -> Unit,
    onExportApk: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeTab == null) return

    val infiniteTransition = rememberInfiniteTransition(label = "liveStreamBlink")
    val streamAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "streamBlinkAlpha"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Sandbox Viewport Card (Loaded App Preview + Real-Time Health)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    border = BorderStroke(
                        width = if (activeTab.isRealTimeStreaming) 1.5.dp else 1.dp,
                        color = if (activeTab.isRealTimeStreaming) CrimsonCorrupt else activeTab.accent.toColor().copy(alpha = 0.5f)
                    )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_parallel_lab_banner_1797203860795),
                            contentDescription = "HexSplit Lab live sandbox banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(162.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(162.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBg.copy(alpha = 0.45f),
                                            ObsidianBg.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val iconBmp = activeTab.packageMetadata?.iconBitmap
                                    if (iconBmp != null) {
                                        Image(
                                            bitmap = iconBmp.asImageBitmap(),
                                            contentDescription = activeTab.packageMetadata.appLabel,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ObsidianSurface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Android, contentDescription = null, tint = CyberCyan)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = activeTab.packageMetadata?.appLabel ?: activeTab.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeTab.packageMetadata?.let {
                                                "${it.packageName} • v${it.versionName}"
                                            } ?: activeTab.sourceName ?: "No APK loaded in this sandbox",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (activeTab.report != null) {
                                    IntegrityBadge(
                                        score = activeTab.report.integrityScore,
                                        isStreaming = activeTab.isRealTimeStreaming
                                    )
                                }
                            }

                            if (activeTab.report != null) {
                                SubsystemPillRow(health = activeTab.report.subsystemHealth)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .alpha(if (activeTab.isRealTimeStreaming) streamAlpha else 1f)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    activeTab.isRealTimeStreaming -> CrimsonCorrupt
                                                    activeTab.isCorrupted -> AmberWarning
                                                    else -> EmeraldIntact
                                                }
                                            )
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            activeTab.isRealTimeStreaming -> "REAL-TIME STREAMING • ${activeTab.totalMutationsCount} PASSES"
                                            activeTab.report != null -> "${activeTab.report.totalMutatedSampleBytes} B MUTATED • ${formatByteSize(activeTab.report.fileSizeBytes)}"
                                            else -> "SANDBOX IDLE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeTab.isRealTimeStreaming) CrimsonCorrupt else TextSecondary
                                    )
                                }
                                if (activeTab.workingApkPath != null) {
                                    Surface(
                                        onClick = onToggleRealTimeStream,
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (activeTab.isRealTimeStreaming) AmberWarning else CrimsonDim,
                                        border = BorderStroke(
                                            1.dp,
                                            if (activeTab.isRealTimeStreaming) AmberWarning else CrimsonCorrupt
                                        ),
                                        modifier = Modifier.testTag("sandbox_live_stream_toggle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (activeTab.isRealTimeStreaming) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = if (activeTab.isRealTimeStreaming) ObsidianBg else CrimsonCorrupt,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (activeTab.isRealTimeStreaming) "PAUSE" else "LIVE CORRUPT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (activeTab.isRealTimeStreaming) ObsidianBg else CrimsonCorrupt
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Source Import Row: Load Any Device APK or Browse Storage .APK
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenDeviceApkPicker,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("device_apks_button")
                    ) {
                        Icon(Icons.Filled.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load Any App APK")
                    }
                    OutlinedButton(
                        onClick = onImportApk,
                        border = BorderStroke(1.dp, VioletParallel.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_apk_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = VioletParallel, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Browse .APK", color = VioletParallel)
                    }
                }
            }

            // Live APK Runtime & Diagnostics Card
            if (activeTab.report != null) {
                val report = activeTab.report
                val meta = activeTab.packageMetadata
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("LIVE SANDBOX DIAGNOSTICS", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                                Text(
                                    text = "${report.entries.size} entries • ${report.dexCount} DEX",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberCyan
                                )
                            }

                            LinearProgressIndicator(
                                progress = { report.integrityScore / 100f },
                                color = when {
                                    report.integrityScore >= 95 -> EmeraldIntact
                                    report.integrityScore >= 60 -> AmberWarning
                                    else -> CrimsonCorrupt
                                },
                                trackColor = GraphiteElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "SHA: ${report.sha256.take(18)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                if (meta != null) {
                                    Text(
                                        text = "${meta.activityNames.size} Activities • ${meta.permissionNames.size} Perms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                report.diagnostics.take(4).forEach { diag ->
                                    val isHealthy = report.integrityScore >= 95 && report.diagnostics.size == 1
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isHealthy) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = if (isHealthy) EmeraldIntact else CrimsonCorrupt,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(diag, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fault Injection Controls + Open Live HUD Menu
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Tune, contentDescription = null, tint = CrimsonCorrupt, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("FAULT-INJECTION CONFIG", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Text(
                                text = "SEED #${activeTab.seed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CorruptionMode.entries.forEach { mode ->
                                val selected = activeTab.selectedMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectMode(mode) },
                                    label = { Text(mode.shortLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonDim,
                                        selectedLabelColor = CrimsonCorrupt,
                                        containerColor = GraphiteCard,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = HairlineBorder,
                                        selectedBorderColor = CrimsonCorrupt
                                    ),
                                    modifier = Modifier.testTag("mode_chip_${mode.name}")
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TargetScope.entries.forEach { scope ->
                                val selected = activeTab.selectedScope == scope
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectScope(scope) },
                                    label = { Text(scope.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyberCyan.copy(alpha = 0.16f),
                                        selectedLabelColor = CyberCyan,
                                        containerColor = GraphiteCard,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = HairlineBorder,
                                        selectedBorderColor = CyberCyan
                                    ),
                                    modifier = Modifier.testTag("scope_chip_${scope.name}")
                                )
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Corruption Intensity", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                Text(
                                    "${activeTab.intensityPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrimsonCorrupt,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = activeTab.intensityPercent.toFloat(),
                                onValueChange = { onIntensityChange(it.toInt()) },
                                valueRange = 1f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CrimsonCorrupt,
                                    activeTrackColor = CrimsonCorrupt,
                                    inactiveTrackColor = GraphiteElevated
                                ),
                                modifier = Modifier.testTag("intensity_slider")
                            )
                        }

                        Button(
                            onClick = onOpenCorruptMenu,
                            enabled = activeTab.workingApkPath != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonCorrupt,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("corrupt_apk_menu_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "OPEN REAL-TIME CORRUPTION MENU",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestoreClean,
                                enabled = activeTab.mutations.isNotEmpty(),
                                border = BorderStroke(1.dp, EmeraldIntact.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("restore_clean_button")
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, tint = EmeraldIntact, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore", color = EmeraldIntact)
                            }
                            OutlinedButton(
                                onClick = onExportApk,
                                enabled = activeTab.workingApkPath != null,
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_apk_button")
                            ) {
                                Icon(Icons.Filled.FileDownload, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export", color = CyberCyan)
                            }
                            OutlinedButton(
                                onClick = onOpenParallelMenu,
                                border = BorderStroke(1.dp, VioletParallel.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_tabs_shortcut_button")
                            ) {
                                Icon(Icons.Filled.Layers, contentDescription = null, tint = VioletParallel, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tabs", color = VioletParallel)
                            }
                        }
                    }
                }
            }

            if (activeTab.mutations.isNotEmpty()) {
                item {
                    Text(
                        text = "LIVE MUTATION STREAM (${activeTab.totalMutationsCount} TOTAL)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
                items(activeTab.mutations.take(8), key = { it.id }) { event ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GraphiteCard,
                        border = BorderStroke(1.dp, CrimsonCorrupt.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${event.mode.label} • ${event.scope.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrimsonCorrupt
                                )
                                Text(
                                    text = "${event.bytesMutated} B",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberWarning
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = event.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
