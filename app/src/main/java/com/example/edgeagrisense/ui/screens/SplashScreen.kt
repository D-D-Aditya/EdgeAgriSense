package com.example.edgeagrisense.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeagrisense.ui.components.EdgeAgriSenseLogo
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.theme.*

@Composable
fun SplashScreen(
    strings: AppStrings,
    isReady: Boolean
) {
    var detailsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        detailsVisible = true
    }

    val detailsAlpha by animateFloatAsState(
        targetValue = if (detailsVisible || isReady) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "splash_details_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
    ) {
        // Exact 144dp center match with res/drawable/launch_screen.xml and Android 12+ splash icon
        // so the logo renders once at a single consistent size.
        EdgeAgriSenseLogo(
            size = 144.dp,
            modifier = Modifier.align(Alignment.Center)
        )

        // Prominent Instagram-style bottom developer attribution matching splash_branding.png
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp, start = 24.dp, end = 24.dp)
                .alpha(detailsAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = strings.developedByPrefix.trim().uppercase(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = InkMuted
            )
            Text(
                text = strings.developerName,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp,
                color = Forest
            )
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(42.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(Forest, Gold)))
            )
        }
    }
}
