package ru.pricelens.domain.repository

import ru.pricelens.domain.model.CurrencyPair

interface CurrencyPairStore {
    suspend fun read(): CurrencyPair
    suspend fun write(pair: CurrencyPair)
}
