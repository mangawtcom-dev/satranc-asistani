package com.mangawt.satrancasistani

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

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
            Text("Tahtayı kameraya göster; kamera görüntüsü canlı izlenir.", color = Color.White, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(5.dp))
            Text(
                "Algılanan tahta görüntüsü arka planda düzeltiliyor. Taş tanıma modeli henüz bağlanmadığı için hamle önerisi üretmiyoruz.",
                color = Color(0xFFB8C8BD), fontSize = 12.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("Sürüm 0.3.2 • Canlı perspektif düzeltme altyapısı", color = Color(0xFF82968A), fontSize = 11.sp)
        }
    }
}

@Composable
private fun CameraBoardPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detectedCorners by remember { mutableStateOf<List<Float>?>(null) }
    var rectifiedFrameReady by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf(false) }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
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
                                    detectedCorners = corners
                                    if (corners == null) rectifiedFrameReady = false
                                },
                                onRectifiedFrame = { png ->
                                    // The normalized frame is ready for a future on-device piece model.
                                    // Do not retain full camera frames in Compose state.
                                    if (png.isNotEmpty()) rectifiedFrameReady = true
                                }
                            )
                        )
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                        cameraError = true
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )

        BoardDetectionOverlay(corners = detectedCorners, modifier = Modifier.fillMaxSize())

        Text(
            when {
                detectedCorners == null -> "TAHTA SINIRI ARANIYOR…"
                rectifiedFrameReady -> "PERSPEKTİF DÜZELTİLDİ"
                else -> "SINIR ADAYI BULUNDU"
            },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                .background(Color(0xCC101512), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            color = if (detectedCorners == null) Color.White else Color(0xFF8BCF9B),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        if (cameraError) {
            Text("Kamera başlatılamadı. Uygulamayı yeniden açmayı dene.", color = Color.White)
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

        // Keep the internal 8x8 board hidden; only the detected outer boundary is shown.
        pts.forEach { point ->
            drawCircle(Color(0xFF8BCF9B), radius = 6.dp.toPx(), center = point)
        }
    }
}
