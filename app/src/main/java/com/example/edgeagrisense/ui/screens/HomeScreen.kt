package com.example.edgeagrisense.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeagrisense.data.DiseaseRemedy
import com.example.edgeagrisense.data.ScanRecord
import com.example.edgeagrisense.data.ScanStorage
import com.example.edgeagrisense.ui.components.*
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.localization.StringsProvider
import com.example.edgeagrisense.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val englishScanDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH)

private val marathiScanDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.Builder().setLanguage("mr").setRegion("IN").build())

fun formatScanTimestamp(timestampMs: Long, isMarathi: Boolean = false): String =
    Instant.ofEpochMilli(timestampMs)
        .atZone(ZoneId.systemDefault())
        .format(if (isMarathi) marathiScanDateFormatter else englishScanDateFormatter)

@Composable
fun HomeScreen(
    strings: AppStrings,
    isMarathi: Boolean,
    remedies: List<DiseaseRemedy>,
    recentScans: List<ScanRecord>,
    listState: LazyListState = rememberLazyListState(),
    showBottomBar: Boolean = true,
    onToggleLanguage: (Boolean) -> Unit,
    onOpenScanner: () -> Unit,
    onPickGallery: () -> Unit,
    onViewAllGuide: () -> Unit,
    onOpenGuideForRemedy: (DiseaseRemedy) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSavedScan: (ScanRecord) -> Unit,
    onOpenAbout: () -> Unit = {},
    onSelectBottomTab: (BottomNavTab) -> Unit
) {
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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EdgeAgriSenseWordmark(fontSize = 19.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LanguageTogglePill(isMarathi = isMarathi, onToggle = onToggleLanguage)
                            Surface(
                                onClick = onOpenAbout,
                                shape = CircleShape,
                                color = CanvasBg,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = EasIcons.InfoOutline,
                                        contentDescription = strings.aboutTitle,
                                        tint = Forest,
                                        modifier = Modifier.size(18.dp)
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
                    selectedTab = BottomNavTab.HOME,
                    strings = strings,
                    onSelectTab = onSelectBottomTab
                )
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            BottomCenterScanButton(
                label = strings.scanShort,
                onClick = onOpenScanner
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "hero", contentType = "hero") {
                HeroScanCard(
                    strings = strings,
                    onScanClick = onOpenScanner,
                    onGalleryClick = onPickGallery
                )
            }

            item(key = "conditions", contentType = "conditions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.supportedConditions,
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink
                        )
                        Text(
                            text = strings.viewAll,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Forest,
                            modifier = Modifier.clickable(onClick = onViewAllGuide)
                        )
                    }

                    val pairs = remedies.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        pairs.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { remedy ->
                                    SupportedConditionMiniCard(
                                        remedy = remedy,
                                        isMarathi = isMarathi,
                                        onClick = { onOpenGuideForRemedy(remedy) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "recent_scans", contentType = "recent_scans") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.recentScans,
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink
                        )
                        Text(
                            text = strings.historyLink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Forest,
                            modifier = Modifier.clickable(onClick = onOpenHistory)
                        )
                    }

                    if (recentScans.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.noScansYet,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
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
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentScans.take(3).forEach { scan ->
                                ScanHistoryRowCard(
                                    record = scan,
                                    isMarathi = isMarathi,
                                    onClick = { onOpenSavedScan(scan) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomCenterScanButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, Gold.copy(alpha = 0.72f)),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(Forest, ForestLight)))
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = EasIcons.CameraAlt,
                contentDescription = label,
                tint = SurfaceWhite,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                color = SurfaceWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
private fun HeroScanCard(
    strings: AppStrings,
    onScanClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(Forest, ForestMid, ForestLight)
                    )
                )
                .padding(20.dp)
        ) {
            // Subtle golden circuit accent matching the HTML mockup
            Canvas(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 18.dp, y = (-18).dp)
            ) {
                val path1 = Path().apply {
                    moveTo(20f, 10f)
                    lineTo(90f, 10f)
                    quadraticTo(108f, 10f, 108f, 28f)
                    lineTo(108f, 100f)
                }
                drawPath(path1, Gold.copy(alpha = 0.28f), style = Stroke(width = 4f))
                drawCircle(Gold.copy(alpha = 0.28f), radius = 5f, center = Offset(20f, 10f))
                val path2 = Path().apply {
                    moveTo(40f, 28f)
                    lineTo(86f, 28f)
                    lineTo(86f, 86f)
                }
                drawPath(path2, Gold.copy(alpha = 0.22f), style = Stroke(width = 3f))
                drawCircle(Gold.copy(alpha = 0.22f), radius = 4f, center = Offset(40f, 28f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Gold.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = strings.heroPill,
                        color = GoldText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.heroTitle,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SurfaceWhite,
                        lineHeight = 26.sp
                    )
                    Text(
                        text = strings.heroDesc,
                        fontSize = 12.5.sp,
                        color = SurfaceWhite.copy(alpha = 0.88f),
                        lineHeight = 18.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceWhite,
                            contentColor = Forest
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1.35f).heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = EasIcons.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = strings.scanRiceLeaf,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onGalleryClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SurfaceWhite.copy(alpha = 0.14f),
                            contentColor = SurfaceWhite
                        ),
                        border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.38f)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = EasIcons.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.gallery,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportedConditionMiniCard(
    remedy: DiseaseRemedy,
    isMarathi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PathogenTag(
                category = remedy.category,
                label = StringsProvider.localizeCategory(remedy.category, isMarathi)
            )
            Text(
                text = if (isMarathi) remedy.diseaseNameLocal else remedy.diseaseNameEng,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isMarathi) remedy.summaryMr else remedy.summaryEn,
                fontSize = 11.sp,
                color = InkMuted,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ScanHistoryRowCard(
    record: ScanRecord,
    isMarathi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbBitmap by produceState<ImageBitmap?>(
        initialValue = ScanStorage.getCachedThumbnail(record.imagePath, 160),
        key1 = record.imagePath
    ) {
        if (value == null) {
            value = ScanStorage.loadThumbnailAsync(record.imagePath, 160)
        }
    }
    val formattedDate = remember(record.timestampMs, isMarathi) {
        formatScanTimestamp(record.timestampMs, isMarathi)
    }
    val titleText = if (isMarathi) record.diseaseNameLocal else record.diseaseNameEng
    val localizedCategory = StringsProvider.localizeCategory(record.category, isMarathi)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LeafTint),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = titleText,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = EasIcons.Eco,
                        contentDescription = null,
                        tint = Forest
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titleText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$localizedCategory • $formattedDate",
                    fontSize = 11.5.sp,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ConfidenceScorePill(
                confidence = record.confidence,
                isHealthy = record.isHealthy
            )
        }
    }
}
