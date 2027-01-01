package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val estimatedPrice: String,
    val marketPriceRange: String,
    val currency: String,
    val priceNote: String,
    val rarityLevel: String,
    val rarityScore: Int,
    val rarityReason: String,
    val dangerLevel: String,
    val dangerScore: Int,
    val dangerReason: String,
    val safetyTip: String,
    val functionSummary: String,
    val keyFactsJoined: String,
    val confidencePercent: Int,
    val locationLabel: String,
    val imagePath: String,
    val scannedAt: Long = System.currentTimeMillis(),
    val isEnhanced: Boolean = false,
) {
    val keyFacts: List<String>
        get() = keyFactsJoined
            .split(FACT_DELIMITER)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    val isRareOrAbove: Boolean
        get() = rarityScore >= 55 || rarityLevel.lowercase() in setOf(
            "langka", "sangat langka", "eksklusif", "rare", "epic", "exclusive", "legendaris"
        )

    val isCautionOrAbove: Boolean
        get() = dangerScore >= 35 || dangerLevel.lowercase() !in setOf("aman", "safe")

    companion object {
        const val FACT_DELIMITER = "|||"
    }
}
