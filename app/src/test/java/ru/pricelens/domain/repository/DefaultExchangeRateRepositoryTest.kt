package ru.pricelens.domain.repository

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.pricelens.domain.model.CurrencyCatalog
import ru.pricelens.domain.model.RateSnapshot
import ru.pricelens.domain.model.RateSource

class DefaultExchangeRateRepositoryTest {
    @Test
    fun `fetches and persists an online rate table`() = runTest {
        val cache = MemoryRateCache()
        val api = FakeRateApi(remoteSnapshot("USD", 91.25))
        val repository = DefaultExchangeRateRepository(api, cache, nowMillis = { NOW })

        val quote = repository.getQuote(CurrencyCatalog.find("USD")!!, CurrencyCatalog.find("RUB")!!)

        assertEquals(0, quote.rate.compareTo("91.25".toBigDecimal()))
        assertEquals(RateSource.NETWORK, quote.source)
        assertEquals(91.25, cache.read("USD")!!.rates["RUB"]!!, 0.0)
    }

    @Test
    fun `falls back to the persisted table when refresh fails`() = runTest {
        val cache = MemoryRateCache()
        cache.write(snapshot("USD", 88.5))
        val api = FakeRateApi(failure = IllegalStateException("offline"))
        val repository = DefaultExchangeRateRepository(api, cache, nowMillis = { NOW })

        val quote = repository.getQuote(
            CurrencyCatalog.find("USD")!!,
            CurrencyCatalog.find("RUB")!!,
            forceRefresh = true,
        )

        assertEquals(0, quote.rate.compareTo("88.5".toBigDecimal()))
        assertEquals(RateSource.CACHE, quote.source)
    }

    @Test
    fun `reports unavailable when neither network nor cache can provide a rate`() = runTest {
        val repository = DefaultExchangeRateRepository(
            api = FakeRateApi(failure = IllegalStateException("offline")),
            cache = MemoryRateCache(),
            nowMillis = { NOW },
        )

        val failure = runCatching {
            repository.getQuote(CurrencyCatalog.find("USD")!!, CurrencyCatalog.find("RUB")!!)
        }.exceptionOrNull()

        assertTrue(failure is RateUnavailableException)
    }

    private class MemoryRateCache : RateCache {
        private val values = mutableMapOf<String, RateSnapshot>()
        override suspend fun read(baseCode: String) = values[baseCode]
        override suspend fun write(snapshot: RateSnapshot) {
            values[snapshot.baseCode] = snapshot
        }
    }

    private class FakeRateApi(
        private val response: RemoteRateSnapshot? = null,
        private val failure: Exception? = null,
    ) : ExchangeRatesApi {
        override suspend fun fetchLatest(baseCode: String): RemoteRateSnapshot {
            failure?.let { throw it }
            return response ?: error("No fake response configured")
        }
    }

    private fun remoteSnapshot(base: String, rubRate: Double) = RemoteRateSnapshot(
        baseCode = base,
        rates = mapOf("RUB" to rubRate, base to 1.0),
        updatedAtMillis = NOW,
    )

    private fun snapshot(base: String, rubRate: Double) = RateSnapshot(
        baseCode = base,
        rates = mapOf("RUB" to rubRate, base to 1.0),
        fetchedAtMillis = NOW,
        updatedAtMillis = NOW,
    )

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
