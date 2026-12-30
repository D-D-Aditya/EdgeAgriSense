package com.example.edgeagrisense

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageProxy
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.edgeagrisense.audio.OfflineTtsManager
import com.example.edgeagrisense.data.AppDatabase
import com.example.edgeagrisense.data.ScanRecord
import com.example.edgeagrisense.data.ScanStorage
import com.example.edgeagrisense.ml.DiseaseClassifier
import com.example.edgeagrisense.ml.GalleryImageLoader
import com.example.edgeagrisense.ml.NotebookImagePreparation
import com.example.edgeagrisense.ml.toUprightCroppedBitmap
import com.example.edgeagrisense.ui.components.BottomNavTab
import com.example.edgeagrisense.ui.components.CameraProviderCache
import com.example.edgeagrisense.ui.components.EasBottomNavBar
import com.example.edgeagrisense.ui.localization.StringsProvider
import com.example.edgeagrisense.ui.screens.*
import com.example.edgeagrisense.ui.theme.CanvasBg
import com.example.edgeagrisense.ui.theme.EdgeAgriSenseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private enum class AppSurface {
    SPLASH, TABS, CAMERA, RESULT, ABOUT
}

class MainActivity : ComponentActivity() {

    private var classifier: DiseaseClassifier? = null
    private lateinit var database: AppDatabase
    private lateinit var ttsManager: OfflineTtsManager

    private var hasCameraPermission by mutableStateOf(false)
    private var onGalleryBitmapReady: ((Uri) -> Unit)? = null

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    private val pickGalleryMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onGalleryBitmapReady?.invoke(uri)
        }
    }

    private var keepSystemSplashOnScreen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val useNativeSystemSplash = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        keepSystemSplashOnScreen = useNativeSystemSplash && savedInstanceState == null
        if (useNativeSystemSplash) {
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView.animate()
                    .alpha(0f)
                    .setDuration(240L)
                    .withEndAction { splashView.remove() }
                    .start()
            }
        }
        enableEdgeToEdge()

        database = AppDatabase.getDatabase(this, scope = lifecycleScope)
        ttsManager = OfflineTtsManager(this)
        hasCameraPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        setContent {
            EdgeAgriSenseTheme {
                EdgeAgriSenseV2App(
                    database = database,
                    ttsManager = ttsManager,
                    hasCameraPermission = hasCameraPermission,
                    showComposeSplash = !useNativeSystemSplash,
                    onStartupReady = {
                        keepSystemSplashOnScreen = false
                        window?.decorView?.postInvalidateOnAnimation()
                    },
                    initClassifier = {
                        withContext(Dispatchers.IO) {
                            database.ensureSeeded()
                            val loaded = DiseaseClassifier(this@MainActivity)
                            classifier = loaded
                            loaded
                        }
                    },
                    onRequestCameraPermission = {
                        requestCameraPermission.launch(Manifest.permission.CAMERA)
                    },
                    onLaunchGalleryPicker = { callback ->
                        onGalleryBitmapReady = callback
                        pickGalleryMedia.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        }

        if (keepSystemSplashOnScreen) {
            val contentView = findViewById<View>(android.R.id.content)
            contentView.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    return if (!keepSystemSplashOnScreen) {
                        contentView.viewTreeObserver.removeOnPreDrawListener(this)
                        true
                    } else {
                        false
                    }
                }
            })
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        classifier?.close()
        ttsManager.shutdown()
    }
}

@Composable
private fun EdgeAgriSenseV2App(
    database: AppDatabase,
    ttsManager: OfflineTtsManager,
    hasCameraPermission: Boolean,
    showComposeSplash: Boolean,
    onStartupReady: () -> Unit,
    initClassifier: suspend () -> DiseaseClassifier,
    onRequestCameraPermission: () -> Unit,
    onLaunchGalleryPicker: ((Uri) -> Unit) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var appSurface by remember { mutableStateOf(if (showComposeSplash) AppSurface.SPLASH else AppSurface.TABS) }
    var activeTab by remember { mutableStateOf(BottomNavTab.HOME) }
    var returnSurfaceAfterResult by remember { mutableStateOf(AppSurface.TABS) }
    var isMarathi by remember { mutableStateOf(false) }
    var isAppReady by remember { mutableStateOf(false) }
    var loadedClassifier by remember { mutableStateOf<DiseaseClassifier?>(null) }

    var isProcessingScan by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var activeReport by remember { mutableStateOf<DiagnosisReportUiState?>(null) }
    var guideExpandedRemedyId by remember { mutableStateOf<Int?>(null) }

    val homeListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val guideListState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = BottomNavTab.HOME.ordinal) { BottomNavTab.entries.size }

    val remedies by database.diseaseDao().observeAll().collectAsState(initial = emptyList())
    val scanHistory by database.scanHistoryDao().observeAll().collectAsState(initial = emptyList())

    val strings = remember(isMarathi) { StringsProvider.get(isMarathi) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val minSplashDelay = async { delay(850L) }
            CameraProviderCache.warmup(context)
            ttsManager.warmup()
            val loaded = initClassifier()
            loadedClassifier = loaded
            minSplashDelay.await()
            isAppReady = true
            appSurface = AppSurface.TABS
            onStartupReady()
        }
    }

    LaunchedEffect(scanHistory) {
        if (scanHistory.isNotEmpty()) {
            ScanStorage.prefetchThumbnails(scanHistory.take(12).map { it.imagePath })
        }
    }

    LaunchedEffect(activeTab, appSurface) {
        if (appSurface == AppSurface.TABS && pagerState.currentPage != activeTab.ordinal) {
            pagerState.scrollToPage(activeTab.ordinal)
        }
    }

    fun navigateToBottomTab(tab: BottomNavTab) {
        if (tab != BottomNavTab.GUIDE) guideExpandedRemedyId = null
        activeTab = tab
        appSurface = AppSurface.TABS
    }

    suspend fun buildReportFromPrediction(
        prediction: DiseaseClassifier.Prediction,
        squareBitmap: Bitmap,
        source: String
    ): DiagnosisReportUiState {
        val predictedEntry = prediction.labels.getOrNull(prediction.index)
        val remedy = database.diseaseDao().getRemedyById(prediction.labelId)
            ?: predictedEntry?.let { database.diseaseDao().getRemedyByKey(it.folder) }
            ?: AppDatabase.defaultRemedies().first()

        val breakdown = prediction.probabilities
            .mapIndexed { idx, prob ->
                val label = prediction.labels.getOrNull(idx)?.displayName ?: "Class $idx"
                ClassScoreItem(label = label, score = prob)
            }
            .sortedByDescending { it.score }

        return DiagnosisReportUiState(
            remedy = remedy,
            confidence = prediction.confidence,
            breakdown = breakdown,
            previewBitmap = squareBitmap,
            source = source,
            inferenceTimeMs = prediction.inferenceTimeMs,
            timestampMs = System.currentTimeMillis(),
            isSaved = false
        )
    }

    fun processGalleryUri(uri: Uri) {
        val clf = loadedClassifier ?: return
        isProcessingScan = true
        scanError = null
        scope.launch(Dispatchers.Default) {
            try {
                val full = GalleryImageLoader.loadUprightBitmap(context, uri)
                val prediction: DiseaseClassifier.Prediction
                val square: Bitmap
                try {
                    prediction = clf.analyzeFrame(full)
                    square = NotebookImagePreparation.cropCenterSquare(full)
                } finally {
                    full.recycle()
                }
                val preview = NotebookImagePreparation.downsampleForPreview(square)
                val report = withContext(Dispatchers.IO) {
                    buildReportFromPrediction(prediction, preview, "Gallery")
                }
                withContext(Dispatchers.Main) {
                    activeReport = report
                    returnSurfaceAfterResult = if (appSurface == AppSurface.CAMERA) AppSurface.CAMERA else AppSurface.TABS
                    appSurface = AppSurface.RESULT
                    isProcessingScan = false
                }
            } catch (e: Exception) {
                Log.e("EdgeAgriSenseV2", "Gallery classification failed", e)
                withContext(Dispatchers.Main) {
                    scanError = StringsProvider.get(isMarathi).galleryErrorMsg
                    isProcessingScan = false
                }
            }
        }
    }

    fun processCameraCapture(imageProxy: ImageProxy) {
        val clf = loadedClassifier ?: run {
            imageProxy.close()
            return
        }
        isProcessingScan = true
        scanError = null
        scope.launch(Dispatchers.Default) {
            try {
                val square = try {
                    imageProxy.toUprightCroppedBitmap()
                } finally {
                    imageProxy.close()
                }
                val prediction = clf.analyzeFrame(square)
                val preview = NotebookImagePreparation.downsampleForPreview(square)
                val report = withContext(Dispatchers.IO) {
                    buildReportFromPrediction(prediction, preview, "Camera")
                }
                withContext(Dispatchers.Main) {
                    activeReport = report
                    returnSurfaceAfterResult = AppSurface.CAMERA
                    appSurface = AppSurface.RESULT
                    isProcessingScan = false
                }
            } catch (e: Exception) {
                Log.e("EdgeAgriSenseV2", "Camera classification failed", e)
                withContext(Dispatchers.Main) {
                    scanError = StringsProvider.get(isMarathi).cameraErrorMsg
                    isProcessingScan = false
                }
            }
        }
    }

    fun openSavedScan(record: ScanRecord) {
        scope.launch(Dispatchers.IO) {
            val remedy = database.diseaseDao().getRemedyById(record.diseaseId)
                ?: AppDatabase.defaultRemedies().firstOrNull { it.id == record.diseaseId }
                ?: AppDatabase.defaultRemedies().first()
            val bitmap = ScanStorage.loadBitmap(record.imagePath)
            val breakdown = runCatching {
                val array = JSONArray(record.probabilitiesJson)
                List(array.length()) { idx ->
                    val obj = array.getJSONObject(idx)
                    ClassScoreItem(obj.getString("label"), obj.getDouble("score").toFloat())
                }.sortedByDescending { it.score }
            }.getOrDefault(emptyList())

            val report = DiagnosisReportUiState(
                remedy = remedy,
                confidence = record.confidence,
                breakdown = breakdown,
                previewBitmap = bitmap,
                source = record.source,
                inferenceTimeMs = record.inferenceTimeMs,
                timestampMs = record.timestampMs,
                isSaved = true
            )
            withContext(Dispatchers.Main) {
                returnSurfaceAfterResult = AppSurface.TABS
                activeReport = report
                appSurface = AppSurface.RESULT
            }
        }
    }

    fun saveActiveReport() {
        val current = activeReport ?: return
        if (current.isSaved) return
        scope.launch(Dispatchers.IO) {
            val savedPath = current.previewBitmap?.let { ScanStorage.saveCropThumbnail(context, it) }
            val json = JSONArray().apply {
                current.breakdown.forEach { item ->
                    put(JSONObject().put("label", item.label).put("score", item.score.toDouble()))
                }
            }.toString()
            database.scanHistoryDao().insert(
                ScanRecord(
                    diseaseId = current.remedy.id,
                    diseaseNameEng = current.remedy.diseaseNameEng,
                    diseaseNameLocal = current.remedy.diseaseNameLocal,
                    category = current.remedy.category,
                    isHealthy = current.remedy.isHealthy,
                    confidence = current.confidence,
                    probabilitiesJson = json,
                    imagePath = savedPath,
                    source = current.source,
                    inferenceTimeMs = current.inferenceTimeMs,
                    timestampMs = current.timestampMs
                )
            )
            withContext(Dispatchers.Main) {
                activeReport = current.copy(isSaved = true)
            }
        }
    }

    BackHandler(enabled = appSurface != AppSurface.SPLASH && !(appSurface == AppSurface.TABS && activeTab == BottomNavTab.HOME)) {
        when (appSurface) {
            AppSurface.RESULT -> appSurface = if (returnSurfaceAfterResult == AppSurface.CAMERA) AppSurface.CAMERA else AppSurface.TABS
            AppSurface.CAMERA -> appSurface = AppSurface.TABS
            AppSurface.ABOUT -> appSurface = AppSurface.TABS
            AppSurface.TABS -> activeTab = BottomNavTab.HOME
            AppSurface.SPLASH -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (appSurface) {
            AppSurface.SPLASH -> Unit

            AppSurface.TABS -> {
            Scaffold(
                containerColor = CanvasBg,
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    EasBottomNavBar(
                        selectedTab = activeTab,
                        strings = strings,
                        onSelectTab = ::navigateToBottomTab
                    )
                }
            ) { tabPadding ->
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 2,
                    userScrollEnabled = false,
                    key = { it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(tabPadding)
                ) { page ->
                    when (BottomNavTab.entries[page]) {
                        BottomNavTab.HOME -> HomeScreen(
                            strings = strings,
                            isMarathi = isMarathi,
                            remedies = remedies,
                            recentScans = scanHistory,
                            listState = homeListState,
                            showBottomBar = false,
                            onToggleLanguage = { isMarathi = it },
                            onOpenScanner = {
                                if (!hasCameraPermission) onRequestCameraPermission()
                                appSurface = AppSurface.CAMERA
                            },
                            onPickGallery = {
                                onLaunchGalleryPicker { uri -> processGalleryUri(uri) }
                            },
                            onViewAllGuide = {
                                guideExpandedRemedyId = null
                                activeTab = BottomNavTab.GUIDE
                            },
                            onOpenGuideForRemedy = { remedy ->
                                guideExpandedRemedyId = remedy.id
                                activeTab = BottomNavTab.GUIDE
                            },
                            onOpenHistory = { activeTab = BottomNavTab.HISTORY },
                            onOpenSavedScan = { record -> openSavedScan(record) },
                            onOpenAbout = { appSurface = AppSurface.ABOUT },
                            onSelectBottomTab = ::navigateToBottomTab
                        )

                        BottomNavTab.HISTORY -> HistoryScreen(
                            strings = strings,
                            isMarathi = isMarathi,
                            records = scanHistory,
                            listState = historyListState,
                            showBottomBar = false,
                            onOpenScan = { record -> openSavedScan(record) },
                            onDeleteScan = { record ->
                                scope.launch(Dispatchers.IO) {
                                    database.scanHistoryDao().deleteById(record.id)
                                    ScanStorage.deleteFile(record.imagePath)
                                }
                            },
                            onClearAll = {
                                scope.launch(Dispatchers.IO) {
                                    database.scanHistoryDao().clearAll()
                                    ScanStorage.clearAllFiles(context)
                                }
                            },
                            onSelectBottomTab = ::navigateToBottomTab
                        )

                        BottomNavTab.GUIDE -> GuideScreen(
                            strings = strings,
                            isMarathi = isMarathi,
                            remedies = remedies,
                            initialExpandedRemedyId = guideExpandedRemedyId,
                            listState = guideListState,
                            showBottomBar = false,
                            onToggleLanguage = { isMarathi = it },
                            onOpenAbout = { appSurface = AppSurface.ABOUT },
                            onSelectBottomTab = ::navigateToBottomTab
                        )
                    }
                }
            }
        }

        AppSurface.CAMERA -> CameraScannerScreen(
            strings = strings,
            isMarathi = isMarathi,
            hasCameraPermission = hasCameraPermission,
            isProcessing = isProcessingScan,
            errorMessage = scanError,
            onBack = { appSurface = AppSurface.TABS },
            onRequestPermission = onRequestCameraPermission,
            onToggleLanguage = { isMarathi = it },
            onOpenGallery = {
                onLaunchGalleryPicker { uri -> processGalleryUri(uri) }
            },
            onImageCaptured = { imageProxy -> processCameraCapture(imageProxy) },
            onCaptureFailed = { msg -> scanError = msg },
            onDismissError = { scanError = null }
        )

        AppSurface.ABOUT -> AboutScreen(
            strings = strings,
            isMarathi = isMarathi,
            onBack = { appSurface = AppSurface.TABS },
            onToggleLanguage = { isMarathi = it }
        )

        AppSurface.RESULT -> {
            val currentReport = activeReport
            if (currentReport != null) {
                DiagnosisResultScreen(
                    report = currentReport,
                    remedies = remedies,
                    strings = strings,
                    isMarathi = isMarathi,
                    ttsManager = ttsManager,
                    onBack = {
                        appSurface = if (returnSurfaceAfterResult == AppSurface.CAMERA) AppSurface.CAMERA else AppSurface.TABS
                    },
                    onToggleLanguage = { isMarathi = it },
                    onSaveScan = ::saveActiveReport,
                    onScanAnother = {
                        if (!hasCameraPermission) onRequestCameraPermission()
                        appSurface = AppSurface.CAMERA
                    }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize())
                LaunchedEffect(Unit) { appSurface = AppSurface.TABS }
            }
        }
    }

        AnimatedVisibility(
            visible = appSurface == AppSurface.SPLASH,
            exit = fadeOut(animationSpec = tween(260, easing = FastOutSlowInEasing))
        ) {
            SplashScreen(
                strings = strings,
                isReady = isAppReady
            )
        }
    }
}
