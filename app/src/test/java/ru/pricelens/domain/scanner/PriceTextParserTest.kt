package ru.pricelens.domain.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.pricelens.domain.model.OcrLine
import ru.pricelens.domain.model.PriceBounds

class PriceTextParserTest {
    private val parser = PriceTextParser()

    @Test
    fun `parses Russian thousands and decimal separators`() {
        val result = parser.parse(listOf(line("1 299,90 ₽"))).single()

        assertEquals(0, result.amount.compareTo("1299.90".toBigDecimal()))
    }

    @Test
    fun `parses US formatted currency amount`() {
        val result = parser.parse(listOf(line("\$1,299.99"))).single()

        assertEquals(0, result.amount.compareTo("1299.99".toBigDecimal()))
    }

    @Test
    fun `accepts a whole-number price with no currency sign`() {
        val result = parser.parse(listOf(line("1299"))).single()

        assertEquals(0, result.amount.compareTo("1299".toBigDecimal()))
    }

    @Test
    fun `ignores measurements barcode-like lines and multiple numbers`() {
        val result = parser.parse(
            listOf(
                line("500 мл"),
                line("10%"),
                line("4601234567890"),
                line("2 for \$3"),
            ),
        )

        assertTrue(result.isEmpty())
    }

    private fun line(text: String) = OcrLine(
        text = text,
        bounds = PriceBounds(left = 10f, top = 20f, right = 120f, bottom = 56f),
    )
}
