package ru.pricelens.domain.scanner

import ru.pricelens.domain.model.OcrLine
import ru.pricelens.domain.model.PriceCandidate
import java.math.BigDecimal

/** Converts OCR lines into plausible shelf-price candidates. No camera/ML Kit types leak here. */
class PriceTextParser(
    private val maxCandidates: Int = 6,
) {
    fun parse(lines: List<OcrLine>): List<PriceCandidate> = lines.mapNotNull(::parseLine)
        .distinctBy { candidate ->
            val b = candidate.bounds
            "${candidate.amount.stripTrailingZeros()}_${b.left.toInt()}_${b.top.toInt()}"
        }
        .sortedBy { it.bounds.top }
        .take(maxCandidates)

    private fun parseLine(line: OcrLine): PriceCandidate? {
        val text = line.text.trim()
        if (text.isEmpty() || text.length > MAX_LINE_LENGTH) return null

        val matches = numberPattern.findAll(text).toList()
        if (matches.size != 1) return null
        val rawNumber = matches.single().value
        val amount = parseAmount(rawNumber) ?: return null
        if (amount <= BigDecimal.ZERO || amount > MAX_PRICE) return null

        val hasCurrencyCue = currencyCue.containsMatchIn(text)
        val hasPriceFormatting = rawNumber.any { it == ',' || it == '.' || it.isWhitespace() || it == '\u00A0' || it == '\u202F' }
        if (measurementUnit.containsMatchIn(text) && !hasCurrencyCue) return null
        if (nonPriceHint.containsMatchIn(text) && !hasCurrencyCue) return null
        // Whole-number shelf labels without a printed currency symbol are common. Keep them,
        // while rejecting long serial/barcode-like strings and unrelated verbose OCR lines.
        if (!hasCurrencyCue && !hasPriceFormatting && rawNumber.length > MAX_BARE_INTEGER_DIGITS) return null
        if (!hasCurrencyCue && text.length > MAX_BARE_LINE_LENGTH) return null
        if (line.bounds.width <= 0f || line.bounds.height <= 0f) return null

        return PriceCandidate(text = text, amount = amount, bounds = line.bounds)
    }

    private fun parseAmount(raw: String): BigDecimal? {
        val value = raw.filter { it.isDigit() || it == '.' || it == ',' }
        if (value.isEmpty()) return null

        val lastDot = value.lastIndexOf('.')
        val lastComma = value.lastIndexOf(',')
        val decimalSeparator = when {
            lastDot >= 0 && lastComma >= 0 -> if (lastDot > lastComma) '.' else ','
            lastDot >= 0 -> if (value.length - lastDot - 1 in 1..2) '.' else null
            lastComma >= 0 -> if (value.length - lastComma - 1 in 1..2) ',' else null
            else -> null
        }

        val integerPart = if (decimalSeparator == null) {
            value.filter(Char::isDigit)
        } else {
            value.substringBeforeLast(decimalSeparator).filter(Char::isDigit)
        }
        val fractionalPart = if (decimalSeparator == null) {
            ""
        } else {
            value.substringAfterLast(decimalSeparator).filter(Char::isDigit)
        }
        if (integerPart.isEmpty() || (decimalSeparator != null && fractionalPart.isEmpty())) return null

        val normalized = if (decimalSeparator == null) integerPart else "$integerPart.$fractionalPart"
        return runCatching { BigDecimal(normalized) }.getOrNull()
    }

    private companion object {
        private const val MAX_LINE_LENGTH = 48
        private const val MAX_BARE_INTEGER_DIGITS = 5
        private const val MAX_BARE_LINE_LENGTH = 12
        private val MAX_PRICE = BigDecimal("100000000")
        private val numberPattern = Regex("""(?<![\p{L}\p{N}])\d+(?:[ \u00A0\u202F,.]\d+)*(?![\p{L}\p{N}])""")
        private val currencyCue = Regex(
            """(?iu)(?:[$€£¥₽₸₴₺₩₹]|\b(?:RUB|RUR|USD|EUR|GBP|CNY|KZT|UAH|TRY|KRW|INR|CHF|PLN)\b|руб(?:\.|л(?:я|ей)?)?)""",
        )
        private val measurementUnit = Regex(
            """(?iu)(?:^|\s)(?:кг|гр|г|мг|мл|л|шт|kg|g|mg|ml|l|pcs|cm|mm|см|мм)(?:$|\s)""",
        )
        private val nonPriceHint = Regex("""(?iu)(?:%|скидка|экономия|вес|объём|объем)""")
    }
}
