package com.example.edgeagrisense.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeagrisense.R
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.theme.*

enum class BottomNavTab { HOME, HISTORY, GUIDE }

/** Official EdgeAgriSense paddy-leaf + golden circuit emblem loaded from drawable-nodpi/eas_logo_emblem.png. */
@Composable
fun EdgeAgriSenseLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.eas_logo_emblem),
        contentDescription = "EdgeAgriSense Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun EdgeAgriSenseWordmark(
    fontSize: TextUnit = 18.sp,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = Forest, fontWeight = FontWeight.ExtraBold)) {
                append("EdgeAgri")
            }
            withStyle(SpanStyle(color = Gold, fontWeight = FontWeight.ExtraBold)) {
                append("Sense")
            }
        },
        fontSize = fontSize,
        letterSpacing = (-0.4).sp,
        modifier = modifier
    )
}

@Composable
fun LanguageTogglePill(
    isMarathi: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(CanvasBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(999.dp))
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LanguageSegment(
            label = "ENG",
            selected = !isMarathi,
            onClick = { onToggle(false) }
        )
        LanguageSegment(
            label = "मराठी",
            selected = isMarathi,
            onClick = { onToggle(true) }
        )
    }
}

@Composable
private fun LanguageSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Forest else Color.Transparent,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "lang_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) SurfaceWhite else InkMuted,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "lang_fg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun OfflineReadyChip(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = LeafTint,
        border = BorderStroke(1.dp, LeafBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Leaf)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Forest,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PathogenTag(
    category: String,
    label: String = category,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (category.lowercase()) {
        "bacterial", "high risk" -> WarningTint to WarningText
        "fungal", "moderate risk" -> DangerTint to Danger
        "healthy", "no risk" -> LeafTint to Forest
        else -> GoldTint to GoldDark
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ConfidenceScorePill(
    confidence: Float,
    isHealthy: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isHealthy) LeafTint else DangerTint
    val fg = if (isHealthy) Forest else Danger
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Text(
            text = "${(confidence * 100).toInt()}%",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun DeveloperFooter(strings: AppStrings, modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            append(strings.developedByPrefix)
            withStyle(SpanStyle(color = Forest, fontWeight = FontWeight.Bold)) {
                append(strings.developerName)
            }
        },
        fontSize = 11.5.sp,
        color = InkSubtle,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun EasBottomNavBar(
    selectedTab: BottomNavTab,
    strings: AppStrings,
    onSelectTab: (BottomNavTab) -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shadowElevation = 2.dp
    ) {
        Column {
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = strings.navHome,
                    icon = Icons.Filled.Home,
                    selected = selectedTab == BottomNavTab.HOME,
                    onClick = { onSelectTab(BottomNavTab.HOME) }
                )
                BottomNavItem(
                    label = strings.navHistory,
                    icon = EasIcons.History,
                    selected = selectedTab == BottomNavTab.HISTORY,
                    onClick = { onSelectTab(BottomNavTab.HISTORY) }
                )
                BottomNavItem(
                    label = strings.navGuide,
                    icon = EasIcons.MenuBook,
                    selected = selectedTab == BottomNavTab.GUIDE,
                    onClick = { onSelectTab(BottomNavTab.GUIDE) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) ForestTint else Color.Transparent,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "nav_pill_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) Forest else InkSubtle,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "nav_tint"
    )
    val pillHorizontalPadding by animateDpAsState(
        targetValue = if (selected) 18.dp else 12.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "nav_pill_pad"
    )
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .padding(horizontal = pillHorizontalPadding, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentTint
        )
    }
}
