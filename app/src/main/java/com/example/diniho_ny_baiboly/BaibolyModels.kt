package com.example.diniho_ny_baiboly

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Ity no nampiasaina mba handraisana ny boky rehetra (tsy niova)
@Serializable
data class Baiboly(
    val boky: List<Boky>
)

// Tsy niova ity
@Serializable
data class Boky(
    @SerialName("anaran_ny_boky")
    val anaranNyBoky: String,
    val toko: List<Toko>
)

// Tsy niova ity
@Serializable
data class Toko(
    @SerialName("laharan_ny_toko")
    val laharanNyToko: Int,
    val andininy: List<Andininy>
)

// --- Fiverenana amin'ny STABLE ---
// Miverina ho String tokana ny famakafakana
@Serializable
data class Andininy(
    val laharana: Int,
    val teny: String,
    val famakafakana: String
)