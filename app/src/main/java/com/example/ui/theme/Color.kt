package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Editorial Field-Catalog Palette — Warm Bone Paper, Carbon Ink & Signal Vermilion
val BonePaper = Color(0xFFF5F2EB)
val CreamCard = Color(0xFFFFFFFF)
val SandLedger = Color(0xFFEBE5D8)
val SandLedgerDeep = Color(0xFFDFD8C8)

val HairlineInk = Color(0xFFD2CBBF)
val StrongInkRule = Color(0xFF1A1917)

val CarbonInk = Color(0xFF141413)
val SlateUmber = Color(0xFF57534A)
val MutedStone = Color(0xFF837D72)

// Dark Camera Deck (Rangefinder Hardware Feel)
val MatteShutterBlack = Color(0xFF111110)
val MatteShutterSurface = Color(0xFF1C1B19)
val MatteShutterHairline = Color(0xFF33312E)

// Restraint Accents
val SignalVermilion = Color(0xFFD9381E)
val SignalVermilionSoft = Color(0xFFF9E5E0)

val ArchivalForest = Color(0xFF1E5641)
val ArchivalForestSoft = Color(0xFFE2EDE7)

val OchreStamp = Color(0xFFB5651D)
val OchreStampSoft = Color(0xFFF7EBDD)

// Muted Mineral Pigments — Rarity Spectrum
val RarityCommon = Color(0xFF6B665D)
val RarityUncommon = Color(0xFF285B84)
val RarityRare = Color(0xFF6B3E87)
val RarityEpic = Color(0xFFB5651D)
val RarityExclusive = Color(0xFFB42318)

// Muted Mineral Pigments — Danger Spectrum
val DangerSafe = Color(0xFF1E5641)
val DangerCaution = Color(0xFFB5651D)
val DangerHigh = Color(0xFFC84B11)
val DangerExtreme = Color(0xFF9E1C1C)

val DangerTintPaper = Color(0xFFF8E5E3)
val CautionTintPaper = Color(0xFFF7ECDD)
val SafeTintPaper = Color(0xFFE3EFE8)

fun rarityColor(level: String): Color = when (level.trim().lowercase()) {
    "tidak umum", "uncommon" -> RarityUncommon
    "langka", "rare" -> RarityRare
    "sangat langka", "epic", "very rare" -> RarityEpic
    "eksklusif", "legendaris", "legendary", "exclusive" -> RarityExclusive
    else -> RarityCommon
}

fun dangerColor(level: String): Color = when (level.trim().lowercase()) {
    "aman", "safe" -> DangerSafe
    "perlu hati-hati", "hati-hati", "caution", "moderate", "sedang" -> DangerCaution
    "berbahaya", "dangerous", "high", "tinggi" -> DangerHigh
    "sangat berbahaya", "ekstrem", "extreme", "critical" -> DangerExtreme
    else -> DangerSafe
}
