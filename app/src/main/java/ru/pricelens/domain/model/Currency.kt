package ru.pricelens.domain.model

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** Currency metadata needed by the UI and by amount formatting. */
data class Currency(
    val code: String,
    val name: String,
    val symbol: String,
    val symbolBeforeAmount: Boolean = false,
    val fractionDigits: Int = 2,
) {
    fun formatAmount(amount: BigDecimal, includeSymbol: Boolean = true): String {
        val formatter = NumberFormat.getNumberInstance(RUSSIAN_LOCALE).apply {
            isGroupingUsed = true
            minimumFractionDigits = 0
            maximumFractionDigits = fractionDigits
        }
        val number = formatter.format(amount)
        if (!includeSymbol) return number
        val separator = if (symbol.length > 1 && symbolBeforeAmount) " " else ""
        return if (symbolBeforeAmount) "$symbol$separator$number" else "$number\u00A0$symbol"
    }

    companion object {
        private val RUSSIAN_LOCALE = Locale("ru", "RU")
    }
}

object CurrencyCatalog {
    val all: List<Currency> = listOf(
        Currency("RUB", "Российский рубль", "₽"),
        Currency("USD", "Доллар США", "$", symbolBeforeAmount = true),
        Currency("EUR", "Евро", "€", symbolBeforeAmount = true),
        Currency("CNY", "Китайский юань", "¥", symbolBeforeAmount = true),
        Currency("GBP", "Фунт стерлингов", "£", symbolBeforeAmount = true),
        Currency("KZT", "Казахстанский тенге", "₸"),
        Currency("TRY", "Турецкая лира", "₺"),
        Currency("AED", "Дирхам ОАЭ", "د.إ"),
        Currency("BYN", "Белорусский рубль", "Br"),
        Currency("UAH", "Украинская гривна", "₴"),
        Currency("JPY", "Японская иена", "¥", symbolBeforeAmount = true, fractionDigits = 0),
        Currency("KRW", "Южнокорейская вона", "₩", symbolBeforeAmount = true, fractionDigits = 0),
        Currency("INR", "Индийская рупия", "₹", symbolBeforeAmount = true),
        Currency("CAD", "Канадский доллар", "CA$", symbolBeforeAmount = true),
        Currency("AUD", "Австралийский доллар", "A$", symbolBeforeAmount = true),
        Currency("CHF", "Швейцарский франк", "CHF"),
        Currency("PLN", "Польский злотый", "zł"),
        Currency("CZK", "Чешская крона", "Kč"),
        Currency("SEK", "Шведская крона", "kr"),
        Currency("NOK", "Норвежская крона", "kr"),
        Currency("THB", "Тайский бат", "฿"),
        Currency("SGD", "Сингапурский доллар", "S$", symbolBeforeAmount = true),
        Currency("HKD", "Гонконгский доллар", "HK$", symbolBeforeAmount = true),
        Currency("BRL", "Бразильский реал", "R$", symbolBeforeAmount = true),
        Currency("MXN", "Мексиканское песо", "MX$", symbolBeforeAmount = true),
    )

    val defaultPair = CurrencyPair(
        from = all.first { it.code == "USD" },
        to = all.first { it.code == "RUB" },
    )

    fun find(code: String?): Currency? = all.firstOrNull { it.code == code?.uppercase(Locale.ROOT) }
}

data class CurrencyPair(
    val from: Currency,
    val to: Currency,
)
