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
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
            Text("Gerçek tahta için kamera ve konum analizi", color = Color(0xFFB8C8BD), fontSize = 13.sp)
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

            Spacer(Modifier.height(14.dp))
            Text(
                "Tahtayı kameraya göster veya fotoğraf çekerek daha dikkatli analiz et.",
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(5.dp))
            Text(
                "Fotoğraf analizi de taşları henüz tanımaz; yalnızca tahta sınırını ve perspektifini bulmaya yardımcı olur.",
                color = Color(0xFFB8C8BD), fontSize = 12.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("Sürüm 0.3.2 • Fotoğrafla tahta bulma geliştirmesi", color = Color(0xFF82968A), fontSize = 11.sp)
        }
    }
}

@Composable
private fun CameraBoardPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val photoExecutor = remember { Executors.newSingleThreadExecutor() }

    var detectedCorners by remember { mutableStateOf<List<Float>?>(null) }
    var rectifiedFrameReady by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf(false) }
    var captureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoCorners by remember { mutableStateOf<List<Point>>(emptyList()) }
    var manualCornerMode by remember { mutableStateOf(false) }
    var rectifiedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRectifying by remember { mutableStateOf(false) }
    var photoMessage by remember { mutableStateOf("") }

    DisposableEffect(photoExecutor) {
        onDispose { photoExecutor.shutdown() }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (capturedBitmap == null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                    }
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

                            val analysisExecutor = Executors.newSingleThreadExecutor()
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                                .build()
                            analysis.setAnalyzer(
                                analysisExecutor,
                                BoardDetectionAnalyzer(
                                    previewView = previewView,
                                    onBoardDetected = { corners ->
                                        mainExecutor.execute {
                                            detectedCorners = corners
                                            if (corners == null) rectifiedFrameReady = false
                                        }
                                    },
                                    onRectifiedFrame = { png ->
                                        if (png.isNotEmpty()) {
                                            mainExecutor.execute { rectifiedFrameReady = true }
                                        }
                                    }
                                )
                            )
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis,
                                stillCapture
                            )
                        } catch (_: Exception) {
                            cameraError = true
                        }
                    }, mainExecutor)
                    previewView
                }
            )

            BoardDetectionOverlay(corners = detectedCorners, modifier = Modifier.fillMaxSize())

            Text(
                when {
                    detectedCorners == null -> "CANLI ARAMA • TAHTA BEKLENİYOR"
                    rectifiedFrameReady -> "CANLI ARAMA • PERSPEKTİF DÜZELTİLDİ"
                    else -> "CANLI ARAMA • SINIR ADAYI"
                },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    .background(Color(0xCC101512), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                color = if (detectedCorners == null) Color.White else Color(0xFF8BCF9B),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = {
                    val capture = captureUseCase
                    if (capture != null && !isCapturing) {
                        isCapturing = true
                        capture.takePicture(photoExecutor, object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                var photo: Bitmap? = null
                                var corners: List<Point>? = null
                                try {
                                    val buffer = image.planes.firstOrNull()?.buffer
                                    if (buffer != null) {
                                        val bytes = ByteArray(buffer.remaining())
                                        buffer.get(bytes)
                                        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        if (raw != null) {
                                            val rotation = image.imageInfo.rotationDegrees
                                            photo = if (rotation == 0) raw else {
                                                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                                                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                                                    .also { if (it !== raw) raw.recycle() }
                                            }
                                            corners = BoardCornerDetector.detect(photo!!)
                                        }
                                    }
                                } catch (_: Exception) {
                                    photo = null
                                } finally {
                                    image.close()
                                }

                                mainExecutor.execute {
                                    isCapturing = false
                                    if (photo == null) {
                                        photoMessage = "Fotoğraf okunamadı. Tekrar çekmeyi dene."
                                    } else {
                                        capturedBitmap = photo
                                        photoCorners = corners ?: emptyList()
                                        manualCornerMode = false
                                        rectifiedBitmap = null
                                        photoMessage = if (corners != null) {
                                            "Fotoğrafta tahta sınırı bulundu. Köşeleri kontrol edip tahtayı düzelt."
                                        } else {
                                            "Otomatik bulamadım. Köşeleri elle seçebilir veya farklı bir fotoğraf çekebilirsin."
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
            ) {
                Text(if (isCapturing) "FOTOĞRAF İŞLENİYOR…" else "FOTOĞRAF ÇEK VE ANALİZ ET")
            }

            if (cameraError) {
                Text(
                    "Kamera başlatılamadı. Uygulamayı yeniden açmayı dene.",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    photoMessage,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    color = Color.White,
                    fontSize = 13.sp
                )

                val visibleBitmap = rectifiedBitmap ?: capturedBitmap!!
                BoardPhotoCanvas(
                    bitmap = visibleBitmap,
                    corners = if (rectifiedBitmap == null) photoCorners else emptyList(),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    onTap = { point ->
                        if (manualCornerMode && rectifiedBitmap == null && photoCorners.size < 4) {
                            val next = photoCorners + point
                            photoCorners = if (next.size == 4) {
                                BoardCornerDetector.orderCorners(next) ?: next
                            } else next
                            photoMessage = if (photoCorners.size < 4) {
                                "Köşe " + photoCorners.size + "/4 seçildi. Tahtanın çevresinde sırayla devam et."
                            } else {
                                "Dört köşe seçildi. Tahtayı düzeltmeye hazırsın."
                            }
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))
                if (rectifiedBitmap != null) {
                    Text(
                        "Perspektif düzeltildi. Bu görüntü sonraki taş tanıma aşamasına hazır; taşlar henüz sınıflandırılmıyor.",
                        color = Color(0xFFB8C8BD),
                        fontSize = 12.sp
                    )
                    Button(onClick = {
                        capturedBitmap = null
                        photoCorners = emptyList()
                        rectifiedBitmap = null
                        manualCornerMode = false
                        photoMessage = ""
                    }) {
                        Text("YENİDEN FOTOĞRAF ÇEK")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoCorners = emptyList()
                                manualCornerMode = true
                                photoMessage = "Fotoğraftaki tahta köşelerine sırayla dokun: üst-sol, üst-sağ, alt-sağ, alt-sol."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("KÖŞELERİ ELLE SEÇ", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                val source = capturedBitmap
                                if (source != null && photoCorners.size == 4 && !isRectifying) {
                                    isRectifying = true
                                    photoExecutor.execute {
                                        val corrected = BoardCornerDetector.rectify(source, photoCorners)
                                        mainExecutor.execute {
                                            isRectifying = false
                                            if (corrected != null) {
                                                rectifiedBitmap = corrected
                                                manualCornerMode = false
                                                photoMessage = "Tahta görüntüsü başarıyla düzeltildi."
                                            } else {
                                                photoMessage = "Düzeltme yapılamadı. Köşeleri yeniden seç veya fotoğrafı tekrar çek."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = photoCorners.size == 4 && !isRectifying,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isRectifying) "DÜZELTİLİYOR…" else "TAHTAYI DÜZELT", fontSize = 11.sp)
                        }
                    }
                    TextButton(onClick = {
                        capturedBitmap = null
                        photoCorners = emptyList()
                        rectifiedBitmap = null
                        manualCornerMode = false
                        photoMessage = ""
                    }) {
                        Text("YENİDEN FOTOĞRAF ÇEK")
                    }
                }
            }
        }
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
