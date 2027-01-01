package com.mangawt.satrancasistani

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.opencv.core.Point
import java.util.concurrent.Executors
import kotlin.math.roundToInt


/**
 * Decode camera JPEGs at a bounded working size. A full 12MP ARGB bitmap
 * can consume tens of MB before OpenCV creates its own image buffers.
 */
private fun decodeCameraPhoto(bytes: ByteArray, maxDimension: Int = 1400): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 2200) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    val longerEdge = maxOf(decoded.width, decoded.height)
    if (longerEdge <= maxDimension) return decoded

    val scale = maxDimension.toDouble() / longerEdge
    val resized = Bitmap.createScaledBitmap(
        decoded,
        (decoded.width * scale).toInt().coerceAtLeast(1),
        (decoded.height * scale).toInt().coerceAtLeast(1),
        true
    )
    if (resized !== decoded) decoded.recycle()
    return resized
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChessAssistantApp() }
    }
}

@Composable
private fun ChessAssistantApp() {
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCamera = granted }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF8BCF9B),
        background = Color(0xFF101512),
        surface = Color(0xFF1B241F)
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF101512)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("SATRANÇ ASİSTANI", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Gerçek tahta • yapay zekâ ile taş tanıma", color = Color(0xFFB8C8BD), fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .background(Color(0xFF202B24), RoundedCornerShape(18.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasCamera) {
                    CameraBoardPreview(Modifier.fillMaxSize())
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Kamera izni gerekli", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("Kamera izni ver")
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Kamera önizlemesi tahta kenarını aramaz. Fotoğraf çekilince önce taşlar bulunur; başlangıç dizilişinde 4×8 taş düzeninden tahta hesaplanır.",
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(5.dp))
            Text(
                "Düşük güvenli kareler ayrıca işaretlenir. Stockfish hamle ve taktik analizi bir sonraki entegrasyon aşamasıdır.",
                color = Color(0xFFB8C8BD), fontSize = 12.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("Sürüm 0.6.0 • Yasal hamle takibi", color = Color(0xFF82968A), fontSize = 11.sp)
        }
    }
}

@Composable
private fun CameraBoardPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val photoExecutor = remember { Executors.newSingleThreadExecutor() }
    val recognizer = remember(context) { PhysicalBoardRecognizer(context) }
    val moveTracker = remember { ChessMoveTracker() }
    val stockfish = remember(context) { StockfishUciEngine(context) }

    var cameraError by remember { mutableStateOf(false) }
    var moveTrackingMessage by remember { mutableStateOf("") }
    var acceptedMoveHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    var boardIsSynced by remember { mutableStateOf(false) }
    var isStockfishAnalyzing by remember { mutableStateOf(false) }
    var stockfishAnalysis by remember { mutableStateOf<StockfishAnalysis?>(null) }
    var stockfishError by remember { mutableStateOf("") }
    var captureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoCorners by remember { mutableStateOf<List<Point>>(emptyList()) }
    var detectedPieces by remember { mutableStateOf<List<BoardMapper.Piece>>(emptyList()) }
    var startingPositionMode by remember { mutableStateOf(true) }
    var geometrySource by remember { mutableStateOf("corner-model") }
    var geometryInlierCount by remember { mutableStateOf(0) }
    var manualCornerMode by remember { mutableStateOf(false) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var recognition by remember { mutableStateOf<PhysicalBoardRecognition?>(null) }
    var photoMessage by remember { mutableStateOf("") }
    var analysisError by remember { mutableStateOf("") }
    var whiteAtBottom by remember { mutableStateOf(true) }
    var sideToMove by remember { mutableStateOf("w") }
    var analyzedWhiteAtBottom by remember { mutableStateOf(true) }
    var analyzedSideToMove by remember { mutableStateOf("w") }

    val orientationChanged = recognition != null &&
        (whiteAtBottom != analyzedWhiteAtBottom || sideToMove != analyzedSideToMove)

    fun trackRecognizedPosition(result: PhysicalBoardRecognition) {
        stockfishAnalysis = null
        stockfishError = ""
        if (result.lowConfidenceSquares.isNotEmpty()) {
            boardIsSynced = false
            moveTrackingMessage = "Konum güveni yetersiz. Yanlış hamle kaydetmemek için oyun geçmişi güncellenmedi."
            return
        }

        when (val trackingResult = if (moveTracker.isStarted) {
            moveTracker.observe(result.fen)
        } else {
            moveTracker.start(result.fen)
        }) {
            is ChessMoveTracker.Result.Started -> {
                boardIsSynced = true
                moveTrackingMessage = if (trackingResult.historyComplete) {
                    "Oyun takibi başladı. Başlangıç dizilişi doğrulandı."
                } else {
                    "Konum başlangıç kabul edildi. Önceki oyun geçmişi bilinmediği için özel haklar doğrulanamıyor."
                }
            }
            ChessMoveTracker.Result.NoChange -> {
                boardIsSynced = true
                moveTrackingMessage = "Tahtada yeni bir hamle algılanmadı."
            }
            is ChessMoveTracker.Result.MoveAccepted -> {
                boardIsSynced = true
                moveTrackingMessage = "Yasal hamle doğrulandı: ${trackingResult.uci}"
            }
            is ChessMoveTracker.Result.Rejected -> {
                boardIsSynced = false
                moveTrackingMessage = trackingResult.reason
            }
        }
        acceptedMoveHistory = moveTracker.moveHistory
    }

    var live by remember { mutableStateOf(false) }
    var previewSurface by remember { mutableStateOf<PreviewView?>(null) }
    var liveMessage by remember { mutableStateOf("") }
    val dispatcher = remember { photoExecutor.asCoroutineDispatcher() }


    LaunchedEffect(live, previewSurface, lifecycleOwner, whiteAtBottom) {
        val surface = previewSurface ?: return@LaunchedEffect
        if (!live) return@LaunchedEffect
        val orientation = whiteAtBottom
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val gate = LivePositionGate()
            liveMessage = "Tahtanın tamamını kadraja alın"
            while (isActive) {
                delay(650)
                val frame = surface.bitmap
                val result = if (frame == null) null else withContext(dispatcher) {
                    try {
                        recognizer.detectCorners(frame)?.let { corners ->
                            recognizer.recognize(frame, corners, orientation)
                        }
                    } catch (error: Exception) {
                        android.util.Log.w("LiveBoard", "Tahta okunamadı", error)
                        null
                    } finally {
                        frame.recycle()
                    }
                }
                ensureActive()
                val trusted = result?.takeIf {
                    it.lowConfidenceSquares.isEmpty() && it.warnings.isEmpty() &&
                        it.mappingCollisionCount == 0 && it.mappingOutOfBoardCount == 0
                }
                boardIsSynced = false
                if (gate.confirmed(trusted?.fen, !moveTracker.isStarted) && trusted != null) {
                    trackRecognizedPosition(trusted)
                    liveMessage = moveTrackingMessage
                } else {
                    liveMessage = when {
                        result == null -> "Tahta okunamadı. Dört köşeyi kadraja alın."
                        trusted == null -> "Taşlar net değil. Elinizi tahtadan çekin."
                        !moveTracker.isStarted -> "Başlangıç dizilişi bekleniyor"
                        else -> "Konum doğrulanıyor…"
                    }
                }
            }
        }
    }


    fun runStockfishAnalysis() {
        val result = recognition ?: return
        if (isStockfishAnalyzing) return
        if (result.lowConfidenceSquares.isNotEmpty() || !moveTracker.isStarted || !boardIsSynced) {
            stockfishError = "Motor analizi için güvenilir bir başlangıç konumu gerekli."
            return
        }

        val fenToAnalyze = moveTracker.currentFen ?: result.fen
        isStockfishAnalyzing = true
        stockfishAnalysis = null
        stockfishError = ""
        photoExecutor.execute {
            var analysis: StockfishAnalysis? = null
            var failure = ""
            try {
                analysis = stockfish.analyze(fenToAnalyze, depth = 15, multiPv = 3)
            } catch (error: Exception) {
                failure = error.message ?: "Stockfish analizi başarısız."
            }
            mainExecutor.execute {
                isStockfishAnalyzing = false
                stockfishAnalysis = analysis
                stockfishError = failure
            }
        }
    }

    DisposableEffect(dispatcher) {
        onDispose { dispatcher.close() }
    }

    fun runPieceRecognition() {
        val source = capturedBitmap ?: return
        val corners = photoCorners.toList()
        if (corners.size != 4 || isAnalyzing) return

        val whiteBottomSnapshot = whiteAtBottom
        val turnSnapshot = sideToMove
        val seedPieces = detectedPieces
        val geometrySourceSnapshot = geometrySource
        val geometryInliersSnapshot = geometryInlierCount
        isAnalyzing = true
        analysisError = ""
        photoMessage = "64 kare taranıyor; taş türleri ve renkleri sınıflandırılıyor…"

        photoExecutor.execute {
            var result: PhysicalBoardRecognition? = null
            var failure = ""
            try {
                result = recognizer.recognize(
                    source,
                    corners,
                    whiteAtBottom = whiteBottomSnapshot,
                    sideToMove = turnSnapshot,
                    initialDetections = if (seedPieces.isEmpty()) null else seedPieces,
                    geometrySource = geometrySourceSnapshot,
                    geometryInlierCount = geometryInliersSnapshot
                )
            } catch (e: Exception) {
                failure = e.message ?: "Taş tanıma sırasında bilinmeyen bir hata oluştu."
            }

            mainExecutor.execute {
                isAnalyzing = false
                if (result != null) {
                    recognition = result
                    trackRecognizedPosition(result)
                    analyzedWhiteAtBottom = whiteBottomSnapshot
                    analyzedSideToMove = turnSnapshot
                    photoMessage = result.detectedPieceCount.toString() +
                        " taş bulundu. Düşük güvenli kareleri kontrol et."
                    analysisError = ""
                } else {
                    recognition = null
                    analysisError = failure
                    photoMessage = "Taş tanıma tamamlanamadı. Köşeleri kontrol edip yeniden dene."
                }
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (capturedBitmap == null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                    previewSurface = previewView
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val stillCapture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                .build()
                                .also {
                                    it.targetRotation = previewView.display?.rotation ?: Surface.ROTATION_0
                                }
                            captureUseCase = stillCapture

                            // The preview no longer searches for board borders.
                            // Photo analysis starts with piece detection instead.
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                stillCapture
                            )
                        } catch (_: Exception) {
                            cameraError = true
                        }
                    }, mainExecutor)
                    previewView
                }
            )

            Text(
                if (live) liveMessage + acceptedMoveHistory.lastOrNull()?.let { " • Son hamle $it" }.orEmpty() else "Tahtanın tamamını kadraja alın",
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    .background(Color(0xCC101512), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    enabled = !isCapturing && captureUseCase != null && (live || startingPositionMode || moveTracker.isStarted),
                    onClick = {
                        liveMessage = "Tahta aranıyor…"
                        live = !live
                    }
                ) { Text(if (live) "Canlı takibi durdur" else "Canlı takibi başlat") }
                if (!live) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = startingPositionMode,
                        onClick = { startingPositionMode = true },
                        label = { Text("Başlangıç • 32 taş") }
                    )
                    FilterChip(
                        selected = !startingPositionMode,
                        onClick = { startingPositionMode = false },
                        label = { Text("Oyun ortası") }
                    )
                }
                if (!live) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = whiteAtBottom,
                        onClick = { whiteAtBottom = true },
                        label = { Text("Beyaz altta") }
                    )
                    FilterChip(
                        selected = !whiteAtBottom,
                        onClick = { whiteAtBottom = false },
                        label = { Text("Siyah altta") }
                    )
                }
                if (!live) Button(
                    onClick = {
                        val capture = captureUseCase
                        val whiteBottomSnapshot = whiteAtBottom
                        val turnSnapshot = sideToMove
                        val startingPositionSnapshot = startingPositionMode
                        if (capture != null && !isCapturing) {
                            isCapturing = true
                            capture.takePicture(photoExecutor, object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    var photo: Bitmap? = null
                                    var corners: List<Point>? = null
                                    var result: PhysicalBoardRecognition? = null
                                    var photoPieces: List<BoardMapper.Piece> = emptyList()
                                    var detectedGeometrySource = "corner-model"
                                    var detectedGeometryInliers = 0
                                    var failure = ""
                                    var stage = "Fotoğraf çözümleniyor"
                                    try {
                                        val buffer = image.planes.firstOrNull()?.buffer
                                        if (buffer != null) {
                                            val bytes = ByteArray(buffer.remaining())
                                            buffer.get(bytes)
                                            val raw = decodeCameraPhoto(bytes)
                                            if (raw != null) {
                                                val rotation = image.imageInfo.rotationDegrees
                                                photo = if (rotation == 0) raw else {
                                                    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                                                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                                                        .also { if (it !== raw) raw.recycle() }
                                                }

                                                stage = "Taş dedektörü çalışıyor"
                                                // Piece-first: detect piece bases before looking for board borders.
                                                // In a confirmed starting position, the four occupied ranks and
                                                // eight files define a 4x8 lattice for the full 8x8 board.
                                                photoPieces = try {
                                                    recognizer.detectPieces(photo!!)
                                                } catch (pieceError: Exception) {
                                                    failure = "Taş dedektörü: " + (pieceError.message ?: "model yüklenemedi")
                                                    emptyList()
                                                }

                                                stage = "Taşlardan tahta ızgarası hesaplanıyor"
                                                val pieceGrid = if (startingPositionSnapshot && photoPieces.size >= 22) {
                                                    recognizer.inferStartingPositionBoard(photo!!, photoPieces)
                                                } else null

                                                if (pieceGrid != null) {
                                                    corners = pieceGrid.corners.map {
                                                        Point(it.x.toDouble(), it.y.toDouble())
                                                    }
                                                    detectedGeometrySource = "pieces-4x8"
                                                    detectedGeometryInliers = pieceGrid.inlierCount
                                                } else {
                                                    // Mid-game positions are sparse; keep corner detection as a fallback.
                                                    val modelCorners = recognizer.detectCorners(photo!!)
                                                    if (modelCorners != null) {
                                                        corners = modelCorners
                                                        detectedGeometrySource = "corner-model-fallback"
                                                    } else {
                                                        corners = BoardCornerDetector.detect(photo!!)
                                                        detectedGeometrySource =
                                                            if (corners != null) "opencv-fallback" else "manual"
                                                    }
                                                }

                                                if (corners != null) {
                                                    stage = "Taşlar karelere yerleştirilip sınıflandırılıyor"
                                                    result = recognizer.recognize(
                                                        photo!!,
                                                        corners!!,
                                                        whiteAtBottom = whiteBottomSnapshot,
                                                        sideToMove = turnSnapshot,
                                                        initialDetections = if (photoPieces.isEmpty()) null else photoPieces,
                                                        geometrySource = detectedGeometrySource,
                                                        geometryInlierCount = detectedGeometryInliers
                                                    )
                                                } else if (failure.isBlank()) {
                                                    failure = "Taşlardan 4×8 tahta ızgarası çıkarılamadı. Dört köşeyi elle seç."
                                                }
                                            }
                                        }
                                    } catch (e: OutOfMemoryError) {
                                        failure = "$stage: Telefon belleği yetersiz kaldı. Fotoğraf küçültüldü; daha düşük çözünürlükte yeniden deneyin."
                                    } catch (e: LinkageError) {
                                        failure = "$stage: Görüntü işleme yerel kütüphanesi yüklenemedi: ${e.message ?: "OpenCV/ONNX başlatma hatası"}"
                                    } catch (e: Exception) {
                                        failure = "$stage: ${e.message ?: "Bilinmeyen analiz hatası"}"
                                    } finally {
                                        image.close()
                                    }

                                    mainExecutor.execute {
                                        isCapturing = false
                                        if (photo == null) {
                                            photoMessage = if (failure.isNotBlank()) failure else "Fotoğraf okunamadı. Tekrar çekmeyi dene."
                                            analysisError = failure
                                        } else {
                                            capturedBitmap = photo
                                            photoCorners = corners ?: emptyList()
                                            detectedPieces = photoPieces
                                            geometrySource = detectedGeometrySource
                                            geometryInlierCount = detectedGeometryInliers
                                            manualCornerMode = false
                                            recognition = result
                                            if (result != null) trackRecognizedPosition(result)
                                            analyzedWhiteAtBottom = whiteBottomSnapshot
                                            analyzedSideToMove = turnSnapshot
                                            analysisError = failure
                                            photoMessage = when {
                                                result != null && detectedGeometrySource == "pieces-4x8" ->
                                                    result.detectedPieceCount.toString() + " taş tanındı; tahta 32 taşın 4×8 düzeninden hesaplandı."
                                                result != null ->
                                                    result.detectedPieceCount.toString() + " taş tanındı; tahta sınır modeli yedek olarak kullanıldı."
                                                corners != null ->
                                                    "Tahta ızgarası bulundu ancak taş sınıflandırması tamamlanamadı. Yeniden analiz et."
                                                else ->
                                                    "Taşlardan tahta ızgarası çıkarılamadı. Dört köşeyi elle seçerek devam et."
                                            }
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    mainExecutor.execute {
                                        isCapturing = false
                                        photoMessage = "Fotoğraf çekilemedi. Kamerayı yeniden dene."
                                    }
                                }
                            })
                        }
                    },
                    enabled = captureUseCase != null && !isCapturing,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(if (isCapturing) "FOTOĞRAF KÜÇÜLTÜLÜYOR VE TAŞLAR ANALİZ EDİLİYOR…" else "FOTOĞRAF ÇEK VE TAŞLARI TANI")
                }
            }

            if (cameraError) {
                Text(
                    "Kamera başlatılamadı. Uygulamayı yeniden açmayı dene.",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    photoMessage,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    color = Color.White,
                    fontSize = 13.sp
                )

                BoardPhotoCanvas(
                    bitmap = capturedBitmap!!,
                    corners = photoCorners,
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    onTap = { point ->
                        if (manualCornerMode && photoCorners.size < 4) {
                            val next = photoCorners + point
                            photoCorners = if (next.size == 4) {
                                BoardCornerDetector.orderCorners(next) ?: next
                            } else next
                            photoMessage = if (photoCorners.size < 4) {
                                "Köşe " + photoCorners.size + "/4 seçildi. Üst-sol, üst-sağ, alt-sağ, alt-sol."
                            } else {
                                "Dört köşe seçildi. Şimdi taşları tanı."
                            }
                        }
                    }
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = whiteAtBottom,
                        onClick = { whiteAtBottom = true },
                        label = { Text("Beyaz altta") }
                    )
                    FilterChip(
                        selected = !whiteAtBottom,
                        onClick = { whiteAtBottom = false },
                        label = { Text("Siyah altta") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = sideToMove == "w",
                        onClick = { sideToMove = "w" },
                        label = { Text("Beyaz hamlede") }
                    )
                    FilterChip(
                        selected = sideToMove == "b",
                        onClick = { sideToMove = "b" },
                        label = { Text("Siyah hamlede") }
                    )
                }

                if (recognition != null && !orientationChanged) {
                    BoardRecognitionPanel(recognition!!, isStartingPosition = startingPositionMode)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Button(
                            onClick = { runStockfishAnalysis() },
                            enabled = !isStockfishAnalyzing && recognition!!.lowConfidenceSquares.isEmpty() && moveTracker.isStarted && boardIsSynced,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isStockfishAnalyzing) "STOCKFISH ANALİZ EDİYOR…" else "STOCKFISH İLE ANALİZ ET")
                        }
                        if (stockfishError.isNotBlank()) {
                            Text(stockfishError, color = Color(0xFFFFD38A), fontSize = 12.sp)
                        }
                        stockfishAnalysis?.let { StockfishAnalysisPanel(it) }
                    }
                    if (moveTrackingMessage.isNotBlank()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("YASAL HAMLE TAKİBİ", color = Color(0xFF8BCF9B), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(moveTrackingMessage, color = Color.White, fontSize = 12.sp)
                            if (acceptedMoveHistory.isNotEmpty()) {
                                Text(
                                    "Doğrulanan hamleler: ${acceptedMoveHistory.joinToString(" ")}",
                                    color = Color(0xFFB8C8BD),
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(
                                onClick = {
                                    moveTracker.reset()
                                    boardIsSynced = false
                                    acceptedMoveHistory = emptyList()
                                    moveTrackingMessage = "Oyun geçmişi sıfırlandı. Sonraki tanınan konum yeni başlangıç olacak."
                                }
                            ) {
                                Text("OYUN TAKİBİNİ SIFIRLA")
                            }
                        }
                    }
                    if (recognition!!.lowConfidenceSquares.isNotEmpty()) {
                        Text(
                            "Düşük güvenli kareler: " + recognition!!.lowConfidenceSquares.joinToString {
                                it["square"].toString() + " (" + it["label"].toString() + ")"
                            },
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            color = Color(0xFFFFD38A),
                            fontSize = 12.sp
                        )
                    }
                } else if (recognition != null && orientationChanged) {
                    Text(
                        "Tahta yönü veya hamledeki renk değişti. Sonucu güncellemek için yeniden analiz et.",
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        color = Color(0xFFFFD38A),
                        fontSize = 12.sp
                    )
                }

                if (analysisError.isNotBlank()) {
                    Text(
                        "Analiz notu: " + analysisError,
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        color = Color(0xFFFFD38A),
                        fontSize = 12.sp
                    )
                }

                if (recognition == null || orientationChanged || manualCornerMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                recognition = null
                                photoCorners = emptyList()
                                manualCornerMode = true
                                analysisError = ""
                                photoMessage = "Tahtanın dört köşesine sırayla dokun: üst-sol, üst-sağ, alt-sağ, alt-sol."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("KÖŞELERİ ELLE SEÇ", fontSize = 11.sp)
                        }
                        Button(
                            onClick = { runPieceRecognition() },
                            enabled = photoCorners.size == 4 && !isAnalyzing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isAnalyzing) "TANINIYOR…" else "TAHTAYI VE TAŞLARI TANI", fontSize = 11.sp)
                        }
                    }
                } else {
                    OutlinedButton(onClick = {
                        recognition = null
                        photoCorners = emptyList()
                        manualCornerMode = true
                        photoMessage = "Köşeleri yeniden seçip tekrar tanımla."
                    }) {
                        Text("KÖŞELERİ DÜZELT VE TEKRAR TANI")
                    }
                }

                TextButton(onClick = {
                    capturedBitmap = null
                    photoCorners = emptyList()
                    recognition = null
                    manualCornerMode = false
                    photoMessage = ""
                    analysisError = ""
                    isAnalyzing = false
                }) {
                    Text("YENİDEN FOTOĞRAF ÇEK")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BoardRecognitionPanel(result: PhysicalBoardRecognition, isStartingPosition: Boolean) {
    val pieceSymbols = mapOf(
        "wK" to "♔", "wQ" to "♕", "wR" to "♖", "wB" to "♗", "wN" to "♘", "wP" to "♙",
        "bK" to "♚", "bQ" to "♛", "bR" to "♜", "bB" to "♝", "bN" to "♞", "bP" to "♟"
    )
    val pieceNames = mapOf(
        "wK" to "Beyaz şah", "wQ" to "Beyaz vezir", "wR" to "Beyaz kale",
        "wB" to "Beyaz fil", "wN" to "Beyaz at", "wP" to "Beyaz piyon",
        "bK" to "Siyah şah", "bQ" to "Siyah vezir", "bR" to "Siyah kale",
        "bB" to "Siyah fil", "bN" to "Siyah at", "bP" to "Siyah piyon"
    )
    val detected = result.squareLabels.filterValues { it != "Empty" }.toSortedMap()
    val whiteCount = detected.values.count { it.startsWith("w") }
    val blackCount = detected.values.count { it.startsWith("b") }
    val pieceTypes = listOf("K", "Q", "R", "B", "N", "P")
    val expectedPerSide = mapOf("K" to 1, "Q" to 1, "R" to 2, "B" to 2, "N" to 2, "P" to 8)
    val typeNames = mapOf("K" to "Şah", "Q" to "Vezir", "R" to "Kale", "B" to "Fil", "N" to "At", "P" to "Piyon")
    val countByType = pieceTypes.associateWith { type ->
        detected.values.count { it.endsWith(type) }
    }
    val startingPositionMatches = countByType.all { (type, count) -> count == expectedPerSide.getValue(type) * 2 }

    Column(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "TANINAN SATRANÇ KONUMU",
            color = Color(0xFF8BCF9B),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Text(
            result.detectedPieceCount.toString() + " taş / 64 kare",
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Beyaz: $whiteCount • Siyah: $blackCount",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFB8C8BD),
            fontSize = 12.sp
        )
        Text(
            "TAŞ TÜRÜ SAYIMI",
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            color = Color(0xFF8BCF9B),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        pieceTypes.forEach { type ->
            val perSide = detected.values.count { it == "w$type" } to detected.values.count { it == "b$type" }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(typeNames.getValue(type), color = Color.White, fontSize = 12.sp)
                Text("Beyaz ${perSide.first} • Siyah ${perSide.second}", color = Color(0xFFB8C8BD), fontSize = 12.sp)
            }
        }
        if (isStartingPosition) {
            Text(
                if (startingPositionMatches) "Başlangıç taş sayıları uyumlu" else "Başlangıç taş sayıları uyuşmuyor — sınıflandırmayı kontrol et",
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                color = if (startingPositionMatches) Color(0xFF8BCF9B) else Color(0xFFFFD38A),
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }
        Text(
            when (result.geometrySource) {
                "pieces-4x8" -> "Tahta geometrisi: taşlardan çıkarıldı • Uyumlu taş: ${result.geometryInlierCount}"
                "corner-model-fallback" -> "Tahta geometrisi: köşe modeli (yedek)"
                "opencv-fallback" -> "Tahta geometrisi: OpenCV (yedek)"
                "manual" -> "Tahta geometrisi: elle seçildi"
                else -> "Tahta geometrisi: köşe modeli"
            },
            modifier = Modifier.fillMaxWidth(),
            color = if (result.geometrySource == "pieces-4x8") Color(0xFF8BCF9B) else Color(0xFFB8C8BD),
            fontSize = 11.sp
        )
        Text(
            "Dedektör: ${result.detectorBoxCount} • Kareye yerleşen: ${result.assignedSquareCount} • Sınıflandırılan: ${result.classifiedSquareCount}",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFB8C8BD),
            fontSize = 11.sp
        )
        Text(
            "Tahta dışında: ${result.mappingOutOfBoardCount} • Aynı kare çakışması: ${result.mappingCollisionCount} • Merkez yedeği: ${result.mappingCenterFallbackCount}",
            modifier = Modifier.fillMaxWidth(),
            color = if (result.mappingOutOfBoardCount + result.mappingCollisionCount > 0) Color(0xFFFFD38A) else Color(0xFFB8C8BD),
            fontSize = 11.sp
        )
        Text(
            "Not: Taş bulunmayan kareler boş varsayılır; bu, o karelerin kesin boş olduğunun garantisi değildir.",
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            color = Color(0xFFFFD38A),
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Column {
            for (rank in 8 downTo 1) {
                Row {
                    for (file in 0..7) {
                        val square = ('a'.code + file).toChar().toString() + rank.toString()
                        val label = result.squareLabels[square] ?: "Empty"
                        val symbol = pieceSymbols[label] ?: ""
                        val light = (file + rank) % 2 == 0
                        Box(
                            modifier = Modifier.size(38.dp)
                                .background(if (light) Color(0xFFE4E0D2) else Color(0xFF647568)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                symbol,
                                color = if (label.startsWith("w")) Color(0xFFFAFAFA) else Color(0xFF121512),
                                fontSize = 24.sp
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "TAŞ SINIFLANDIRMA SONUÇLARI",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF8BCF9B),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Text(
            "Kare • Tanınan tür • Model güveni",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFB8C8BD),
            fontSize = 11.sp
        )
        detected.forEach { (square, label) ->
            val confidence = result.confidences[square] ?: 0.0
            val confidenceColor = if (confidence >= 0.75) Color(0xFF8BCF9B) else Color(0xFFFFD38A)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    square,
                    modifier = Modifier.width(34.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    (pieceSymbols[label] ?: "") + " " + (pieceNames[label] ?: label),
                    modifier = Modifier.weight(1f),
                    color = Color.White,
                    fontSize = 12.sp
                )
                Text(
                    String.format(java.util.Locale.ROOT, "%.0f%%", confidence * 100.0),
                    color = confidenceColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Text(
            "Güven yüzdesi modelin tahmin skorudur; gerçek doğruluk oranı değildir. %75 altındaki sonuçları fotoğraftan kontrol et.",
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
            color = Color(0xFFFFD38A),
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Text("FEN", color = Color(0xFF8BCF9B), fontWeight = FontWeight.Bold)
        Text(
            result.fen,
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            fontSize = 11.sp
        )
        if (result.warnings.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Konum uyarıları: " + result.warnings.joinToString(" • "), color = Color(0xFFFFD38A), fontSize = 11.sp)
        }
        Text(
            "Stockfish 19 ile en iyi hamle ve ana varyasyonlar yukarıdaki analiz düğmesinden gösterilebilir. Taktik motiflerin açıklaması henüz eklenmedi.",
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            color = Color(0xFFB8C8BD),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun StockfishAnalysisPanel(analysis: StockfishAnalysis) {
    fun formatUci(move: String): String {
        if (move.length < 4) return move
        val promotion = if (move.length > 4) "=${move.substring(4).uppercase()}" else ""
        return "${move.substring(0, 2)}→${move.substring(2, 4)}$promotion"
    }

    fun formatScore(variation: StockfishVariation): String {
        variation.scoreMate?.let { return "Mat ${if (it > 0) "+" else ""}$it" }
        variation.scoreCentipawns?.let {
            return String.format(java.util.Locale.ROOT, "%+.2f", it / 100.0)
        }
        return "—"
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text("STOCKFISH 19 • EN İYİ HAMLE", color = Color(0xFF8BCF9B), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(
            formatUci(analysis.bestMove),
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        if (analysis.variations.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            analysis.variations.forEach { variation ->
                Text(
                    "${variation.multiPv}. ${formatScore(variation)}  •  " +
                        variation.moves.take(7).joinToString(" ") { formatUci(it) },
                    color = Color(0xFFB8C8BD),
                    fontSize = 11.sp
                )
            }
        }
        Text(
            "Puanlar Stockfish UCI değerlendirmesidir; en iyi hamlenin sahadaki etkisi konumun doğru tanınmasına bağlıdır.",
            color = Color(0xFFFFD38A),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun BoardPhotoCanvas(
    bitmap: Bitmap,
    corners: List<Point>,
    modifier: Modifier = Modifier,
    onTap: (Point) -> Unit
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    BoxWithConstraints(modifier = modifier) {
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        val widthPx = maxWidth.value * density
        val heightPx = maxHeight.value * density
        val imageScale = minOf(widthPx / bitmap.width, heightPx / bitmap.height)
        val imageWidth = bitmap.width * imageScale
        val imageHeight = bitmap.height * imageScale
        val offsetX = (widthPx - imageWidth) / 2f
        val offsetY = (heightPx - imageHeight) / 2f

        Canvas(
            modifier = Modifier.fillMaxSize().pointerInput(bitmap, imageScale, offsetX, offsetY) {
                detectTapGestures { tap ->
                    val x = (tap.x - offsetX) / imageScale
                    val y = (tap.y - offsetY) / imageScale
                    if (x in 0f..bitmap.width.toFloat() && y in 0f..bitmap.height.toFloat()) {
                        onTap(Point(x.toDouble(), y.toDouble()))
                    }
                }
            }
        ) {
            drawImage(
                image = imageBitmap,
                dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                dstSize = IntSize(imageWidth.roundToInt(), imageHeight.roundToInt())
            )
            if (corners.size == 4) {
                val outline = Path().apply {
                    moveTo(offsetX + corners[0].x.toFloat() * imageScale, offsetY + corners[0].y.toFloat() * imageScale)
                    for (i in 1 until 4) {
                        lineTo(offsetX + corners[i].x.toFloat() * imageScale, offsetY + corners[i].y.toFloat() * imageScale)
                    }
                    close()
                }
                drawPath(outline, Color(0xFF8BCF9B), style = Stroke(width = 3.dp.toPx()))
            }
            corners.forEach { point ->
                val center = Offset(offsetX + point.x.toFloat() * imageScale, offsetY + point.y.toFloat() * imageScale)
                drawCircle(Color(0xFF8BCF9B), radius = 10.dp.toPx(), center = center)
                drawCircle(Color(0xFF101512), radius = 3.dp.toPx(), center = center)
            }
        }
    }
}

@Composable
private fun BoardDetectionOverlay(corners: List<Float>?, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (corners == null || corners.size != 8) return@Canvas
        val pts = (0 until 4).map { i ->
            Offset(corners[i * 2], corners[i * 2 + 1])
        }
        val outline = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            lineTo(pts[1].x, pts[1].y)
            lineTo(pts[2].x, pts[2].y)
            lineTo(pts[3].x, pts[3].y)
            close()
        }
        drawPath(outline, Color(0xFF8BCF9B), style = Stroke(width = 4.dp.toPx()))
        pts.forEach { point ->
            drawCircle(Color(0xFF8BCF9B), radius = 6.dp.toPx(), center = point)
        }
    }
}
