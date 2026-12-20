package ru.pricelens.domain.repository

import ru.pricelens.domain.model.Currency
import ru.pricelens.domain.model.RateQuote
import ru.pricelens.domain.model.RateSnapshot

interface ExchangeRateRepository {
    /**
     * Returns a quote from the newest usable snapshot. Stale snapshots are used as an
     * offline fallback if the network refresh fails.
     */
    suspend fun getQuote(
        from: Currency,
        to: Currency,
        forceRefresh: Boolean = false,
    ): RateQuote
}

interface ExchangeRatesApi {
    suspend fun fetchLatest(baseCode: String): RemoteRateSnapshot
}

data class RemoteRateSnapshot(
    val baseCode: String,
    val rates: Map<String, Double>,
    val updatedAtMillis: Long,
)

interface RateCache {
    suspend fun read(baseCode: String): RateSnapshot?
    suspend fun write(snapshot: RateSnapshot)
}

class RateUnavailableException(cause: Throwable? = null) :
    Exception("No exchange rate is available for this currency pair", cause)
