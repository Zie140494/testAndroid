package ru.pricelens.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

private val Context.priceLensDataStore by preferencesDataStore(name = "price_lens")

/** Single Preferences DataStore shared by cached rates and the selected currency pair. */
class AppDataStore(context: Context) {
    val preferences: DataStore<Preferences> = context.applicationContext.priceLensDataStore
}
