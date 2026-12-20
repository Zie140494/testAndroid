package ru.pricelens.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.pricelens.domain.model.Currency
import ru.pricelens.domain.model.CurrencyCatalog
import ru.pricelens.domain.model.RateQuote
import ru.pricelens.domain.model.RateSource
import ru.pricelens.ui.theme.Accent
import ru.pricelens.ui.theme.Ink
import ru.pricelens.ui.theme.Line
import ru.pricelens.ui.theme.Panel
import ru.pricelens.ui.theme.TextMuted
import ru.pricelens.ui.theme.TextStrong
import ru.pricelens.ui.theme.Warning
import ru.pricelens.ui.theme.White
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RateControlPanel(
    state: ScannerUiState,
    onSelectFrom: (Currency) -> Unit,
    onSelectTo: (Currency) -> Unit,
    onSwap: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Panel,
        shadowElevation = 18.dp,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 17.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "КУРС ВАЛЮТ",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.25.sp,
                    )
                    Text(
                        text = state.rate?.let(::formatRateLine)
                            ?: if (state.isRateLoading) "Получаем курс…" else "Курс недоступен",
                        color = TextStrong,
                        fontSize = if (state.rate == null) 14.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.rate?.let(::formatUpdateLabel)
                            ?: if (state.isRateLoading) "Обновляем автоматически" else "Нужен интернет для первого курса",
                        color = TextMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                RateStatusPill(state.rate, state.isRateLoading, state.rateError != null)
                Spacer(Modifier.width(7.dp))
                RefreshButton(loading = state.isRateLoading, onClick = onRefresh)
            }

            Spacer(Modifier.height(15.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ИЗ",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "В",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                CurrencyPicker(
                    currency = state.pair.from,
                    onSelect = onSelectFrom,
                    modifier = Modifier.weight(1f),
                )
                SwapButton(onClick = onSwap)
                CurrencyPicker(
                    currency = state.pair.to,
                    onSelect = onSelectTo,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.rateError != null) {
                Text(
                    text = state.rateError,
                    color = Warning,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 8.dp, start = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun CurrencyPicker(
    currency: Currency,
    onSelect: (Currency) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clickable { expanded = true },
            shape = RoundedCornerShape(17.dp),
            color = White,
            border = BorderStroke(1.dp, Line),
        ) {
            Row(
                modifier = Modifier.padding(start = 13.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = currency.code,
                        color = TextStrong,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = currency.name,
                        color = TextMuted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ChevronDown(Modifier.size(15.dp), color = TextMuted)
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 380.dp),
        ) {
            CurrencyCatalog.all.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.code,
                                    color = if (option.code == currency.code) Ink else TextStrong,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = option.name,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                )
                            }
                            if (option.code == currency.code) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Accent),
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun SwapButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Ink,
        shadowElevation = 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            SwapGlyph(Modifier.size(19.dp), color = Accent)
        }
    }
}

@Composable
private fun RefreshButton(loading: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = White,
        border = BorderStroke(1.dp, Line),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Ink,
                    strokeWidth = 2.dp,
                )
            } else {
                RefreshGlyph(Modifier.size(17.dp), color = Ink)
            }
        }
    }
}

@Composable
private fun RateStatusPill(rate: RateQuote?, loading: Boolean, hasError: Boolean) {
    val label: String
    val color: Color
    when {
        hasError -> {
            label = "НЕТ КУРСА"
            color = Warning
        }
        loading && rate == null -> {
            label = "ПОИСК"
            color = TextMuted
        }
        loading -> {
            label = "ОБНОВЛЯЕМ"
            color = TextMuted
        }
        rate?.source == RateSource.CACHE -> {
            label = "СОХРАНЁН"
            color = Color(0xFF9A6A1E)
        }
        rate?.source == RateSource.LOCAL -> {
            label = "1 К 1"
            color = Color(0xFF47752F)
        }
        else -> {
            label = "АКТУАЛЕН"
            color = Color(0xFF47752F)
        }
    }
    Text(
        text = label,
        color = color,
        fontSize = 8.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.45.sp,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Composable
private fun SwapGlyph(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val left = size.width * 0.12f
        val right = size.width * 0.88f
        val y1 = size.height * 0.34f
        val y2 = size.height * 0.67f
        drawLine(color, Offset(left, y1), Offset(right, y1), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(right, y1), Offset(right - size.width * 0.22f, y1 - size.height * 0.18f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(right, y1), Offset(right - size.width * 0.22f, y1 + size.height * 0.18f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(right, y2), Offset(left, y2), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(left, y2), Offset(left + size.width * 0.22f, y2 - size.height * 0.18f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(left, y2), Offset(left + size.width * 0.22f, y2 + size.height * 0.18f), stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun RefreshGlyph(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        drawArc(
            color = color,
            startAngle = 35f,
            sweepAngle = 292f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.15f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.70f, size.height * 0.70f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val x = size.width * 0.82f
        val y = size.height * 0.28f
        drawLine(color, Offset(x, y), Offset(x - size.width * 0.25f, y - size.height * 0.02f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(x, y), Offset(x - size.width * 0.05f, y + size.height * 0.22f), stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun ChevronDown(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        drawLine(color, Offset(size.width * 0.22f, size.height * 0.38f), Offset(size.width * 0.50f, size.height * 0.66f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.50f, size.height * 0.66f), Offset(size.width * 0.78f, size.height * 0.38f), stroke, cap = StrokeCap.Round)
    }
}

private fun formatRateLine(quote: RateQuote): String {
    val formatter = NumberFormat.getNumberInstance(Locale("ru", "RU")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 4
        isGroupingUsed = false
    }
    return "1 ${quote.from.code} = ${formatter.format(quote.rate)} ${quote.to.code}"
}

private fun formatUpdateLabel(quote: RateQuote): String {
    val formattedDate = SimpleDateFormat("d MMM, HH:mm", Locale("ru", "RU"))
        .format(Date(quote.updatedAtMillis))
    return when (quote.source) {
        RateSource.NETWORK -> "Обновлено $formattedDate"
        RateSource.CACHE -> "Сохранённый курс · $formattedDate"
        RateSource.LOCAL -> "Одинаковые валюты · курс не нужен"
    }
}
