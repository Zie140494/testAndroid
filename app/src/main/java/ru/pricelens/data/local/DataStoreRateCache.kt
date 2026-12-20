package ru.pricelens.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import ru.pricelens.domain.model.RateSnapshot
import ru.pricelens.domain.repository.RateCache

class DataStoreRateCache(
    private val dataStore: DataStore<Preferences>,
) : RateCache {
    override suspend fun read(baseCode: String): RateSnapshot? {
        val raw = dataStore.data.first()[snapshotKey(baseCode)] ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val rateObject = root.getJSONObject("rates")
            val rates = buildMap {
                val keys = rateObject.keys()
                while (keys.hasNext()) {
                    val code = keys.next()
                    val value = rateObject.optDouble(code, Double.NaN)
                    if (value.isFinite() && value > 0.0) put(code, value)
                }
            }
            RateSnapshot(
                baseCode = root.getString("base"),
                rates = rates,
                fetchedAtMillis = root.getLong("fetchedAt"),
                updatedAtMillis = root.getLong("updatedAt"),
            )
        }.getOrNull()
    }

    override suspend fun write(snapshot: RateSnapshot) {
        val rateObject = JSONObject()
        snapshot.rates.forEach { (code, value) ->
            if (value.isFinite() && value > 0.0) rateObject.put(code, value)
        }
        val serialized = JSONObject()
            .put("base", snapshot.baseCode)
            .put("fetchedAt", snapshot.fetchedAtMillis)
            .put("updatedAt", snapshot.updatedAtMillis)
            .put("rates", rateObject)
            .toString()
        dataStore.edit { preferences ->
            preferences[snapshotKey(snapshot.baseCode)] = serialized
        }
    }

    private fun snapshotKey(baseCode: String) = stringPreferencesKey("rate_table_${baseCode.uppercase()}")
}
