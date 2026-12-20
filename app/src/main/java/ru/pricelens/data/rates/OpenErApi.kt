package ru.pricelens.data.rates

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.pricelens.domain.repository.ExchangeRatesApi
import ru.pricelens.domain.repository.RemoteRateSnapshot
import java.net.HttpURLConnection
import java.net.URL

/** Adapter for the keyless Open Exchange Rates API endpoint used by the app. */
class OpenErApi(
    private val urlForBase: (String) -> String = { base ->
        "https://open.er-api.com/v6/latest/${base.uppercase()}"
    },
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : ExchangeRatesApi {
    override suspend fun fetchLatest(baseCode: String): RemoteRateSnapshot = withContext(Dispatchers.IO) {
        val connection = (URL(urlForBase(baseCode)).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PriceLens-Android/1.0")
        }

        try {
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: throw IllegalStateException("Rate service returned an empty response")
            if (status !in 200..299) throw IllegalStateException("Rate service returned HTTP $status")

            val root = JSONObject(body)
            if (root.optString("result") != "success") {
                throw IllegalStateException("Rate service did not return a successful result")
            }
            val base = root.optString("base_code").uppercase()
            val rateObject = root.optJSONObject("rates")
                ?: throw IllegalStateException("Rate service response has no rates")
            val rates = buildMap {
                val keys = rateObject.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val code = key.uppercase()
                    val rate = rateObject.optDouble(key, Double.NaN)
                    if (rate.isFinite() && rate > 0.0) put(code, rate)
                }
            }
            val updatedAt = root.optLong("time_last_update_unix", nowMillis() / 1_000L) * 1_000L
            if (base.isBlank() || rates.isEmpty()) throw IllegalStateException("Rate service response is incomplete")
            RemoteRateSnapshot(baseCode = base, rates = rates, updatedAtMillis = updatedAt)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MILLIS = 5_000
        const val READ_TIMEOUT_MILLIS = 8_000
    }
}
