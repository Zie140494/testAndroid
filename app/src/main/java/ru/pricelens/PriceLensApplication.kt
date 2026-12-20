package ru.pricelens

import android.app.Application
import ru.pricelens.data.local.AppDataStore
import ru.pricelens.data.local.DataStoreCurrencyPairStore
import ru.pricelens.data.local.DataStoreRateCache
import ru.pricelens.data.rates.OpenErApi
import ru.pricelens.domain.repository.CurrencyPairStore
import ru.pricelens.domain.repository.DefaultExchangeRateRepository
import ru.pricelens.domain.repository.ExchangeRateRepository

class PriceLensApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val store = AppDataStore(this).preferences
        container = AppContainer(
            exchangeRateRepository = DefaultExchangeRateRepository(
                api = OpenErApi(),
                cache = DataStoreRateCache(store),
            ),
            currencyPairStore = DataStoreCurrencyPairStore(store),
        )
    }
}

class AppContainer(
    val exchangeRateRepository: ExchangeRateRepository,
    val currencyPairStore: CurrencyPairStore,
)
