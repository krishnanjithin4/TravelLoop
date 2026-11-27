package com.example.travelloop.ui.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.travelloop.domain.model.Country
import com.example.travelloop.domain.model.CountryRegistry
import java.util.Locale

object CountryManager {
    private const val PREFS_NAME = "travelloop_prefs"
    private const val KEY_COUNTRY_CODE = "selected_country_code"

    var activeCountry by mutableStateOf(CountryRegistry.oman)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val code = prefs.getString(KEY_COUNTRY_CODE, "OM") ?: "OM"
        activeCountry = CountryRegistry.findByCode(code)
    }

    fun setCountry(context: Context, country: Country) {
        activeCountry = country
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_COUNTRY_CODE, country.code).apply()
    }

    fun formatAmount(amount: Double?, overrideCurrency: String? = null): String {
        if (amount == null || amount <= 0.0) return "Free"

        val country = if (overrideCurrency != null) {
            CountryRegistry.supportedCountries.firstOrNull { it.currencyCode.equals(overrideCurrency, ignoreCase = true) } ?: activeCountry
        } else {
            activeCountry
        }

        val pattern = "%.${country.decimals}f"
        val formattedNumber = String.format(Locale.getDefault(), pattern, amount)
        return "${country.currencyCode} $formattedNumber"
    }
}
