package com.mangawt.satrancasistani

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executor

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
            Text("Gerçek tahtan için kamera yardımcısı", color = Color(0xFFB8C8BD), fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .background(Color(0xFF202B24), RoundedCornerShape(18.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasCamera) {
                    CameraBoardPreview(
                        modifier = Modifier.fillMaxSize(),
                        executor = ContextCompat.getMainExecutor(context)
                    )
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
            Text("İlk adım: Tahtayı çerçevenin içine yerleştir.", color = Color.White, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(5.dp))
            Text(
                "Bu sürüm henüz taşları veya hamleleri tanımaz. Önce kamera görüntüsü ve tahta hizalaması test ediliyor.",
                color = Color(0xFFB8C8BD), fontSize = 12.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("Sürüm 0.1.0 • Kamera prototipi", color = Color(0xFF82968A), fontSize = 11.sp)
        }
    }
}

@Composable
private fun CameraBoardPreview(modifier: Modifier = Modifier, executor: Executor) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraError by remember { mutableStateOf(false) }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview
                        )
                    } catch (_: Exception) {
                        cameraError = true
                    }
                }, executor)
                previewView
            }
        )
        BoardGuideOverlay(modifier = Modifier.fillMaxWidth(0.88f).aspectRatio(1f))
        if (cameraError) {
            Text("Kamera başlatılamadı. Uygulamayı yeniden açmayı dene.", color = Color.White)
        }
        Text(
            "TAHTAYI BU ALANA HİZALA",
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                .background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 7.dp),
            color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BoardGuideOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = size.width / 8f
        val lineColor = Color(0xDDFFFFFF)
        drawRect(Color(0x228BCF9B), style = Stroke(width = 3.dp.toPx()))
        for (i in 1..7) {
            val p = i * cell
            drawLine(lineColor, Offset(p, 0f), Offset(p, size.height), 1.dp.toPx())
            drawLine(lineColor, Offset(0f, p), Offset(size.width, p), 1.dp.toPx())
        }
        drawRect(Color(0xAA8BCF9B), style = Stroke(width = 2.dp.toPx()))
        val corner = 16.dp.toPx()
        val thick = 4.dp.toPx()
        val points = listOf(
            Triple(0f, 0f, 1f), Triple(size.width, 0f, -1f),
            Triple(0f, size.height, 1f), Triple(size.width, size.height, -1f)
        )
        points.forEach { (x, y, direction) ->
            drawLine(Color(0xFF8BCF9B), Offset(x, y), Offset(x + corner * direction, y), thick)
            drawLine(Color(0xFF8BCF9B), Offset(x, y), Offset(x, y + corner * if (y == 0f) 1f else -1f), thick)
        }
    }
}
