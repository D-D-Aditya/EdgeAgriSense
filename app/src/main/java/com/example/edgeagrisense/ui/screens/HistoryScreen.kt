package com.example.edgeagrisense.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeagrisense.data.ScanRecord
import com.example.edgeagrisense.data.ScanStorage
import com.example.edgeagrisense.ui.components.BottomNavTab
import com.example.edgeagrisense.ui.components.EasBottomNavBar
import com.example.edgeagrisense.ui.components.EasIcons
import com.example.edgeagrisense.ui.components.OfflineReadyChip
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.theme.*

private enum class HistoryFilter { ALL, DISEASED, HEALTHY, FUNGAL, BACTERIAL }

@Composable
fun HistoryScreen(
    strings: AppStrings,
    isMarathi: Boolean,
    records: List<ScanRecord>,
    listState: LazyListState = rememberLazyListState(),
    showBottomBar: Boolean = true,
    onOpenScan: (ScanRecord) -> Unit,
    onDeleteScan: (ScanRecord) -> Unit,
    onClearAll: () -> Unit,
    onSelectBottomTab: (BottomNavTab) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var showClearDialog by remember { mutableStateOf(false) }

    val totalCount = records.size
    val diseasedCount = remember(records) { records.count { !it.isHealthy } }
    val healthyCount = remember(records) { records.count { it.isHealthy } }

    val filteredRecords = remember(records, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> records
            HistoryFilter.DISEASED -> records.filter { !it.isHealthy }
            HistoryFilter.HEALTHY -> records.filter { it.isHealthy }
            HistoryFilter.FUNGAL -> records.filter { it.category.equals("Fungal", ignoreCase = true) }
            HistoryFilter.BACTERIAL -> records.filter { it.category.equals("Bacterial", ignoreCase = true) }
        }
    }

    // Instagram-style scroll-ahead thumbnail prefetching
    LaunchedEffect(listState, filteredRecords) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible
        }.collect { lastIdx ->
            if (filteredRecords.isNotEmpty()) {
                val start = (lastIdx - 2).coerceAtLeast(0)
                val end = (lastIdx + 10).coerceAtMost(filteredRecords.size)
                if (start < end) {
                    ScanStorage.prefetchThumbnails(filteredRecords.subList(start, end).map { it.imagePath })
                }
            }
        }
    }

    Scaffold(
        containerColor = CanvasBg,
        contentWindowInsets = if (showBottomBar) ScaffoldDefaults.contentWindowInsets else WindowInsets(0),
        topBar = {
            Surface(color = SurfaceWhite) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.scanHistoryTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Ink
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OfflineReadyChip(text = strings.storedLocally)
                            if (records.isNotEmpty()) {
                                TextButton(onClick = { showClearDialog = true }) {
                                    Text(
                                        text = strings.clearHistory,
                                        fontSize = 12.sp,
                                        color = Danger,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                EasBottomNavBar(
                    selectedTab = BottomNavTab.HISTORY,
                    strings = strings,
                    onSelectTab = onSelectBottomTab
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "stats", contentType = "stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatSummaryBox(
                        value = totalCount.toString(),
                        label = strings.totalScans,
                        valueColor = Forest,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryBox(
                        value = diseasedCount.toString(),
                        label = strings.diseasedLabel,
                        valueColor = Danger,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryBox(
                        value = healthyCount.toString(),
                        label = strings.healthyLabel,
                        valueColor = Leaf,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "filters", contentType = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill(strings.filterAll, selectedFilter == HistoryFilter.ALL) {
                        selectedFilter = HistoryFilter.ALL
                    }
                    FilterPill(strings.filterDiseased, selectedFilter == HistoryFilter.DISEASED) {
                        selectedFilter = HistoryFilter.DISEASED
                    }
                    FilterPill(strings.filterHealthy, selectedFilter == HistoryFilter.HEALTHY) {
                        selectedFilter = HistoryFilter.HEALTHY
                    }
                    FilterPill(strings.filterFungal, selectedFilter == HistoryFilter.FUNGAL) {
                        selectedFilter = HistoryFilter.FUNGAL
                    }
                    FilterPill(strings.filterBacterial, selectedFilter == HistoryFilter.BACTERIAL) {
                        selectedFilter = HistoryFilter.BACTERIAL
                    }
                }
            }

            if (filteredRecords.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.noScansYet,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                            Text(
                                text = strings.noScansDesc,
                                fontSize = 12.sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredRecords,
                    key = { it.id },
                    contentType = { "scan_row" }
                ) { record ->
                    Row(
                        modifier = Modifier.animateItem(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScanHistoryRowCard(
                            record = record,
                            isMarathi = isMarathi,
                            onClick = { onOpenScan(record) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteScan(record) }) {
                            Icon(
                                imageVector = EasIcons.DeleteOutline,
                                contentDescription = strings.deleteContentDesc,
                                tint = InkSubtle
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.clearHistory, fontWeight = FontWeight.Bold, color = Ink) },
            text = { Text(strings.clearHistoryConfirm, color = InkMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = SurfaceWhite)
                ) {
                    Text(strings.clearHistory)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun StatSummaryBox(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkMuted
            )
        }
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Forest else SurfaceWhite,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Forest else BorderSubtle,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) SurfaceWhite else InkMuted,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "chip_text"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}
