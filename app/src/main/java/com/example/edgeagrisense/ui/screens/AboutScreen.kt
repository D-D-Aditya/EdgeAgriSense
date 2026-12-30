package com.example.edgeagrisense.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeagrisense.ui.components.DeveloperFooter
import com.example.edgeagrisense.ui.components.EasIcons
import com.example.edgeagrisense.ui.components.EdgeAgriSenseLogo
import com.example.edgeagrisense.ui.components.EdgeAgriSenseWordmark
import com.example.edgeagrisense.ui.components.LanguageTogglePill
import com.example.edgeagrisense.ui.components.OfflineReadyChip
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.theme.*

@Composable
fun AboutScreen(
    strings: AppStrings,
    isMarathi: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit
) {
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
                                text = strings.aboutTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink
                            )
                        }
                        LanguageTogglePill(isMarathi = isMarathi, onToggle = onToggleLanguage)
                    }
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AboutBrandHeroCard(strings = strings, isMarathi = isMarathi)
            AboutArchitectureCard(strings = strings)
            AboutDeveloperCreditCard(strings = strings)
            AboutAdvisoryBanner(strings = strings)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                DeveloperFooter(strings = strings)
            }
        }
    }
}

@Composable
private fun AboutBrandHeroCard(
    strings: AppStrings,
    isMarathi: Boolean
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color(0xFFD4E2D0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(SurfaceWhite, Color(0xFFF2F7F0))))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(92.dp)
                    .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = Forest.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    EdgeAgriSenseLogo(size = 68.dp)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // App name stays in English across language switches
                EdgeAgriSenseWordmark(fontSize = 24.sp)
                Text(
                    text = if (isMarathi) strings.splashTaglineMr else strings.splashTaglineEn,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isMarathi) Forest else InkMuted,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfflineReadyChip(text = strings.offlineReady)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GoldTint,
                    border = BorderStroke(1.dp, GoldBorder)
                ) {
                    Text(
                        text = "${strings.aboutVersionLabel} ${strings.aboutVersionNumber}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFE0EBDC))

            Text(
                text = strings.aboutDesc,
                fontSize = 12.5.sp,
                color = InkMuted,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun AboutArchitectureCard(strings: AppStrings) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.aboutTechTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            AboutInfoRow(
                icon = EasIcons.Layers,
                title = strings.aboutAiEngineLabel,
                description = strings.aboutAiEngineValue
            )
            HorizontalDivider(color = BorderSubtle)
            AboutInfoRow(
                icon = EasIcons.Eco,
                title = strings.aboutLanguagesLabel,
                description = strings.aboutLanguagesValue
            )
            HorizontalDivider(color = BorderSubtle)
            AboutInfoRow(
                icon = EasIcons.History,
                title = strings.aboutPrivacyLabel,
                description = strings.aboutPrivacyValue
            )
        }
    }
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ForestTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Forest,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = InkMuted,
                lineHeight = 17.5.sp
            )
        }
    }
}

@Composable
private fun AboutDeveloperCreditCard(strings: AppStrings) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, LeafBorder),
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
                Text(
                    text = strings.aboutDeveloperSectionTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LeafTint,
                    border = BorderStroke(1.dp, LeafBorder)
                ) {
                    Text(
                        text = "© 2026",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Forest,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Forest, ForestLight))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AD",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SurfaceWhite
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.developerName,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Forest
                    )
                    Text(
                        text = strings.aboutDeveloperRole,
                        fontSize = 12.sp,
                        color = InkMuted,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutAdvisoryBanner(strings: AppStrings) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GoldTint,
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = EasIcons.InfoOutline,
                contentDescription = null,
                tint = GoldDark,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Text(
                text = strings.safetyAdvisory,
                fontSize = 12.sp,
                color = SafetyText,
                lineHeight = 17.5.sp
            )
        }
    }
}
