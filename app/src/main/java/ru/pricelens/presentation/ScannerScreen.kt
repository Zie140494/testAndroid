package ru.pricelens.presentation

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.pricelens.domain.model.Currency
import ru.pricelens.domain.model.PriceCandidate
import ru.pricelens.domain.model.RateQuote
import ru.pricelens.ui.theme.Accent
import ru.pricelens.ui.theme.Ink
import ru.pricelens.ui.theme.InkSoft
import ru.pricelens.ui.theme.TextMuted
import ru.pricelens.ui.theme.Warning
import ru.pricelens.ui.theme.White
import kotlin.math.roundToInt

@Composable
fun ScannerScreen(viewModel: ScannerViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionAlreadyRequested by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.refreshRatesIfStale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        cameraGranted = granted
        permissionAlreadyRequested = true
        if (granted) cameraError = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        if (cameraGranted) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                onPricesDetected = viewModel::onPricesDetected,
                onCameraError = { cameraError = it },
            )
            CameraScrim()
            if (uiState.detections.isEmpty()) {
                ScanTarget(modifier = Modifier.align(Alignment.Center).offset(y = (-26).dp))
            } else {
                PriceDetectionOverlay(
                    detections = uiState.detections,
                    quote = uiState.rate,
                    fromCurrency = uiState.pair.from,
                    rateLoading = uiState.isRateLoading,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            cameraError?.let { CameraErrorMessage(it, Modifier.align(Alignment.Center)) }
            ScannerHeader(Modifier.align(Alignment.TopCenter))
            RateControlPanel(
                state = uiState,
                onSelectFrom = viewModel::selectFrom,
                onSelectTo = viewModel::selectTo,
                onSwap = viewModel::swapCurrencies,
                onRefresh = viewModel::refreshRates,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        } else {
            CameraPermissionScreen(
                askedBefore = permissionAlreadyRequested,
                onRequestPermission = {
                    val activity = context as? Activity
                    val shouldOpenSettings = permissionAlreadyRequested && activity != null &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
                    if (shouldOpenSettings) {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(settingsIntent)
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
            )
        }
    }
}

@Composable
private fun CameraScrim() {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color.Black.copy(alpha = 0.60f),
                        0.20f to Color.Black.copy(alpha = 0.15f),
                        0.53f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.12f),
                        1f to Color.Black.copy(alpha = 0.32f),
                    ),
                ),
            ),
    )
}

@Composable
private fun ScannerHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LensLogo(Modifier.size(44.dp))
        Spacer(Modifier.width(11.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "ЦЕНА В ФОКУСЕ",
                color = White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "Перевод прямо на ценнике",
                color = White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Ink.copy(alpha = 0.40f))
                .border(1.dp, White.copy(alpha = 0.18f), CircleShape)
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Accent))
            Text(
                text = "СКАНЕР LIVE",
                color = White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
        }
    }
}

@Composable
private fun LensLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(15.dp))
            .clip(RoundedCornerShape(15.dp))
            .background(Accent),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(25.dp)) {
            val stroke = 2.4.dp.toPx()
            val length = size.minDimension * 0.30f
            val inset = size.minDimension * 0.10f
            val right = size.width - inset
            val bottom = size.height - inset
            val color = Ink
            // Four focus corners.
            drawLine(color, Offset(inset, inset), Offset(inset + length, inset), stroke)
            drawLine(color, Offset(inset, inset), Offset(inset, inset + length), stroke)
            drawLine(color, Offset(right - length, inset), Offset(right, inset), stroke)
            drawLine(color, Offset(right, inset), Offset(right, inset + length), stroke)
            drawLine(color, Offset(inset, bottom - length), Offset(inset, bottom), stroke)
            drawLine(color, Offset(inset, bottom), Offset(inset + length, bottom), stroke)
            drawLine(color, Offset(right - length, bottom), Offset(right, bottom), stroke)
            drawLine(color, Offset(right, bottom - length), Offset(right, bottom), stroke)
            drawCircle(color = color, radius = size.minDimension * 0.14f)
        }
    }
}

@Composable
private fun ScanTarget(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(17.dp),
    ) {
        Canvas(Modifier.width(272.dp).height(170.dp)) {
            val corner = 25.dp.toPx()
            val stroke = 2.3.dp.toPx()
            val inset = stroke / 2f
            val right = size.width - inset
            val bottom = size.height - inset
            val color = Accent.copy(alpha = 0.92f)
            // Rounded-appearing corner guides; deliberately leave the center clear for the tag.
            drawLine(color, Offset(inset, corner), Offset(inset, inset), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(inset, inset), Offset(corner, inset), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(right - corner, inset), Offset(right, inset), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(right, inset), Offset(right, corner), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(inset, bottom - corner), Offset(inset, bottom), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(inset, bottom), Offset(corner, bottom), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(right - corner, bottom), Offset(right, bottom), stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(right, bottom - corner), Offset(right, bottom), stroke, cap = StrokeCap.Round)
            drawLine(
                color.copy(alpha = 0.38f),
                Offset(size.width * 0.5f - 10.dp.toPx(), size.height * 0.5f),
                Offset(size.width * 0.5f + 10.dp.toPx(), size.height * 0.5f),
                1.dp.toPx(),
            )
        }
        Text(
            text = "Наведите камеру на ценник",
            color = White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(CircleShape)
                .background(Ink.copy(alpha = 0.48f))
                .padding(horizontal = 15.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun PriceDetectionOverlay(
    detections: List<PriceCandidate>,
    quote: RateQuote?,
    fromCurrency: Currency,
    rateLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val chipWidthPx = with(density) { 170.dp.toPx() }
        val chipHeightPx = with(density) { 62.dp.toPx() }
        val sideMarginPx = with(density) { 12.dp.toPx() }
        val topMarginPx = with(density) { 102.dp.toPx() }
        val panelReservePx = with(density) { 286.dp.toPx() }
        val lowerLimit = (heightPx - panelReservePx - chipHeightPx).coerceAtLeast(topMarginPx)

        Canvas(Modifier.fillMaxSize()) {
            detections.forEach { item ->
                val bounds = item.bounds
                drawRoundRect(
                    color = Accent.copy(alpha = 0.82f),
                    topLeft = Offset(bounds.left, bounds.top),
                    size = Size(bounds.width.coerceAtLeast(1f), bounds.height.coerceAtLeast(1f)),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }
        }

        detections.forEach { item ->
            val x = (item.bounds.centerX - chipWidthPx / 2f)
                .coerceIn(sideMarginPx, (widthPx - chipWidthPx - sideMarginPx).coerceAtLeast(sideMarginPx))
            val above = item.bounds.top - chipHeightPx - with(density) { 9.dp.toPx() }
            val below = item.bounds.bottom + with(density) { 8.dp.toPx() }
            val proposedY = if (above >= topMarginPx) above else below
            val y = proposedY.coerceIn(topMarginPx, lowerLimit)
            PriceChip(
                candidate = item,
                quote = quote,
                fromCurrency = fromCurrency,
                rateLoading = rateLoading,
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .width(170.dp)
                    .height(62.dp),
            )
        }
    }
}

@Composable
private fun PriceChip(
    candidate: PriceCandidate,
    quote: RateQuote?,
    fromCurrency: Currency,
    rateLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentQuote = quote?.takeIf {
        it.from.code.isNotBlank() && it.to.code.isNotBlank()
    }
    val sourceCurrency = currentQuote?.from ?: fromCurrency
    val converted = currentQuote?.convert(candidate.amount)?.let { currentQuote.to.formatAmount(it) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        color = Ink.copy(alpha = 0.96f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.90f)),
        shadowElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(Accent),
            )
            Spacer(Modifier.width(9.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = sourceCurrency.formatAmount(candidate.amount),
                    color = White.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                Text(
                    text = converted ?: if (rateLoading) "Курс загружается" else "Нет курса",
                    color = if (converted == null) Warning else Accent,
                    fontSize = if (converted == null) 11.sp else 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun CameraErrorMessage(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(horizontal = 28.dp),
        color = Ink.copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, White.copy(alpha = 0.14f)),
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            color = White,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CameraPermissionScreen(
    askedBefore: Boolean,
    onRequestPermission: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Ink, InkSoft, Color(0xFF23342C))),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = Accent.copy(alpha = 0.07f),
                radius = size.width * 0.54f,
                center = Offset(size.width * 0.50f, size.height * 0.33f),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Accent.copy(alpha = 0.05f),
                radius = size.width * 0.39f,
                center = Offset(size.width * 0.50f, size.height * 0.33f),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            LensLogo(Modifier.size(68.dp))
            Text(
                text = "Цена в фокусе",
                color = White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Наведите камеру на ценник — приложение покажет цену в выбранной валюте.",
                color = White.copy(alpha = 0.72f),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text(
                    text = if (askedBefore) "Разрешить доступ к камере" else "Включить сканер",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
            Text(
                text = "Распознавание цен происходит на устройстве. Фото не сохраняются.",
                color = White.copy(alpha = 0.48f),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
