package ru.pricelens

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import ru.pricelens.presentation.ScannerScreen
import ru.pricelens.presentation.ScannerViewModel
import ru.pricelens.ui.theme.PriceLensTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ScannerViewModel by viewModels {
        val app = application as PriceLensApplication
        ScannerViewModel.Factory(
            rateRepository = app.container.exchangeRateRepository,
            pairStore = app.container.currencyPairStore,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }

        setContent {
            PriceLensTheme {
                ScannerScreen(viewModel = viewModel)
            }
        }
    }
}
