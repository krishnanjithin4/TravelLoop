package com.example.travelloop.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    // Main page title
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black, // 900
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
        color = TLNavy
    ),
    // Large section heading / Card route title
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black, // 900
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = TLNavy
    ),
    // Card/action title
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold, // 800
        fontSize = 16.sp,
        lineHeight = 21.sp,
        color = TLNavy
    ),
    // Body
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold, // 600-700
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TLPrimaryText
    ),
    // Metadata
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold, // 700-800
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TLMutedText
    ),
    // Uppercase section label
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black, // 900
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.sp,
        color = TLMutedText
    ),
    // Bottom navigation label
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold, // 700-800
        fontSize = 10.sp,
        lineHeight = 13.sp
    )
)
