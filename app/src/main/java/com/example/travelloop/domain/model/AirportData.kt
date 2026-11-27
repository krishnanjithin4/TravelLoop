package com.example.travelloop.domain.model

data class CountryAirports(
    val countryName: String,
    val countryCode: String,
    val airports: List<AirportInfo>
)

data class AirportInfo(
    val name: String,
    val code: String,
    val latitude: Double,
    val longitude: Double,
    val terminals: List<String>
)

object AirportRegistry {
    val supportedCountries = listOf(
        CountryAirports(
            countryName = "Oman",
            countryCode = "OM",
            airports = listOf(
                AirportInfo("Muscat International Airport", "MCT", 23.5933, 58.2844, listOf("Main Terminal", "Departures T1", "Arrivals T1")),
                AirportInfo("Salalah International Airport", "SLL", 17.0386, 54.0914, listOf("Main Terminal")),
                AirportInfo("Sohar Airport", "OHS", 24.3828, 56.6322, listOf("Main Terminal")),
                AirportInfo("Duqm Airport", "DQM", 19.5083, 57.6331, listOf("Main Terminal"))
            )
        ),
        CountryAirports(
            countryName = "United Arab Emirates",
            countryCode = "AE",
            airports = listOf(
                AirportInfo("Dubai International Airport", "DXB", 25.2532, 55.3657, listOf("Terminal 1", "Terminal 2", "Terminal 3", "Concourse A", "Concourse B", "Concourse C")),
                AirportInfo("Zayed International Airport (Abu Dhabi)", "AUH", 24.4330, 54.6511, listOf("Terminal A", "Terminal 1", "Terminal 3")),
                AirportInfo("Sharjah International Airport", "SHJ", 25.3286, 55.5172, listOf("Main Terminal")),
                AirportInfo("Al Maktoum International Airport", "DWC", 24.8961, 55.1614, listOf("Passenger Terminal"))
            )
        ),
        CountryAirports(
            countryName = "Saudi Arabia",
            countryCode = "SA",
            airports = listOf(
                AirportInfo("King Abdulaziz Int'l Airport (Jeddah)", "JED", 21.6796, 39.1565, listOf("Terminal 1", "North Terminal", "Hajj Terminal")),
                AirportInfo("King Khalid Int'l Airport (Riyadh)", "RUH", 24.9576, 46.6988, listOf("Terminal 1", "Terminal 2", "Terminal 3", "Terminal 4", "Terminal 5")),
                AirportInfo("King Fahd Int'l Airport (Dammam)", "DMM", 26.4712, 49.7979, listOf("Main Terminal")),
                AirportInfo("Prince Mohammad bin Abdulaziz Int'l (Medina)", "MED", 24.5534, 39.7051, listOf("Main Terminal"))
            )
        ),
        CountryAirports(
            countryName = "Qatar",
            countryCode = "QA",
            airports = listOf(
                AirportInfo("Hamad International Airport (Doha)", "DOH", 25.2731, 51.6081, listOf("Terminal 1", "Concourse A", "Concourse B", "Concourse C", "Concourse D", "Concourse E"))
            )
        ),
        CountryAirports(
            countryName = "Kuwait",
            countryCode = "KW",
            airports = listOf(
                AirportInfo("Kuwait International Airport", "KWI", 29.2261, 47.9801, listOf("Terminal 1", "Terminal 2", "Terminal 4 (Kuwait Airways)", "Terminal 5 (Jazeera)"))
            )
        ),
        CountryAirports(
            countryName = "Bahrain",
            countryCode = "BH",
            airports = listOf(
                AirportInfo("Bahrain International Airport", "BAH", 26.2708, 50.6336, listOf("Main Terminal"))
            )
        ),
        CountryAirports(
            countryName = "India",
            countryCode = "IN",
            airports = listOf(
                AirportInfo("Indira Gandhi Int'l Airport (Delhi)", "DEL", 28.5562, 77.1000, listOf("Terminal 1", "Terminal 2", "Terminal 3")),
                AirportInfo("Chhatrapati Shivaji Maharaj Int'l (Mumbai)", "BOM", 19.0896, 72.8656, listOf("Terminal 1 (Domestic)", "Terminal 2 (Int'l/Domestic)")),
                AirportInfo("Kempegowda Int'l Airport (Bengaluru)", "BLR", 13.1986, 77.7066, listOf("Terminal 1", "Terminal 2")),
                AirportInfo("Cochin International Airport", "COK", 10.1520, 76.4019, listOf("Terminal 1 (Domestic)", "Terminal 2", "Terminal 3 (International)")),
                AirportInfo("Calicut International Airport (Karipur)", "CCJ", 11.1368, 75.9553, listOf("Domestic Terminal", "International Terminal")),
                AirportInfo("Trivandrum International Airport", "TRV", 8.4821, 76.9200, listOf("Terminal 1 (Domestic)", "Terminal 2 (International)")),
                AirportInfo("Chennai International Airport", "MAA", 12.9941, 80.1709, listOf("T1 Domestic", "T2 International", "T4 Domestic")),
                AirportInfo("Rajiv Gandhi Int'l Airport (Hyderabad)", "HYD", 17.2403, 78.4294, listOf("Main Terminal"))
            )
        )
    )

    fun getAirportsForCountryCode(code: String): List<AirportInfo> {
        val country = supportedCountries.firstOrNull { it.countryCode.equals(code, ignoreCase = true) }
        return country?.airports ?: supportedCountries.first().airports
    }
}
