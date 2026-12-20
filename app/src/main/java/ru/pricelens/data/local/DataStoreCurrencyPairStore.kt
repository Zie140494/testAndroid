package ru.pricelens.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import ru.pricelens.domain.model.CurrencyCatalog
import ru.pricelens.domain.model.CurrencyPair
import ru.pricelens.domain.repository.CurrencyPairStore

class DataStoreCurrencyPairStore(
    private val dataStore: DataStore<Preferences>,
) : CurrencyPairStore {
    override suspend fun read(): CurrencyPair {
        val preferences = dataStore.data.first()
        val from = CurrencyCatalog.find(preferences[FROM_CODE]) ?: CurrencyCatalog.defaultPair.from
        val to = CurrencyCatalog.find(preferences[TO_CODE]) ?: CurrencyCatalog.defaultPair.to
        return CurrencyPair(from = from, to = to)
    }

    override suspend fun write(pair: CurrencyPair) {
        dataStore.edit { preferences ->
            preferences[FROM_CODE] = pair.from.code
            preferences[TO_CODE] = pair.to.code
        }
    }

    private companion object {
        val FROM_CODE = stringPreferencesKey("selected_currency_from")
        val TO_CODE = stringPreferencesKey("selected_currency_to")
    }
}
