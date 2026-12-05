package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal),
    Font(R.font.cinzel, FontWeight.Medium),
    Font(R.font.cinzel, FontWeight.SemiBold),
    Font(R.font.cinzel, FontWeight.Bold),
)

val JakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val DevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold),
)

fun buildSaddamTypography(
    isHindi: Boolean = false,
    fontScale: Float = 1.0f,
): Typography {
    val safeScale = fontScale.coerceIn(0.85f, 1.25f)
    val bodyFamily = if (isHindi) DevanagariFontFamily else JakartaFontFamily
    val titleFamily = if (isHindi) DevanagariFontFamily else CinzelFontFamily

    return Typography(
        displayLarge = TextStyle(
            fontFamily = CinzelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * safeScale).sp,
            lineHeight = (44f * safeScale).sp,
            letterSpacing = 2.sp,
        ),
        displayMedium = TextStyle(
            fontFamily = CinzelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * safeScale).sp,
            lineHeight = (36f * safeScale).sp,
            letterSpacing = 1.5.sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = titleFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * safeScale).sp,
            lineHeight = (32f * safeScale).sp,
            letterSpacing = if (isHindi) 0.sp else 0.6.sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = titleFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * safeScale).sp,
            lineHeight = (28f * safeScale).sp,
            letterSpacing = if (isHindi) 0.sp else 0.4.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = titleFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * safeScale).sp,
            lineHeight = (26f * safeScale).sp,
            letterSpacing = if (isHindi) 0.sp else 0.3.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * safeScale).sp,
            lineHeight = (25f * safeScale).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * safeScale).sp,
            lineHeight = (22f * safeScale).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * safeScale).sp,
            lineHeight = (20f * safeScale).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * safeScale).sp,
            lineHeight = (23f * safeScale).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * safeScale).sp,
            lineHeight = (21f * safeScale).sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * safeScale).sp,
            lineHeight = (18f * safeScale).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * safeScale).sp,
            lineHeight = (20f * safeScale).sp,
            letterSpacing = 0.2.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * safeScale).sp,
            lineHeight = (16f * safeScale).sp,
            letterSpacing = 0.3.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * safeScale).sp,
            lineHeight = (14f * safeScale).sp,
            letterSpacing = 0.4.sp,
        ),
    )
}

val Typography = buildSaddamTypography(isHindi = false)
