package com.nazrul.nextrack.core.ui.components

import androidx.compose.ui.graphics.Color
import com.nazrul.nextrack.core.ui.theme.*

data class WalletBrand(
    val name: String,
    val displayName: String,
    val type: String,
    val color: Color,
)

val WalletBrands = listOf(
    WalletBrand("Bkash", "bKash", "Mobile Banking", Color(0xFFE2136E)),
    WalletBrand("Nagad", "Nagad", "Mobile Banking", Color(0xFFF7941D)),
    WalletBrand("Rocket", "Rocket", "Mobile Banking", Color(0xFF8C3494)),
    WalletBrand("Upay", "Upay", "Mobile Banking", Color(0xFF00ADEF)),
    WalletBrand("DBBL", "Dutch-Bangla Bank", "Bank", Color(0xFF005A31)),
    WalletBrand("Brac", "BRAC Bank", "Bank", Color(0xFF005CAB)),
    WalletBrand("City", "City Bank", "Bank", Color(0xFFED1C24)),
    WalletBrand("Cash", "Cash", "Physical", Success500),
    WalletBrand("Savings", "Savings", "Goal", Primary500),
    WalletBrand("Emergency", "Emergency Fund", "Goal", Warning500),
    WalletBrand("Business", "Business", "Business", Accent500)
)

fun detectWalletBrand(query: String): WalletBrand? {
    if (query.isBlank()) return null
    return WalletBrands.find { brand ->
        query.contains(brand.name, ignoreCase = true)
    }
}
