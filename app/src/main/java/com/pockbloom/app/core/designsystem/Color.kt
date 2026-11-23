package com.pockbloom.app.core.designsystem

import androidx.compose.ui.graphics.Color

/** PockBloom brand palette (PockBloom_Product_Plan.md §6). */
object PockColors {
    val DeepPlum = Color(0xFF33204F)
    val BloomLilac = Color(0xFFA98BFA)
    val FreshMint = Color(0xFF65D9AF)
    val WarmCream = Color(0xFFFAF7F2)
    val Coral = Color(0xFFFF8F87)

    // Supporting tints derived from the palette, for surfaces and subtle backgrounds.
    val White = Color(0xFFFFFFFF)
    val LilacSoft = Color(0xFFEDE6FE)
    val MintSoft = Color(0xFFDDF6EC)
    val CoralSoft = Color(0xFFFFE6E3)
    val PlumMuted = Color(0xFF5E4D78) // secondary text on cream; contrast ≥ 7:1
    val Outline = Color(0xFFE4DDEF)
}
