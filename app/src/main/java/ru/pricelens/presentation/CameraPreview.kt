package ru.pricelens.presentation

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import ru.pricelens.domain.model.OcrLine
import ru.pricelens.domain.model.PriceBounds
import ru.pricelens.domain.scanner.PriceTextParser
import java.util.concurrent.Executors

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onPricesDetected: (List<ru.pricelens.domain.model.PriceCandidate>) -> Unit,
    onCameraError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val currentOnPricesDetected by rememberUpdatedState(onPricesDetected)
    val currentOnCameraError by rememberUpdatedState(onCameraError)

    DisposableEffect(lifecycleOwner, previewView) {
        val recognizer: TextRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val parser = PriceTextParser()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val controller = LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        }
        previewView.controller = controller

        val analyzer = MlKitAnalyzer(
            listOf(recognizer),
            ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
            mainExecutor,
        ) { result ->
            val recognizedText = runCatching { result.getValue(recognizer) }.getOrNull()
            val lines = recognizedText?.textBlocks.orEmpty().flatMap { block ->
                block.lines.mapNotNull { line ->
                    val bounds = line.boundingBox ?: return@mapNotNull null
                    OcrLine(
                        text = line.text,
                        bounds = PriceBounds(
                            left = bounds.left.toFloat(),
                            top = bounds.top.toFloat(),
                            right = bounds.right.toFloat(),
                            bottom = bounds.bottom.toFloat(),
                        ),
                    )
                }
            }
            currentOnPricesDetected(parser.parse(lines))
        }
        controller.setImageAnalysisAnalyzer(analysisExecutor, analyzer)

        try {
            controller.bindToLifecycle(lifecycleOwner)
        } catch (_: Exception) {
            currentOnCameraError("Не удалось запустить камеру")
        }

        onDispose {
            runCatching { controller.clearImageAnalysisAnalyzer() }
            runCatching { controller.unbind() }
            analysisExecutor.shutdown()
            recognizer.close()
            previewView.controller = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { previewView },
        update = { },
    )
}
