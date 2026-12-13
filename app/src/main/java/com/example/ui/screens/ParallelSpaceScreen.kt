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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ParallelTab
import com.example.ui.components.IntegrityBadge
import com.example.ui.components.formatByteSize
import com.example.ui.components.toColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonCorrupt
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDim
import com.example.ui.theme.VioletParallel

@Composable
fun ParallelSpaceScreen(
    tabs: List<ParallelTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onCreateTab: (Boolean) -> Unit,
    onCloneTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCompareWithActive: (String) -> Unit,
    onOpenFloatingMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, VioletParallel.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(VioletDim),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Layers, contentDescription = null, tint = VioletParallel)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Built-In Parallel Space", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(
                                        "Isolated multi-tab APK sandboxes (${tabs.size} active)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenFloatingMenu,
                                border = BorderStroke(1.dp, VioletParallel),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("parallel_screen_open_menu_button")
                            ) {
                                Text("Menu", color = VioletParallel)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onCreateTab(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parallel_new_apk_tab")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("New + APK")
                            }
                            OutlinedButton(
                                onClick = { onCreateTab(false) },
                                border = BorderStroke(1.dp, HairlineBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parallel_new_blank_tab")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Blank Tab", color = TextPrimary)
                            }
                        }
                    }
                }
            }

            val sortedTabs = tabs.sortedByDescending { it.isPinned }
            items(sortedTabs, key = { it.id }) { tab ->
                val isActive = tab.id == activeTabId
                val accent = tab.accent.toColor()
                Surface(
                    onClick = { onSelectTab(tab.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isActive) accent.copy(alpha = 0.12f) else GraphiteCard,
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) accent else HairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parallel_card_${tab.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Sandbox: ${tab.workspaceDirName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                            if (tab.report != null) {
                                IntegrityBadge(score = tab.report.integrityScore)
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ObsidianSurface,
                                    border = BorderStroke(1.dp, HairlineBorder)
                                ) {
                                    Text(
                                        "EMPTY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (tab.report != null) {
                                "${tab.sourceName ?: "APK"} • ${formatByteSize(tab.report.fileSizeBytes)} • ${tab.mutations.size} corruption passes"
                            } else {
                                "No APK loaded in this parallel space tab"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isActive) "● ACTIVE WORKSPACE" else "Tap to switch tab",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) accent else TextMuted
                            )
                            Row {
                                if (!isActive) {
                                    IconButton(onClick = { onCompareWithActive(tab.id) }) {
                                        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = "Compare with active", tint = CyberCyan)
                                    }
                                }
                                IconButton(onClick = { onTogglePin(tab.id) }) {
                                    Icon(
                                        imageVector = if (tab.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin tab",
                                        tint = if (tab.isPinned) AmberWarning else TextMuted
                                    )
                                }
                                IconButton(onClick = { onRenameTab(tab.id) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename tab", tint = TextSecondary)
                                }
                                IconButton(onClick = { onCloneTab(tab.id) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Clone tab", tint = VioletParallel)
                                }
                                if (tabs.size > 1) {
                                    IconButton(onClick = { onCloseTab(tab.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Close tab", tint = CrimsonCorrupt)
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
