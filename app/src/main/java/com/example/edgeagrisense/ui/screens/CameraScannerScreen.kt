package com.example.edgeagrisense.ui.screens

import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.edgeagrisense.ui.components.CameraPreview
import com.example.edgeagrisense.ui.components.EasIcons
import com.example.edgeagrisense.ui.localization.AppStrings
import com.example.edgeagrisense.ui.theme.*

@Composable
fun CameraScannerScreen(
    strings: AppStrings,
    isMarathi: Boolean,
    hasCameraPermission: Boolean,
    isProcessing: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onOpenGallery: () -> Unit,
    onImageCaptured: (ImageProxy) -> Unit,
    onCaptureFailed: (String) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var showTips by remember { mutableStateOf(false) }
    var isStreaming by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "scan_beam")
    val beamFraction by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CameraBg)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Floating Camera Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CameraIconButton(
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backContentDesc,
                            tint = SurfaceWhite
                        )
                    },
                    onClick = onBack
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CameraBg.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Leaf)
                        )
                        Text(
                            text = strings.cameraModePill,
                            color = GoldText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CameraIconButton(
                        icon = {
                            Icon(
                                imageVector = if (torchEnabled) EasIcons.FlashOn else EasIcons.FlashOff,
                                contentDescription = strings.flashContentDesc,
                                tint = GoldText
                            )
                        },
                        onClick = { torchEnabled = !torchEnabled }
                    )
                    CameraIconButton(
                        icon = {
                            Icon(
                                imageVector = EasIcons.HelpOutline,
                                contentDescription = strings.tipsContentDesc,
                                tint = SurfaceWhite
                            )
                        },
                        onClick = { showTips = true }
                    )
                }
            }

            // Center 1:1 Viewfinder Stage
            if (hasCameraPermission) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val squareSize = minOf(maxWidth * 0.84f, maxHeight * 0.72f, 330.dp)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(squareSize)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF132217))
                        ) {
                            CameraPreview(
                                imageCapture = imageCapture,
                                torchEnabled = torchEnabled,
                                onStreamingChanged = { isStreaming = it },
                                modifier = Modifier.fillMaxSize()
                            )

                            val coverAlpha by animateFloatAsState(
                                targetValue = if (isStreaming) 0f else 1f,
                                animationSpec = tween(durationMillis = 120),
                                label = "camera_cover_alpha"
                            )
                            if (coverAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = coverAlpha }
                                        .background(Color(0xFF132217))
                                )
                            }

                            // Animated golden scan beam & circuit corners
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val yBeam = h * beamFraction
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, Gold, Color(0xFFA3E635), Gold, Color.Transparent)
                                    ),
                                    start = Offset(w * 0.06f, yBeam),
                                    end = Offset(w * 0.94f, yBeam),
                                    strokeWidth = 3f
                                )

                                val m = w * 0.06f
                                val arm = w * 0.16f
                                val r = w * 0.04f
                                val stroke = Stroke(width = 6f, cap = StrokeCap.Round)

                                // Top-Left
                                drawPath(
                                    Path().apply {
                                        moveTo(m, m + arm)
                                        lineTo(m, m + r)
                                        quadraticTo(m, m, m + r, m)
                                        lineTo(m + arm, m)
                                    },
                                    color = Gold,
                                    style = stroke
                                )
                                drawCircle(Gold, radius = 6f, center = Offset(m + arm, m))
                                drawCircle(Gold, radius = 6f, center = Offset(m, m + arm))

                                // Top-Right
                                drawPath(
                                    Path().apply {
                                        moveTo(w - m - arm, m)
                                        lineTo(w - m - r, m)
                                        quadraticTo(w - m, m, w - m, m + r)
                                        lineTo(w - m, m + arm)
                                    },
                                    color = Gold,
                                    style = stroke
                                )
                                drawCircle(Gold, radius = 6f, center = Offset(w - m - arm, m))
                                drawCircle(Gold, radius = 6f, center = Offset(w - m, m + arm))

                                // Bottom-Left
                                drawPath(
                                    Path().apply {
                                        moveTo(m, h - m - arm)
                                        lineTo(m, h - m - r)
                                        quadraticTo(m, h - m, m + r, h - m)
                                        lineTo(m + arm, h - m)
                                    },
                                    color = Gold,
                                    style = stroke
                                )
                                drawCircle(Gold, radius = 6f, center = Offset(m, h - m - arm))
                                drawCircle(Gold, radius = 6f, center = Offset(m + arm, h - m))

                                // Bottom-Right
                                drawPath(
                                    Path().apply {
                                        moveTo(w - m, h - m - arm)
                                        lineTo(w - m, h - m - r)
                                        quadraticTo(w - m, h - m, w - m - r, h - m)
                                        lineTo(w - m - arm, h - m)
                                    },
                                    color = Gold,
                                    style = stroke
                                )
                                drawCircle(Gold, radius = 6f, center = Offset(w - m, h - m - arm))
                                drawCircle(Gold, radius = 6f, center = Offset(w - m - arm, h - m))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CameraBg.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = strings.cameraGuidePill,
                                color = Color(0xFFF1F5F2),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }

                        Text(
                            text = strings.cameraSubtip,
                            color = SurfaceWhite.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CameraDockBg,
                        border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.16f)),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = EasIcons.CameraAlt,
                                contentDescription = null,
                                tint = Gold,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = strings.cameraPermissionTitle,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = strings.cameraPermissionDesc,
                                color = SurfaceWhite.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRequestPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = SurfaceWhite),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(text = strings.grantPermission, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Bottom Camera Control Dock
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CameraDockBg.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .widthIn(min = 58.dp)
                            .clickable(enabled = !isProcessing, onClick = onOpenGallery)
                    ) {
                        CameraIconButton(
                            icon = {
                                Icon(
                                    imageVector = EasIcons.PhotoLibrary,
                                    contentDescription = strings.gallery,
                                    tint = SurfaceWhite
                                )
                            },
                            onClick = onOpenGallery
                        )
                        Text(
                            text = strings.gallery,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                    }

                    // Shutter Button
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Gold.copy(alpha = 0.35f))
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Leaf, Forest))
                            )
                            .clickable(enabled = hasCameraPermission && !isProcessing) {
                                imageCapture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            onImageCaptured(image)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            onCaptureFailed(
                                                exception.message ?: strings.captureFailedMsg
                                            )
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = EasIcons.CameraAlt,
                            contentDescription = strings.scanRiceLeaf,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .widthIn(min = 58.dp)
                            .clickable { onToggleLanguage(!isMarathi) }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceWhite.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.18f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isMarathi) "मराठी" else "ENG",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SurfaceWhite
                                )
                            }
                        }
                        Text(
                            text = strings.languageLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SurfaceWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isProcessing,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceWhite
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = Forest)
                        Text(
                            text = strings.analyzingLeaf,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                    }
                }
            }
        }
    }

    if (showTips) {
        AlertDialog(
            onDismissRequest = { showTips = false },
            containerColor = SurfaceWhite,
            title = {
                Text(strings.tipsTitle, fontWeight = FontWeight.Bold, color = Ink)
            },
            text = {
                Text(strings.tipsBody, fontSize = 13.sp, color = InkMuted, lineHeight = 19.sp)
            },
            confirmButton = {
                Button(
                    onClick = { showTips = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = SurfaceWhite)
                ) {
                    Text(strings.gotIt, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissError,
            containerColor = SurfaceWhite,
            title = { Text(strings.scanNoticeTitle, fontWeight = FontWeight.Bold, color = Danger) },
            text = { Text(errorMessage, color = Ink) },
            confirmButton = {
                Button(
                    onClick = onDismissError,
                    colors = ButtonDefaults.buttonColors(containerColor = Forest, contentColor = SurfaceWhite)
                ) {
                    Text(strings.gotIt)
                }
            }
        )
    }
}

@Composable
private fun CameraIconButton(
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, SurfaceWhite.copy(alpha = 0.18f)),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            icon()
        }
    }
}
