package com.example.data

data class LocationInfo(
    val displayLabel: String,
    val city: String,
    val region: String,
    val country: String,
    val currencyCode: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isGpsDetected: Boolean = false,
) {
    val promptDescription: String
        get() = buildString {
            val parts = listOf(city, region, country).filter { it.isNotBlank() }.distinct()
            append(if (parts.isNotEmpty()) parts.joinToString(", ") else displayLabel)
            append(" (mata uang: $currencyCode)")
            if (latitude != null && longitude != null) {
                append(" [koordinat: %.4f, %.4f]".format(latitude, longitude))
            }
        }
}

val DefaultLocation = LocationInfo(
    displayLabel = "Jakarta, Indonesia",
    city = "Jakarta",
    region = "DKI Jakarta",
    country = "Indonesia",
    currencyCode = "IDR",
    isGpsDetected = false,
)

val PresetLocations = listOf(
    LocationInfo("Jakarta, Indonesia", "Jakarta", "DKI Jakarta", "Indonesia", "IDR"),
    LocationInfo("Surabaya, Indonesia", "Surabaya", "Jawa Timur", "Indonesia", "IDR"),
    LocationInfo("Bandung, Indonesia", "Bandung", "Jawa Barat", "Indonesia", "IDR"),
    LocationInfo("Bali, Indonesia", "Denpasar", "Bali", "Indonesia", "IDR"),
    LocationInfo("Yogyakarta, Indonesia", "Yogyakarta", "DI Yogyakarta", "Indonesia", "IDR"),
    LocationInfo("Medan, Indonesia", "Medan", "Sumatera Utara", "Indonesia", "IDR"),
    LocationInfo("Makassar, Indonesia", "Makassar", "Sulawesi Selatan", "Indonesia", "IDR"),
    LocationInfo("Singapura", "Singapore", "Central", "Singapore", "SGD"),
    LocationInfo("Kuala Lumpur, Malaysia", "Kuala Lumpur", "Wilayah Persekutuan", "Malaysia", "MYR"),
    LocationInfo("Tokyo, Jepang", "Tokyo", "Kanto", "Japan", "JPY"),
    LocationInfo("Seoul, Korea Selatan", "Seoul", "Seoul", "South Korea", "KRW"),
    LocationInfo("New York, AS", "New York", "NY", "United States", "USD"),
    LocationInfo("London, Inggris", "London", "England", "United Kingdom", "GBP"),
)

val SupportedCurrencies = listOf("IDR", "USD", "SGD", "MYR", "JPY", "KRW", "EUR", "GBP", "AUD")

fun guessCurrencyForCountry(countryCode: String?, countryName: String?): String {
    return when (countryCode?.uppercase()) {
        "ID" -> "IDR"
        "SG" -> "SGD"
        "MY" -> "MYR"
        "JP" -> "JPY"
        "KR" -> "KRW"
        "US" -> "USD"
        "GB" -> "GBP"
        "AU" -> "AUD"
        "TH" -> "THB"
        "VN" -> "VND"
        "PH" -> "PHP"
        "DE", "FR", "IT", "ES", "NL" -> "EUR"
        else -> {
            val lower = countryName.orEmpty().lowercase()
            when {
                "indonesia" in lower -> "IDR"
                "singapor" in lower -> "SGD"
                "malaysia" in lower -> "MYR"
                "japan" in lower || "jepang" in lower -> "JPY"
                "korea" in lower -> "KRW"
                "united states" in lower || "amerika" in lower -> "USD"
                "united kingdom" in lower || "inggris" in lower -> "GBP"
                "australia" in lower -> "AUD"
                else -> "IDR"
            }
        }
    }
}
