package ru.pricelens.presentation

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.pricelens.domain.model.Currency
import ru.pricelens.domain.model.CurrencyCatalog
import ru.pricelens.domain.model.CurrencyPair
import ru.pricelens.domain.model.PriceCandidate
import ru.pricelens.domain.model.RateQuote
import ru.pricelens.domain.repository.CurrencyPairStore
import ru.pricelens.domain.repository.ExchangeRateRepository
import ru.pricelens.domain.repository.RateUnavailableException

data class ScannerUiState(
    val pair: CurrencyPair = CurrencyCatalog.defaultPair,
    val pairLoaded: Boolean = false,
    val rate: RateQuote? = null,
    val isRateLoading: Boolean = true,
    val rateError: String? = null,
    val detections: List<PriceCandidate> = emptyList(),
)

class ScannerViewModel(
    private val rateRepository: ExchangeRateRepository,
    private val pairStore: CurrencyPairStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState = _uiState.asStateFlow()

    private var rateJob: Job? = null
    private var requestSequence = 0L
    private var lastDetectionUpdateAt = 0L

    init {
        viewModelScope.launch {
            val pair = try {
                pairStore.read()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CurrencyCatalog.defaultPair
            }
            _uiState.update { it.copy(pair = pair, pairLoaded = true) }
            requestRate(pair, forceRefresh = false)
        }
    }

    fun selectFrom(currency: Currency) = updatePair { it.copy(from = currency) }

    fun selectTo(currency: Currency) = updatePair { it.copy(to = currency) }

    fun swapCurrencies() = updatePair { pair -> CurrencyPair(from = pair.to, to = pair.from) }

    fun refreshRates() {
        requestRate(_uiState.value.pair, forceRefresh = true)
    }

    fun refreshRatesIfStale() {
        val current = _uiState.value
        if (current.pairLoaded && !current.isRateLoading) {
            requestRate(current.pair, forceRefresh = false)
        }
    }

    fun onPricesDetected(prices: List<PriceCandidate>) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastDetectionUpdateAt < DETECTION_STATE_INTERVAL_MILLIS) return
        lastDetectionUpdateAt = now
        _uiState.update { current ->
            if (current.detections == prices) current else current.copy(detections = prices)
        }
    }

    private fun updatePair(transform: (CurrencyPair) -> CurrencyPair) {
        val next = transform(_uiState.value.pair)
        if (next == _uiState.value.pair) return

        _uiState.update {
            it.copy(pair = next, rate = null, isRateLoading = true, rateError = null)
        }
        viewModelScope.launch {
            try {
                pairStore.write(next)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Currency selection still works for this session if persistence fails.
            }
        }
        requestRate(next, forceRefresh = false)
    }

    private fun requestRate(pair: CurrencyPair, forceRefresh: Boolean) {
        val requestId = ++requestSequence
        rateJob?.cancel()
        rateJob = viewModelScope.launch {
            _uiState.update { current ->
                if (current.pair == pair) current.copy(isRateLoading = true, rateError = null) else current
            }
            try {
                val quote = rateRepository.getQuote(pair.from, pair.to, forceRefresh)
                if (requestId == requestSequence && _uiState.value.pair == pair) {
                    _uiState.update {
                        it.copy(rate = quote, isRateLoading = false, rateError = null)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RateUnavailableException) {
                if (requestId == requestSequence && _uiState.value.pair == pair) {
                    _uiState.update {
                        it.copy(
                            rate = null,
                            isRateLoading = false,
                            rateError = "Нет интернета и сохранённого курса для этой пары",
                        )
                    }
                }
            } catch (_: Exception) {
                if (requestId == requestSequence && _uiState.value.pair == pair) {
                    _uiState.update {
                        it.copy(
                            rate = null,
                            isRateLoading = false,
                            rateError = "Не удалось обновить курс. Попробуйте ещё раз",
                        )
                    }
                }
            }
        }
    }

    class Factory(
        private val rateRepository: ExchangeRateRepository,
        private val pairStore: CurrencyPairStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ScannerViewModel::class.java))
            return ScannerViewModel(rateRepository, pairStore) as T
        }
    }

    private companion object {
        const val DETECTION_STATE_INTERVAL_MILLIS = 150L
    }
}
