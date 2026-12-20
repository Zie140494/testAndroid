package ru.pricelens.domain.repository

import kotlinx.coroutines.CancellationException
import ru.pricelens.domain.model.Currency
import ru.pricelens.domain.model.RateQuote
import ru.pricelens.domain.model.RateSnapshot
import ru.pricelens.domain.model.RateSource
import java.math.BigDecimal

class DefaultExchangeRateRepository(
    private val api: ExchangeRatesApi,
    private val cache: RateCache,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val refreshAfterMillis: Long = DEFAULT_REFRESH_AFTER_MILLIS,
) : ExchangeRateRepository {

    override suspend fun getQuote(
        from: Currency,
        to: Currency,
        forceRefresh: Boolean,
    ): RateQuote {
        if (from.code == to.code) {
            return RateQuote(from, to, BigDecimal.ONE, nowMillis(), RateSource.LOCAL)
        }

        val now = nowMillis()
        var cached = try {
            cache.read(from.code)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A local storage issue should not prevent a network refresh.
            null
        }
        val cachedRate = cached?.rates?.get(to.code)
        val cachedIsFresh = cached != null &&
            cachedRate.isUsable() &&
            now - cached.fetchedAtMillis < refreshAfterMillis

        if (forceRefresh || !cachedIsFresh) {
            try {
                val remote = api.fetchLatest(from.code)
                val rate = remote.rates[to.code]
                if (remote.baseCode != from.code || !rate.isUsable()) {
                    throw IllegalStateException("Rate provider returned an incomplete table")
                }
                val snapshot = RateSnapshot(
                    baseCode = remote.baseCode,
                    rates = remote.rates + (remote.baseCode to 1.0),
                    fetchedAtMillis = nowMillis(),
                    updatedAtMillis = remote.updatedAtMillis,
                )
                try {
                    cache.write(snapshot)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Keep the fresh network result usable for this session even if disk is full.
                }
                cached = snapshot
                return quote(from, to, rate!!, remote.updatedAtMillis, RateSource.NETWORK)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val fallbackRate = cached?.rates?.get(to.code)
                if (fallbackRate.isUsable()) {
                    return quote(
                        from = from,
                        to = to,
                        value = fallbackRate!!,
                        updatedAt = cached!!.updatedAtMillis,
                        source = RateSource.CACHE,
                    )
                }
                throw RateUnavailableException(failure)
            }
        }

        if (cachedRate.isUsable()) {
            return quote(
                from = from,
                to = to,
                value = cachedRate!!,
                updatedAt = cached!!.updatedAtMillis,
                source = RateSource.CACHE,
            )
        }

        // Defensive guard for an incomplete persisted table.
        throw RateUnavailableException()
    }

    private fun quote(
        from: Currency,
        to: Currency,
        value: Double,
        updatedAt: Long,
        source: RateSource,
    ) = RateQuote(
        from = from,
        to = to,
        rate = BigDecimal.valueOf(value),
        updatedAtMillis = updatedAt,
        source = source,
    )

    private fun Double?.isUsable(): Boolean = this != null && isFinite() && this > 0.0

    companion object {
        const val DEFAULT_REFRESH_AFTER_MILLIS: Long = 6 * 60 * 60 * 1000L
    }
}
