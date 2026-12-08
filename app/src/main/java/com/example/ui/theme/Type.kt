package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

val InterFontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val MontserratFontFamily = FontFamily(Font(R.font.montserrat, FontWeight.Bold))
val BebasNeueFontFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
val AntonFontFamily = FontFamily(Font(R.font.anton, FontWeight.Normal))
val LuckiestGuyFontFamily = FontFamily(Font(R.font.luckiest_guy, FontWeight.Normal))
val BangersFontFamily = FontFamily(Font(R.font.bangers, FontWeight.Normal))
val OswaldFontFamily = FontFamily(Font(R.font.oswald, FontWeight.Bold))
val PoppinsFontFamily = FontFamily(Font(R.font.poppins, FontWeight.Bold))
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Medium))

enum class EditorFont(
    val displayName: String,
    val fontFamily: FontFamily,
    @FontRes val resId: Int,
) {
    INTER("Inter", InterFontFamily, R.font.inter),
    MONTSERRAT("Montserrat", MontserratFontFamily, R.font.montserrat),
    BEBAS_NEUE("Bebas Neue", BebasNeueFontFamily, R.font.bebas_neue),
    ANTON("Anton", AntonFontFamily, R.font.anton),
    LUCKIEST_GUY("Luckiest Guy", LuckiestGuyFontFamily, R.font.luckiest_guy),
    BANGERS("Bangers", BangersFontFamily, R.font.bangers),
    OSWALD("Oswald", OswaldFontFamily, R.font.oswald),
    POPPINS("Poppins", PoppinsFontFamily, R.font.poppins),
    JETBRAINS_MONO("JetBrains Mono", JetBrainsMonoFontFamily, R.font.jetbrains_mono);

    fun loadTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT_BOLD
    }

    companion object {
        fun fromName(name: String): EditorFont {
            return entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: MONTSERRAT
        }
    }
}

val Typography = Typography(
    titleLarge = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
    ),
)
