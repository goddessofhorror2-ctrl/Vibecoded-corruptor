package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.CorruptionMode
import com.example.model.DeviceApkItem
import com.example.model.ParallelTab
import com.example.model.SubsystemHealth
import com.example.model.TabAccent
import com.example.model.TabComparisonResult
import com.example.model.TargetScope
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonCorrupt
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanDim
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.EmeraldIntact
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDim
import com.example.ui.theme.VioletParallel
import kotlin.math.roundToInt

fun TabAccent.toColor(): Color = when (this) {
    TabAccent.CYAN -> CyberCyan
    TabAccent.CRIMSON -> CrimsonCorrupt
    TabAccent.VIOLET -> VioletParallel
    TabAccent.AMBER -> AmberWarning
    TabAccent.EMERALD -> EmeraldIntact
}

fun TabAccent.toDimColor(): Color = when (this) {
    TabAccent.CYAN -> CyberCyanDim
    TabAccent.CRIMSON -> CrimsonDim
    TabAccent.VIOLET -> VioletDim
    TabAccent.AMBER -> AmberDim
    TabAccent.EMERALD -> EmeraldDim
}

fun formatByteSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}

@Composable
fun IntegrityBadge(score: Int, isStreaming: Boolean = false, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when {
        isStreaming -> Triple(CrimsonDim, CrimsonCorrupt, "LIVE • $score%")
        score >= 95 -> Triple(EmeraldDim, EmeraldIntact, "$score% INTACT")
        score >= 60 -> Triple(AmberDim, AmberWarning, "$score% MUTATED")
        else -> Triple(CrimsonDim, CrimsonCorrupt, "$score% CORRUPT")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SubsystemPillRow(health: SubsystemHealth, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SubsystemPill("ZIP", health.containerOk, Modifier.weight(1f))
        SubsystemPill("AXML", health.manifestOk, Modifier.weight(1f))
        SubsystemPill("DEX", health.dexOk, Modifier.weight(1f))
        SubsystemPill("RES", health.resourcesOk, Modifier.weight(1f))
        SubsystemPill("SIG", health.signatureOk, Modifier.weight(1f))
    }
}

@Composable
private fun SubsystemPill(label: String, ok: Boolean, modifier: Modifier = Modifier) {
    val fg = if (ok) EmeraldIntact else CrimsonCorrupt
    val bg = if (ok) EmeraldDim.copy(alpha = 0.7f) else CrimsonDim.copy(alpha = 0.85f)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier.padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (ok) "$label OK" else "$label ERR",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ParallelTabStrip(
    tabs: List<ParallelTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onOpenParallelMenu: () -> Unit,
    onNewTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenParallelMenu,
                shape = RoundedCornerShape(10.dp),
                color = VioletDim,
                border = BorderStroke(1.dp, VioletParallel.copy(alpha = 0.6f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("strip_parallel_menu_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = "Open Parallel Space menu",
                        tint = VioletParallel,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${tabs.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VioletParallel,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    val accentColor = tab.accent.toColor()
                    Surface(
                        onClick = { onSelectTab(tab.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) accentColor.copy(alpha = 0.16f) else GraphiteCard,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) accentColor else HairlineBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tab_chip_${tab.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            tab.isRealTimeStreaming -> CrimsonCorrupt
                                            tab.isCorrupted -> AmberWarning
                                            else -> accentColor
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 124.dp)
                            )
                            if (tab.report != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (tab.isRealTimeStreaming) "LIVE" else "${tab.report.integrityScore}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        tab.isRealTimeStreaming -> CrimsonCorrupt
                                        tab.report.integrityScore < 95 -> AmberWarning
                                        else -> EmeraldIntact
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onNewTab,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("strip_new_tab_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New Parallel Space tab",
                    tint = CyberCyan
                )
            }
        }
    }
}

@Composable
fun FloatingParallelOrb(
    tabCount: Int,
    streamingCount: Int,
    activeAccent: TabAccent,
    isMenuOpen: Boolean,
    onToggleMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val pillWidthPx = with(density) { 150.dp.toPx() }
        val pillHeightPx = with(density) { 52.dp.toPx() }
        val marginPx = with(density) { 16.dp.toPx() }

        var offsetX by remember(maxWidthPx) {
            mutableFloatStateOf((maxWidthPx - pillWidthPx - marginPx).coerceAtLeast(marginPx))
        }
        var offsetY by remember(maxHeightPx) {
            mutableFloatStateOf((maxHeightPx - pillHeightPx - marginPx * 2f).coerceAtLeast(marginPx))
        }

        val scale by animateFloatAsState(
            targetValue = if (isMenuOpen) 0.94f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "orbScale"
        )
        val infiniteTransition = rememberInfiniteTransition(label = "liveOrbPulse")
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
            label = "orbAlpha"
        )
        val accentColor = if (streamingCount > 0) CrimsonCorrupt else activeAccent.toColor()

        Surface(
            onClick = onToggleMenu,
            shape = RoundedCornerShape(26.dp),
            color = GraphiteElevated.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            border = BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(listOf(accentColor, VioletParallel))
            ),
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(width = 150.dp, height = 50.dp)
                .minimumInteractiveComponentSize()
                .pointerInput(maxWidthPx, maxHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x)
                            .coerceIn(marginPx, (maxWidthPx - pillWidthPx - marginPx).coerceAtLeast(marginPx))
                        offsetY = (offsetY + dragAmount.y)
                            .coerceIn(marginPx, (maxHeightPx - pillHeightPx - marginPx).coerceAtLeast(marginPx))
                    }
                }
                .testTag("floating_parallel_orb")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = "Parallel Space Menu",
                        tint = accentColor,
                        modifier = Modifier.size((20 * scale).dp)
                    )
                    if (streamingCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(CrimsonCorrupt)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (streamingCount > 0) "LIVE ($streamingCount)" else "PARALLEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (streamingCount > 0) CrimsonCorrupt else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$tabCount TABS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ParallelSpaceMenuOverlay(
    visible: Boolean,
    tabs: List<ParallelTab>,
    activeTabId: String,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCreateNewTab: (preloadSelf: Boolean) -> Unit,
    onCloneTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCompareWithActive: (String) -> Unit,
    onToggleStreamForTab: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.80f))
                .clickable(onClick = onDismiss)
                .navigationBarsPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 640.dp)
                    .clickable(enabled = false) {}
                    .testTag("parallel_space_menu_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.5.dp, VioletParallel.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VioletDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = VioletParallel
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Parallel Space Manager",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${tabs.size} isolated tabs • ${tabs.count { it.isRealTimeStreaming }} live streaming",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_parallel_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Parallel Space menu",
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onCreateNewTab(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_new_preloaded_tab")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New + APK")
                        }
                        OutlinedButton(
                            onClick = { onCloneTab(activeTabId) },
                            border = BorderStroke(1.dp, VioletParallel),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_clone_active_tab")
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = VioletParallel,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Clone Active", color = VioletParallel)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = HairlineBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        val sorted = tabs.sortedByDescending { it.isPinned }
                        items(sorted, key = { it.id }) { tab ->
                            val isActive = tab.id == activeTabId
                            val accent = tab.accent.toColor()
                            Surface(
                                onClick = { onSelectTab(tab.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActive) accent.copy(alpha = 0.12f) else GraphiteCard,
                                border = BorderStroke(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) accent else HairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("menu_tab_row_${tab.id}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(if (tab.isRealTimeStreaming) CrimsonCorrupt else accent)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = tab.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = tab.packageMetadata?.packageName ?: tab.sourceName ?: "Empty sandbox",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (tab.report != null) {
                                            IntegrityBadge(
                                                score = tab.report.integrityScore,
                                                isStreaming = tab.isRealTimeStreaming
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${tab.totalMutationsCount} passes • ${if (isActive) "ACTIVE" else "STANDBY"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) accent else TextMuted
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (tab.workingApkPath != null) {
                                                IconButton(
                                                    onClick = { onToggleStreamForTab(tab.id) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (tab.isRealTimeStreaming) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                        contentDescription = "Toggle live corruption stream",
                                                        tint = if (tab.isRealTimeStreaming) CrimsonCorrupt else EmeraldIntact,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            if (!isActive) {
                                                IconButton(
                                                    onClick = { onCompareWithActive(tab.id) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.CompareArrows,
                                                        contentDescription = "Compare with active tab",
                                                        tint = CyberCyan,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onTogglePin(tab.id) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (tab.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = "Pin tab",
                                                    tint = if (tab.isPinned) AmberWarning else TextMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRenameTab(tab.id) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = "Rename tab",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onCloneTab(tab.id) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.ContentCopy,
                                                    contentDescription = "Clone tab",
                                                    tint = VioletParallel,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            if (tabs.size > 1) {
                                                IconButton(
                                                    onClick = { onCloseTab(tab.id) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.DeleteOutline,
                                                        contentDescription = "Close tab",
                                                        tint = CrimsonCorrupt,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorruptActionMenuOverlay(
    visible: Boolean,
    activeTab: ParallelTab?,
    onDismiss: () -> Unit,
    onToggleRealTimeStream: () -> Unit,
    onSelectMode: (CorruptionMode) -> Unit,
    onSelectScope: (TargetScope) -> Unit,
    onIntensityChange: (Int) -> Unit,
    onIntervalChange: (Long) -> Unit,
    onPulseCorruptLive: (CorruptionMode, TargetScope, Int) -> Unit,
    onCorruptInNewParallelTab: (CorruptionMode, TargetScope, Int) -> Unit,
    onRestoreClean: () -> Unit,
    onExportApk: () -> Unit
) {
    AnimatedVisibility(
        visible = visible && activeTab != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        if (activeTab == null) return@AnimatedVisibility
        val report = activeTab.report
        val score = report?.integrityScore ?: 100

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss)
                .navigationBarsPadding()
                .padding(14.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = 620.dp)
                    .clickable(enabled = false) {}
                    .testTag("corrupt_action_menu_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.98f)),
                border = BorderStroke(
                    1.5.dp,
                    if (activeTab.isRealTimeStreaming) CrimsonCorrupt else CrimsonCorrupt.copy(alpha = 0.65f)
                )
            ) {
                LazyColumn(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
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
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(CrimsonDim),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = CrimsonCorrupt)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Real-Time Corruption HUD",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${activeTab.packageMetadata?.appLabel ?: activeTab.sourceName ?: activeTab.title} • ${activeTab.totalMutationsCount} pulses",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonCorrupt,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IntegrityBadge(score = score, isStreaming = activeTab.isRealTimeStreaming)
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_corrupt_menu_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close corruption menu", tint = TextSecondary)
                            }
                        }
                    }

                    // Live telemetry strip inside HUD
                    if (report != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GraphiteCard,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { score / 100f },
                                        color = when {
                                            score >= 95 -> EmeraldIntact
                                            score >= 60 -> AmberWarning
                                            else -> CrimsonCorrupt
                                        },
                                        trackColor = GraphiteElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    SubsystemPillRow(health = report.subsystemHealth)
                                    Text(
                                        text = activeTab.mutations.firstOrNull()?.summary
                                            ?: "Ready: ${report.totalMutatedSampleBytes} mutated bytes vs clean baseline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeTab.mutations.isNotEmpty()) AmberWarning else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Live Stream + Instant Pulse controls
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleRealTimeStream,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeTab.isRealTimeStreaming) AmberWarning else CrimsonCorrupt,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("menu_toggle_realtime_stream")
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isRealTimeStreaming) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (activeTab.isRealTimeStreaming) "Pause Stream" else "Live Stream",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    onPulseCorruptLive(
                                        activeTab.selectedMode,
                                        activeTab.selectedScope,
                                        activeTab.intensityPercent
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GraphiteElevated,
                                    contentColor = CrimsonCorrupt
                                ),
                                border = BorderStroke(1.dp, CrimsonCorrupt),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("menu_corrupt_in_place")
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+1 Pulse", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Live mode & target scope selectors inside menu
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("LIVE MODE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CorruptionMode.entries.forEach { mode ->
                                    val selected = activeTab.selectedMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectMode(mode) },
                                        label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CrimsonDim,
                                            selectedLabelColor = CrimsonCorrupt,
                                            containerColor = GraphiteCard,
                                            labelColor = TextSecondary
                                        )
                                    )
                                }
                            }

                            Text("LIVE TARGET", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TargetScope.entries.forEach { scope ->
                                    val selected = activeTab.selectedScope == scope
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectScope(scope) },
                                        label = { Text(scope.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CyberCyanDim,
                                            selectedLabelColor = CyberCyan,
                                            containerColor = GraphiteCard,
                                            labelColor = TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Live intensity & tick speed
                    item {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pulse Intensity", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    "${activeTab.intensityPercent}% • ${activeTab.streamIntervalMs}ms tick",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonCorrupt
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
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(350L to "Turbo", 650L to "Normal", 1200L to "Slow").forEach { (ms, label) ->
                                    val chosen = activeTab.streamIntervalMs == ms
                                    FilterChip(
                                        selected = chosen,
                                        onClick = { onIntervalChange(ms) },
                                        label = { Text("$label (${ms}ms)", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Parallel clone + Restore + Export
                    item {
                        CorruptMenuOptionRow(
                            title = "Fork & Corrupt in New Parallel Tab",
                            subtitle = "Spawns an isolated Parallel Space tab and opens Tab Manager",
                            accent = VioletParallel,
                            icon = Icons.Filled.Layers,
                            testTag = "menu_corrupt_new_parallel_tab",
                            onClick = {
                                onCorruptInNewParallelTab(
                                    activeTab.selectedMode,
                                    activeTab.selectedScope,
                                    activeTab.intensityPercent
                                )
                            }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestoreClean,
                                border = BorderStroke(1.dp, EmeraldIntact.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("menu_restore_clean")
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, tint = EmeraldIntact, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore Clean", color = EmeraldIntact)
                            }
                            Button(
                                onClick = onExportApk,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberCyan,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("menu_export_apk")
                            ) {
                                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export .APK")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CorruptMenuOptionRow(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GraphiteCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
fun DeviceApkPickerDialog(
    visible: Boolean,
    isLoading: Boolean,
    apks: List<DeviceApkItem>,
    onDismiss: () -> Unit,
    onSelectApk: (DeviceApkItem) -> Unit,
    onBrowseStorageApk: () -> Unit
) {
    if (!visible) return
    var query by remember { mutableStateOf("") }
    val filtered = remember(apks, query) {
        if (query.isBlank()) apks
        else apks.filter {
            it.appLabel.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Android, contentDescription = null, tint = CyberCyan)
                Spacer(Modifier.width(8.dp))
                Text("Load Any Device APK", color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps or packages") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CyberCyan)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { item ->
                            Surface(
                                onClick = { onSelectApk(item) },
                                shape = RoundedCornerShape(12.dp),
                                color = GraphiteCard,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("device_apk_${item.packageName}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.iconBitmap != null) {
                                        Image(
                                            bitmap = item.iconBitmap.asImageBitmap(),
                                            contentDescription = item.appLabel,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(
                                            Icons.Filled.Android,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.appLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${item.packageName} • ${formatByteSize(item.apkSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onBrowseStorageApk) {
                Text("Browse .APK File", color = CyberCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun RenameTabDialog(
    tab: ParallelTab?,
    onDismiss: () -> Unit,
    onConfirm: (String, TabAccent) -> Unit
) {
    if (tab == null) return
    var title by remember(tab.id) { mutableStateOf(tab.title) }
    var selectedAccent by remember(tab.id) { mutableStateOf(tab.accent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Customize Parallel Tab", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tab Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TabAccent.entries.forEach { accent ->
                        val color = accent.toColor()
                        val isChosen = accent == selectedAccent
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.25f))
                                .border(
                                    width = if (isChosen) 2.5.dp else 1.dp,
                                    color = color,
                                    shape = CircleShape
                                )
                                .clickable { selectedAccent = accent },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Icon(Icons.Filled.Check, contentDescription = accent.label, tint = color, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedAccent) },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun TabComparisonDialog(
    comparison: TabComparisonResult?,
    onDismiss: () -> Unit
) {
    if (comparison == null) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = CyberCyan)
                Spacer(Modifier.width(8.dp))
                Text("Parallel Tab Diff", color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GraphiteCard,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${comparison.leftTab.title} vs ${comparison.rightTab.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            "Raw Byte Divergence: ${comparison.byteDifferenceCount} / ${formatByteSize(comparison.comparedLength.toLong())}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonCorrupt
                        )
                        Text(
                            "Integrity Delta: ${if (comparison.integrityDelta >= 0) "+" else ""}${comparison.integrityDelta}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(comparison.entryDiffSummaries) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg)
            ) {
                Text("Close")
            }
        }
    )
}
