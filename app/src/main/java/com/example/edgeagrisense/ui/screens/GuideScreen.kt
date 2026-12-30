package com.example.edgeagrisense.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeagrisense.data.DiseaseRemedy
import com.example.edgeagrisense.ui.components.*
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.localization.StringsProvider
import com.example.edgeagrisense.ui.theme.*

private enum class GuideCategoryFilter { ALL, BACTERIAL, FUNGAL, HEALTHY }

@Composable
fun GuideScreen(
    strings: AppStrings,
    isMarathi: Boolean,
    remedies: List<DiseaseRemedy>,
    initialExpandedRemedyId: Int?,
    listState: LazyListState = rememberLazyListState(),
    showBottomBar: Boolean = true,
    onToggleLanguage: (Boolean) -> Unit,
    onOpenAbout: () -> Unit = {},
    onSelectBottomTab: (BottomNavTab) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(GuideCategoryFilter.ALL) }
    var expandedId by remember(initialExpandedRemedyId) { mutableStateOf(initialExpandedRemedyId) }

    val filteredRemedies = remember(remedies, searchQuery, selectedCategory) {
        remedies.filter { item ->
            val matchesCategory = when (selectedCategory) {
                GuideCategoryFilter.ALL -> true
                GuideCategoryFilter.BACTERIAL -> item.category.equals("Bacterial", ignoreCase = true)
                GuideCategoryFilter.FUNGAL -> item.category.equals("Fungal", ignoreCase = true)
                GuideCategoryFilter.HEALTHY -> item.category.equals("Healthy", ignoreCase = true)
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.diseaseNameEng.contains(q, ignoreCase = true) ||
                item.diseaseNameLocal.contains(q, ignoreCase = true) ||
                item.summaryEn.contains(q, ignoreCase = true) ||
                item.symptomsEn.contains(q, ignoreCase = true) ||
                item.chemicalTreatmentEn.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.diseaseGuideTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Ink
                        )
                        LanguageTogglePill(isMarathi = isMarathi, onToggle = onToggleLanguage)
                    }
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                EasBottomNavBar(
                    selectedTab = BottomNavTab.GUIDE,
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
            item(key = "search", contentType = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = InkSubtle
                        )
                    },
                    placeholder = {
                        Text(strings.searchPlaceholder, fontSize = 13.sp, color = InkSubtle)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = Forest,
                        unfocusedBorderColor = BorderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "filters", contentType = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill("${strings.filterAll} (${remedies.size})", selectedCategory == GuideCategoryFilter.ALL) {
                        selectedCategory = GuideCategoryFilter.ALL
                    }
                    FilterPill(strings.filterBacterial, selectedCategory == GuideCategoryFilter.BACTERIAL) {
                        selectedCategory = GuideCategoryFilter.BACTERIAL
                    }
                    FilterPill(strings.filterFungal, selectedCategory == GuideCategoryFilter.FUNGAL) {
                        selectedCategory = GuideCategoryFilter.FUNGAL
                    }
                    FilterPill(strings.filterHealthy, selectedCategory == GuideCategoryFilter.HEALTHY) {
                        selectedCategory = GuideCategoryFilter.HEALTHY
                    }
                }
            }

            items(
                items = filteredRemedies,
                key = { it.id },
                contentType = { "guide_card" }
            ) { remedy ->
                GuideConditionCard(
                    remedy = remedy,
                    expanded = expandedId == remedy.id,
                    isMarathi = isMarathi,
                    strings = strings,
                    onToggleExpand = {
                        expandedId = if (expandedId == remedy.id) null else remedy.id
                    }
                )
            }

            item(key = "about", contentType = "about") {
                AboutEdgeAgriSenseCard(strings = strings, onClick = onOpenAbout)
            }
        }
    }
}

@Composable
private fun GuideConditionCard(
    remedy: DiseaseRemedy,
    expanded: Boolean,
    isMarathi: Boolean,
    strings: AppStrings,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(remedy.id) { mutableIntStateOf(0) }
    val borderColor by animateColorAsState(
        targetValue = if (expanded) Forest.copy(alpha = 0.45f) else BorderSubtle,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "guide_border"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMarathi) remedy.diseaseNameLocal else remedy.diseaseNameEng,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = StringsProvider.localizeCategory(remedy.category, isMarathi),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Forest
                    )
                }
                PathogenTag(
                    category = if (remedy.isHealthy) "Healthy" else remedy.severityEn,
                    label = if (remedy.isHealthy) strings.healthyLabel else if (isMarathi) remedy.severityMr else remedy.severityEn
                )
            }

            Text(
                text = if (isMarathi) remedy.summaryMr else remedy.summaryEn,
                fontSize = 12.5.sp,
                color = InkMuted,
                lineHeight = 18.sp
            )

            Text(
                text = if (expanded) strings.hideDetails else strings.viewSymptomsAndRemedy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Forest
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(170, easing = FastOutSlowInEasing)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(110))
            ) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = BorderSubtle)
                    Text(
                        text = strings.visualSymptoms,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = if (isMarathi) remedy.symptomsMr else remedy.symptomsEn,
                        fontSize = 12.5.sp,
                        color = Ink,
                        lineHeight = 18.sp
                    )
                    TabbedRemediesCard(
                        remedy = remedy,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        isMarathi = isMarathi,
                        strings = strings
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutEdgeAgriSenseCard(
    strings: AppStrings,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFFD4E2D0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(SurfaceWhite, Color(0xFFF2F7F0))))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EdgeAgriSenseLogo(size = 48.dp)
            // Application name stays in English across language switches
            EdgeAgriSenseWordmark(fontSize = 18.sp)
            Text(
                text = strings.aboutDesc,
                fontSize = 11.5.sp,
                color = InkMuted,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaPill(strings.offlineTflitePill)
                MetaPill(strings.expandableClassesPill)
                MetaPill(strings.versionPill)
            }
            // Developer Credit stays in English across language switches
            Text(
                text = "© 2026 ${strings.developedByPrefix}${strings.developerName}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Forest
            )
        }
    }
}

@Composable
private fun MetaPill(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkMuted,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
