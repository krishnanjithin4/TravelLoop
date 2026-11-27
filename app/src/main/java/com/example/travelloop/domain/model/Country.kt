package com.example.travelloop.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Country(
    val code: String,
    val name: String,
    val currencyCode: String,
    val currencySymbol: String,
    val decimals: Int,
    val flagEmoji: String,
    val timezone: String
)

object CountryRegistry {
    val oman = Country(
        code = "OM",
        name = "Oman",
        currencyCode = "OMR",
        currencySymbol = "OMR",
        decimals = 3,
        flagEmoji = "🇴🇲",
        timezone = "Asia/Muscat"
    )

    val uae = Country(
        code = "AE",
        name = "United Arab Emirates",
        currencyCode = "AED",
        currencySymbol = "AED",
        decimals = 2,
        flagEmoji = "🇦🇪",
        timezone = "Asia/Dubai"
    )

    val saudi = Country(
        code = "SA",
        name = "Saudi Arabia",
        currencyCode = "SAR",
        currencySymbol = "SAR",
        decimals = 2,
        flagEmoji = "🇸🇦",
        timezone = "Asia/Riyadh"
    )

    val qatar = Country(
        code = "QA",
        name = "Qatar",
        currencyCode = "QAR",
        currencySymbol = "QAR",
        decimals = 2,
        flagEmoji = "🇶🇦",
        timezone = "Asia/Qatar"
    )

    val kuwait = Country(
        code = "KW",
        name = "Kuwait",
        currencyCode = "KWD",
        currencySymbol = "KWD",
        decimals = 3,
        flagEmoji = "🇰🇼",
        timezone = "Asia/Kuwait"
    )

    val bahrain = Country(
        code = "BH",
        name = "Bahrain",
        currencyCode = "BHD",
        currencySymbol = "BHD",
        decimals = 3,
        flagEmoji = "🇧🇭",
        timezone = "Asia/Bahrain"
    )

    val india = Country(
        code = "IN",
        name = "India",
        currencyCode = "INR",
        currencySymbol = "₹",
        decimals = 2,
        flagEmoji = "🇮🇳",
        timezone = "Asia/Kolkata"
    )

    val supportedCountries = listOf(oman, uae, saudi, qatar, kuwait, bahrain, india)

    fun findByCode(code: String?): Country {
        return supportedCountries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: oman
    }

    fun findByName(name: String?): Country {
        return supportedCountries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: oman
    }
}
