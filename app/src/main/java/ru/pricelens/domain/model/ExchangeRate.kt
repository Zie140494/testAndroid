package ru.pricelens.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

/** A complete rate table for one base currency, suitable for offline persistence. */
data class RateSnapshot(
    val baseCode: String,
    val rates: Map<String, Double>,
    /** Time at which this app fetched the table; used to decide when to refresh. */
    val fetchedAtMillis: Long,
    /** Provider's published update time. */
    val updatedAtMillis: Long,
)

enum class RateSource {
    NETWORK,
    CACHE,
    LOCAL,
}

data class RateQuote(
    val from: Currency,
    val to: Currency,
    val rate: BigDecimal,
    val updatedAtMillis: Long,
    val source: RateSource,
) {
    fun convert(amount: BigDecimal): BigDecimal = amount
        .multiply(rate)
        .setScale(to.fractionDigits, RoundingMode.HALF_UP)
}

data class PriceBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centerX: Float get() = (left + right) / 2f
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class OcrLine(
    val text: String,
    val bounds: PriceBounds,
)

data class PriceCandidate(
    val text: String,
    val amount: BigDecimal,
    val bounds: PriceBounds,
)
