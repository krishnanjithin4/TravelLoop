package com.example.travelloop.ui.util

object ContributionCalculator {
    /**
     * Estimates contribution based on distance and standard rates.
     * Never call it a "fare".
     */
    fun calculateSuggestedContribution(
        distanceKm: Double,
        vehicleType: String = "Sedan",
        fuelPricePerLitre: Double = 0.24 // OMR example
    ): Double {
        val baseRate = 0.05 // Base rate per KM
        val fuelEfficiency = when (vehicleType) {
            "SUV" -> 10.0 // km/l
            "Truck" -> 8.0
            else -> 14.0 // Sedan/Standard
        }
        
        val fuelCost = (distanceKm / fuelEfficiency) * fuelPricePerLitre
        val operationalCost = distanceKm * baseRate
        
        return (fuelCost + operationalCost).coerceAtLeast(0.5) // Min 500 baisa
    }
}
