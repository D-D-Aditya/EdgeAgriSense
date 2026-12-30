package com.example.edgeagrisense.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.edgeagrisense.audio.OfflineTtsManager
import com.example.edgeagrisense.data.DiseaseRemedy
import com.example.edgeagrisense.ui.components.EasIcons
import com.example.edgeagrisense.ui.components.LanguageTogglePill
import com.example.edgeagrisense.ui.components.OfflineReadyChip
import com.example.edgeagrisense.ui.components.PathogenTag
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.localization.StringsProvider
import com.example.edgeagrisense.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ClassScoreItem(
    val label: String,
    val score: Float
)

data class DiagnosisReportUiState(
    val remedy: DiseaseRemedy,
    val confidence: Float,
    val breakdown: List<ClassScoreItem>,
    val previewBitmap: Bitmap?,
    val source: String,
    val inferenceTimeMs: Long,
    val timestampMs: Long,
    val isSaved: Boolean
)

@Composable
fun DiagnosisResultScreen(
    report: DiagnosisReportUiState,
    remedies: List<DiseaseRemedy> = emptyList(),
    strings: AppStrings,
    isMarathi: Boolean,
    ttsManager: OfflineTtsManager,
    onBack: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onSaveScan: () -> Unit,
    onScanAnother: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showZoomDialog by remember { mutableStateOf(false) }

    val formattedTime = remember(report.timestampMs, isMarathi) {
        formatScanTimestamp(report.timestampMs, isMarathi)
    }
    val localizedDiseaseName = if (isMarathi) report.remedy.diseaseNameLocal else report.remedy.diseaseNameEng
    val localizedCategory = StringsProvider.localizeCategory(report.remedy.category, isMarathi)
    val localizedSource = StringsProvider.localizeSource(report.source, isMarathi)

    val shareText = remember(report, selectedTab, isMarathi, strings) {
        val r = report.remedy
        val pct = String.format(Locale.US, "%.1f", report.confidence * 100f)
        val treatmentText = when (selectedTab) {
            0 -> if (isMarathi) r.organicCareMr else r.organicCareEn
            1 -> if (isMarathi) r.chemicalTreatmentMr else r.chemicalTreatmentEn
            else -> if (isMarathi) r.preventionMr else r.preventionEn
        }
        buildString {
            appendLine(strings.shareReportHeader)
            appendLine("${strings.shareConditionLabel}: $localizedDiseaseName")
            appendLine("${strings.shareConfidenceLabel}: $pct% • ${strings.shareSourceLabel}: $localizedSource")
            appendLine("${strings.shareSymptomsLabel}: ${if (isMarathi) r.symptomsMr else r.symptomsEn}")
            appendLine("${strings.shareTreatmentLabel}: $treatmentText")
            append(strings.safetyAdvisory)
        }
    }

    DisposableEffect(Unit) {
        onDispose { ttsManager.stop() }
    }

    Scaffold(
        containerColor = CanvasBg,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = onBack,
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.backContentDesc,
                                        tint = Ink
                                    )
                                }
                            }
                            Text(
                                text = strings.diagnosisReport,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LanguageTogglePill(isMarathi = isMarathi, onToggle = onToggleLanguage)
                            Surface(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, strings.diagnosisReport))
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = strings.shareContentDesc,
                                        tint = Ink,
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
            Surface(color = SurfaceWhite) {
                Column {
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSaveScan,
                            enabled = !report.isSaved,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (report.isSaved) LeafBorder else BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (report.isSaved) LeafTint else SurfaceWhite,
                                contentColor = if (report.isSaved) Forest else Ink,
                                disabledContainerColor = LeafTint,
                                disabledContentColor = Forest
                            ),
                            modifier = Modifier.widthIn(min = 104.dp).heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (report.isSaved) strings.savedReport else strings.saveReport,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }

                        Button(
                            onClick = onScanAnother,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Forest,
                                contentColor = SurfaceWhite
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = strings.scanAnotherLeaf,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTabletLayout = maxWidth >= 600.dp

            if (isTabletLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(300.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TabletLeafPreviewCard(
                            bitmap = report.previewBitmap,
                            cropZoomLabel = strings.cropZoomLabel,
                            onClick = { if (report.previewBitmap != null) showZoomDialog = true }
                        )
                        ConfidenceBreakdownCard(
                            report = report,
                            remedies = remedies,
                            isMarathi = isMarathi,
                            strings = strings
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DiagnosisTitleCard(
                            remedy = report.remedy,
                            isMarathi = isMarathi,
                            strings = strings,
                            subtitle = "$localizedCategory • $formattedTime • $localizedSource (${report.inferenceTimeMs} ${strings.msUnit})"
                        )
                        TtsVoiceBar(
                            report = report,
                            selectedTab = selectedTab,
                            isMarathi = isMarathi,
                            strings = strings,
                            ttsManager = ttsManager
                        )
                        SymptomsChecklistCard(remedy = report.remedy, isMarathi = isMarathi, strings = strings)
                        TabbedRemediesCard(
                            remedy = report.remedy,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            isMarathi = isMarathi,
                            strings = strings
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MobileHeroDiagnosisCard(
                        report = report,
                        isMarathi = isMarathi,
                        strings = strings,
                        subtitle = "$localizedCategory • $formattedTime • $localizedSource",
                        onZoomClick = { if (report.previewBitmap != null) showZoomDialog = true }
                    )
                    ConfidenceBreakdownCard(
                        report = report,
                        remedies = remedies,
                        isMarathi = isMarathi,
                        strings = strings
                    )
                    TtsVoiceBar(
                        report = report,
                        selectedTab = selectedTab,
                        isMarathi = isMarathi,
                        strings = strings,
                        ttsManager = ttsManager
                    )
                    SymptomsChecklistCard(remedy = report.remedy, isMarathi = isMarathi, strings = strings)
                    TabbedRemediesCard(
                        remedy = report.remedy,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        isMarathi = isMarathi,
                        strings = strings
                    )
                }
            }
        }
    }

    if (showZoomDialog && report.previewBitmap != null) {
        ZoomableCropDialog(
            bitmap = report.previewBitmap,
            closeContentDesc = strings.closeContentDesc,
            onDismiss = { showZoomDialog = false }
        )
    }
}

@Composable
private fun MobileHeroDiagnosisCard(
    report: DiagnosisReportUiState,
    isMarathi: Boolean,
    strings: AppStrings,
    subtitle: String,
    onZoomClick: () -> Unit
) {
    val diseaseTitle = if (isMarathi) report.remedy.diseaseNameLocal else report.remedy.diseaseNameEng
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, Gold, RoundedCornerShape(16.dp))
                    .background(Color(0xFF1B2C1D))
                    .clickable(onClick = onZoomClick)
            ) {
                if (report.previewBitmap != null) {
                    Image(
                        bitmap = report.previewBitmap.asImageBitmap(),
                        contentDescription = diseaseTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = EasIcons.Eco,
                        contentDescription = null,
                        tint = Leaf,
                        modifier = Modifier.align(Alignment.Center).size(36.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CameraBg.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = strings.tapZoom,
                        color = SurfaceWhite,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusBadgesRow(remedy = report.remedy, isMarathi = isMarathi, strings = strings)
                Text(
                    text = diseaseTitle,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    lineHeight = 23.sp
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
private fun TabletLeafPreviewCard(
    bitmap: Bitmap?,
    cropZoomLabel: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .border(2.dp, Gold, RoundedCornerShape(18.dp))
            .background(Color(0xFF1B2C1D))
            .clickable(onClick = onClick)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CameraBg.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Text(
                text = cropZoomLabel,
                color = SurfaceWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun DiagnosisTitleCard(
    remedy: DiseaseRemedy,
    isMarathi: Boolean,
    strings: AppStrings,
    subtitle: String
) {
    val diseaseTitle = if (isMarathi) remedy.diseaseNameLocal else remedy.diseaseNameEng
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadgesRow(remedy = remedy, isMarathi = isMarathi, strings = strings)
                PathogenTag(
                    category = remedy.category,
                    label = StringsProvider.localizeCategory(remedy.category, isMarathi)
                )
            }
            Text(
                text = diseaseTitle,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Text(text = subtitle, fontSize = 11.5.sp, color = InkMuted)
        }
    }
}

@Composable
private fun StatusBadgesRow(
    remedy: DiseaseRemedy,
    isMarathi: Boolean,
    strings: AppStrings
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (remedy.isHealthy) LeafTint else DangerTint
        ) {
            Text(
                text = if (remedy.isHealthy) strings.healthyStatus else strings.diseaseDetected,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (remedy.isHealthy) Forest else Danger,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        if (!remedy.isHealthy) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = WarningTint
            ) {
                Text(
                    text = if (isMarathi) remedy.severityMr else remedy.severityEn,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Warning,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private fun resolveBreakdownLabel(
    rawLabel: String,
    remedies: List<DiseaseRemedy>,
    isMarathi: Boolean
): String {
    val matched = remedies.firstOrNull {
        it.canonicalKey.equals(rawLabel, ignoreCase = true) ||
            it.diseaseNameEng.equals(rawLabel, ignoreCase = true) ||
            it.diseaseNameLocal.equals(rawLabel, ignoreCase = true)
    }
    if (matched != null) {
        return if (isMarathi) matched.diseaseNameLocal else matched.diseaseNameEng
    }
    return when (rawLabel.trim().lowercase()) {
        "bacterial leaf blight" -> if (isMarathi) "जिवाणू करपा" else "Bacterial Leaf Blight"
        "brown spot" -> if (isMarathi) "तपकिरी ठिपके" else "Brown Spot"
        "leaf smut" -> if (isMarathi) "काजळी रोग" else "Leaf Smut"
        "healthy", "healthy crop" -> if (isMarathi) "निरोगी पीक" else "Healthy Crop"
        else -> rawLabel
    }
}

@Composable
private fun ConfidenceBreakdownCard(
    report: DiagnosisReportUiState,
    remedies: List<DiseaseRemedy>,
    isMarathi: Boolean,
    strings: AppStrings
) {
    val pctString = String.format(Locale.US, "%.1f%%", report.confidence * 100f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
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
                Column {
                    Text(
                        text = strings.aiMatchConfidence,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink
                    )
                    Text(
                        text = strings.preprocessingSubtitle,
                        fontSize = 11.sp,
                        color = InkMuted
                    )
                }
                Text(
                    text = pctString,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Forest
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFE8EFE6))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(report.confidence.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Forest, Leaf)))
                )
            }

            if (report.breakdown.isNotEmpty()) {
                HorizontalDivider(color = BorderSubtle)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    report.breakdown.take(4).forEachIndexed { idx, item ->
                        val itemLabel = resolveBreakdownLabel(item.label, remedies, isMarathi)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. $itemLabel",
                                fontSize = 12.sp,
                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (idx == 0) Forest else InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(78.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFEEF2EC))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(item.score.coerceIn(0f, 1f))
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (idx == 0) Forest else Gold)
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f%%", item.score * 100f),
                                fontSize = 12.sp,
                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                color = if (idx == 0) Ink else InkMuted,
                                modifier = Modifier.width(46.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.thresholdAdvisory,
                fontSize = 11.sp,
                color = InkMuted,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun TtsVoiceBar(
    report: DiagnosisReportUiState,
    selectedTab: Int,
    isMarathi: Boolean,
    strings: AppStrings,
    ttsManager: OfflineTtsManager
) {
    val r = report.remedy
    val spokenText = remember(report, selectedTab, isMarathi) {
        if (isMarathi) {
            val action = when (selectedTab) {
                0 -> r.organicCareMr
                1 -> r.chemicalTreatmentMr
                else -> r.preventionMr
            }
            "${r.diseaseNameLocal}. लक्षणे: ${r.symptomsMr.replace("\n", " ")}. उपचार: $action"
        } else {
            val action = when (selectedTab) {
                0 -> r.organicCareEn
                1 -> r.chemicalTreatmentEn
                else -> r.preventionEn
            }
            "${r.diseaseNameEng}. Symptoms: ${r.symptomsEn.replace("\n", " ")}. Treatment: $action"
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ForestTint,
        border = BorderStroke(1.dp, Color(0xFFC8E1CF)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (ttsManager.isSpeaking) ttsManager.stop() else ttsManager.speak(spokenText, isMarathi)
            }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Forest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (ttsManager.isSpeaking) EasIcons.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = SurfaceWhite
                        )
                    }
                    Column {
                        Text(
                            text = if (ttsManager.isSpeaking) strings.stopAudio else strings.listenToRemedy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ForestDark
                        )
                        Text(
                            text = strings.ttsSubtitle,
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                }
                OfflineReadyChip(text = strings.voiceChipLabel)
            }

            HorizontalDivider(color = Color(0xFFC8E1CF).copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.voiceSpeedLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val speedOptions = listOf(
                        0.75f to if (isMarathi) "०.७५×" else "0.75×",
                        1.0f to if (isMarathi) "१×" else "1×",
                        1.25f to if (isMarathi) "१.२५×" else "1.25×"
                    )
                    speedOptions.forEach { (rate, label) ->
                        val selected = kotlin.math.abs(ttsManager.speechRate - rate) < 0.05f
                        Surface(
                            onClick = {
                                val wasSpeaking = ttsManager.isSpeaking
                                ttsManager.updateSpeechRate(rate)
                                if (wasSpeaking) {
                                    ttsManager.speak(spokenText, isMarathi)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) Forest else SurfaceWhite,
                            border = BorderStroke(1.dp, if (selected) Forest else Color(0xFFC8E1CF))
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) SurfaceWhite else ForestDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            ttsManager.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    fontSize = 11.sp,
                    color = Warning,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SymptomsChecklistCard(
    remedy: DiseaseRemedy,
    isMarathi: Boolean,
    strings: AppStrings
) {
    val primaryBullets = remember(remedy, isMarathi) {
        (if (isMarathi) remedy.symptomsMr else remedy.symptomsEn)
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.visualSymptoms,
                style = MaterialTheme.typography.titleMedium,
                color = Ink
            )
            primaryBullets.forEach { bullet ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Leaf)
                    )
                    Text(
                        text = bullet,
                        fontSize = 12.5.sp,
                        color = Ink,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TabbedRemediesCard(
    remedy: DiseaseRemedy,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    isMarathi: Boolean,
    strings: AppStrings
) {
    val tabLabels = listOf(strings.tabOrganic, strings.tabChemical, strings.tabPrevention)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.recommendedActions,
                style = MaterialTheme.typography.titleMedium,
                color = Ink
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CanvasBg)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabLabels.forEachIndexed { index, label ->
                    val active = selectedTab == index
                    val tabBg by animateColorAsState(
                        targetValue = if (active) Forest else Color.Transparent,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "remedy_tab_bg_$index"
                    )
                    val tabTextColor by animateColorAsState(
                        targetValue = if (active) SurfaceWhite else InkMuted,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "remedy_tab_fg_$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(tabBg)
                            .clickable { onSelectTab(index) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tabTextColor,
                            maxLines = 1
                        )
                    }
                }
            }

            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(140, easing = FastOutSlowInEasing),
                label = "remedy_panel_switch"
            ) { tab ->
                val (heading, primaryText) = when (tab) {
                    0 -> (if (isMarathi) remedy.organicHeadingMr else remedy.organicHeadingEn) to
                        (if (isMarathi) remedy.organicCareMr else remedy.organicCareEn)
                    1 -> (if (isMarathi) remedy.chemicalHeadingMr else remedy.chemicalHeadingEn) to
                        (if (isMarathi) remedy.chemicalTreatmentMr else remedy.chemicalTreatmentEn)
                    else -> (if (isMarathi) remedy.preventionHeadingMr else remedy.preventionHeadingEn) to
                        (if (isMarathi) remedy.preventionMr else remedy.preventionEn)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFAFDF9),
                    border = BorderStroke(1.dp, Color(0xFFDCE8D8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = heading,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Forest
                        )
                        Text(
                            text = primaryText,
                            fontSize = 12.5.sp,
                            color = Ink,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GoldTint,
                border = BorderStroke(1.dp, Color(0xFFEBD7A0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = GoldDark,
                        modifier = Modifier.size(16.dp).padding(top = 1.dp)
                    )
                    Text(
                        text = strings.safetyAdvisory,
                        fontSize = 11.5.sp,
                        color = SafetyText,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableCropDialog(
    bitmap: Bitmap,
    closeContentDesc: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                    }
                }
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(SurfaceWhite.copy(alpha = 0.18f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = closeContentDesc,
                    tint = SurfaceWhite
                )
            }
        }
    }
}
