package com.moments.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.moments.app.R

object MomentsPalette {
    val PaperBg = Color(0xFFF9F6F0)
    val PaperMica = Color(0xBDF7F4EC)
    val PaperMicaFallback = Color(0xDCF7F4EC)
    val PaperMicaTopBorder = Color(0xD9FFFFFF)
    val PaperMicaBottomBorder = Color(0x14000000)
    val PaperCard = Color(0xFFFFFFFF)
    val PaperInk = Color(0xFF1F2421)
    val PaperMuted = Color(0xFF5A635D)
    val Forest = Color(0xFF2D4739)
    val Moss = Color(0xFF5C7A67)
    val Terracotta = Color(0xFFC86D51)

    val NightBg = Color(0xFF141A17)
    val NightMica = Color(0xB81E2722)
    val NightMicaFallback = Color(0xD41B231E)
    val NightMicaTopBorder = Color(0x3DFFFFFF)
    val NightMicaBottomBorder = Color(0x0DFFFFFF)
    val NightCard = Color(0xFF1C2520)
    val NightInk = Color(0xFFEDEAE2)
    val NightMuted = Color(0xFF9BA89F)
    val Sage = Color(0xFF7FA38B)
    val DeepMoss = Color(0xFF4E705B)
    val GoldLeaf = Color(0xFFD8B878)
}

@OptIn(ExperimentalTextApi::class)
val CormorantSerif = FontFamily(
    Font(
        resId = R.font.cormorant_garamond,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.cormorant_garamond,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.cormorant_garamond,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.cormorant_garamond_italic,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.cormorant_garamond_italic,
        weight = FontWeight.SemiBold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

@OptIn(ExperimentalTextApi::class)
val CaveatHand = FontFamily(
    Font(
        resId = R.font.caveat,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.caveat,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

@OptIn(ExperimentalTextApi::class)
val JakartaSans = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Light,
        variationSettings = FontVariation.Settings(FontVariation.weight(300))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

private val LightColors = lightColorScheme(
    primary = MomentsPalette.Forest,
    onPrimary = MomentsPalette.PaperBg,
    secondary = MomentsPalette.Moss,
    tertiary = MomentsPalette.Terracotta,
    background = MomentsPalette.PaperBg,
    onBackground = MomentsPalette.PaperInk,
    surface = MomentsPalette.PaperCard,
    onSurface = MomentsPalette.PaperInk,
    surfaceVariant = Color(0xFFEEE9DF),
    onSurfaceVariant = MomentsPalette.PaperMuted
)

private val DarkColors = darkColorScheme(
    primary = MomentsPalette.GoldLeaf,
    onPrimary = MomentsPalette.NightBg,
    secondary = MomentsPalette.Sage,
    tertiary = MomentsPalette.GoldLeaf,
    background = MomentsPalette.NightBg,
    onBackground = MomentsPalette.NightInk,
    surface = MomentsPalette.NightCard,
    onSurface = MomentsPalette.NightInk,
    surfaceVariant = Color(0xFF232E28),
    onSurfaceVariant = MomentsPalette.NightMuted
)

private val MomentsTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = CormorantSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = CormorantSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 31.sp
    ),
    titleMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.6.sp
    )
)

@Composable
fun MomentsTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MomentsTypography,
        content = content
    )
}
