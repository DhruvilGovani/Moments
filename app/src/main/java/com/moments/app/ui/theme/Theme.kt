package com.moments.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.moments.app.R

object MomentsPalette {
    val PaperBg = Color(0xFFF9F6F0)
    val PaperGlass = Color(0xC7F9F6F0)
    val PaperCard = Color(0xFFFFFFFF)
    val PaperInk = Color(0xFF1F2421)
    val PaperMuted = Color(0xFF5A635D)
    val Forest = Color(0xFF2D4739)
    val Moss = Color(0xFF5C7A67)
    val Terracotta = Color(0xFFC86D51)

    val NightBg = Color(0xFF141A17)
    val NightGlass = Color(0xCC141A17)
    val NightCard = Color(0xFF1C2520)
    val NightInk = Color(0xFFEDEAE2)
    val NightMuted = Color(0xFF9BA89F)
    val Sage = Color(0xFF7FA38B)
    val DeepMoss = Color(0xFF4E705B)
    val GoldLeaf = Color(0xFFD8B878)
}

private val GoogleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val CormorantFont = GoogleFont("Cormorant Garamond")
private val CaveatFont = GoogleFont("Caveat")
private val JakartaFont = GoogleFont("Plus Jakarta Sans")

val CormorantSerif = FontFamily(
    Font(googleFont = CormorantFont, fontProvider = GoogleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = CormorantFont, fontProvider = GoogleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = CormorantFont, fontProvider = GoogleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = CormorantFont, fontProvider = GoogleFontProvider, weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(googleFont = CormorantFont, fontProvider = GoogleFontProvider, weight = FontWeight.SemiBold, style = FontStyle.Italic)
)

val CaveatHand = FontFamily(
    Font(googleFont = CaveatFont, fontProvider = GoogleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = CaveatFont, fontProvider = GoogleFontProvider, weight = FontWeight.SemiBold)
)

val JakartaSans = FontFamily(
    Font(googleFont = JakartaFont, fontProvider = GoogleFontProvider, weight = FontWeight.Light),
    Font(googleFont = JakartaFont, fontProvider = GoogleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = JakartaFont, fontProvider = GoogleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = JakartaFont, fontProvider = GoogleFontProvider, weight = FontWeight.SemiBold)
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
        fontSize = 42.sp,
        lineHeight = 44.sp,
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
