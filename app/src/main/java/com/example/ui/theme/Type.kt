package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

val HindSiliguriFamily = FontFamily(Font(R.font.hind_siliguri, FontWeight.Normal))
val NotoSansBengaliFamily = FontFamily(Font(R.font.noto_sans_bengali, FontWeight.Normal))
val NotoSerifBengaliFamily = FontFamily(Font(R.font.noto_serif_bengali, FontWeight.Normal))
val AnekBanglaFamily = FontFamily(Font(R.font.anek_bangla, FontWeight.Normal))
val BalooDa2Family = FontFamily(Font(R.font.baloo_da_2, FontWeight.Normal))
val TiroBanglaFamily = FontFamily(Font(R.font.tiro_bangla, FontWeight.Normal))
val GaladaFamily = FontFamily(Font(R.font.galada, FontWeight.Normal))
val MuktaFamily = FontFamily(Font(R.font.mukta, FontWeight.Normal))
val AtmaFamily = FontFamily(Font(R.font.atma, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val PoppinsFamily = FontFamily(Font(R.font.poppins, FontWeight.Normal))
val MontserratFamily = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val OswaldFamily = FontFamily(Font(R.font.oswald, FontWeight.Normal))
val BebasNeueFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
val AntonFamily = FontFamily(Font(R.font.anton, FontWeight.Normal))
val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val LobsterFamily = FontFamily(Font(R.font.lobster, FontWeight.Normal))
val PacificoFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

data class FontAssetInfo(
    val name: String,
    val isBengali: Boolean,
    val resId: Int?,
    val composeFamily: FontFamily,
    val sampleBn: String = "অটোমেশন বাংলা — মোশন গ্রাফিক্স",
    val sampleEn: String = "Automation Bangla Studio"
)

object AppFontRegistry {
    val builtInFonts: List<FontAssetInfo> = listOf(
        FontAssetInfo("Hind Siliguri", true, R.font.hind_siliguri, HindSiliguriFamily),
        FontAssetInfo("Noto Sans Bengali", true, R.font.noto_sans_bengali, NotoSansBengaliFamily),
        FontAssetInfo("Noto Serif Bengali", true, R.font.noto_serif_bengali, NotoSerifBengaliFamily),
        FontAssetInfo("Anek Bangla", true, R.font.anek_bangla, AnekBanglaFamily),
        FontAssetInfo("Baloo Da 2", true, R.font.baloo_da_2, BalooDa2Family),
        FontAssetInfo("Tiro Bangla", true, R.font.tiro_bangla, TiroBanglaFamily),
        FontAssetInfo("Galada", true, R.font.galada, GaladaFamily),
        FontAssetInfo("Mukta", true, R.font.mukta, MuktaFamily),
        FontAssetInfo("Atma", true, R.font.atma, AtmaFamily),
        FontAssetInfo("Li Ador Noirrit", true, R.font.noto_sans_bengali, NotoSansBengaliFamily),
        FontAssetInfo("Inter", false, R.font.inter, InterFamily),
        FontAssetInfo("Poppins", false, R.font.poppins, PoppinsFamily),
        FontAssetInfo("Montserrat", false, R.font.montserrat, MontserratFamily),
        FontAssetInfo("Space Grotesk", false, R.font.space_grotesk, SpaceGroteskFamily),
        FontAssetInfo("Oswald", false, R.font.oswald, OswaldFamily),
        FontAssetInfo("Bebas Neue", false, R.font.bebas_neue, BebasNeueFamily),
        FontAssetInfo("Anton", false, R.font.anton, AntonFamily),
        FontAssetInfo("Playfair Display", false, R.font.playfair_display, PlayfairDisplayFamily),
        FontAssetInfo("Lobster", false, R.font.lobster, LobsterFamily),
        FontAssetInfo("Pacifico", false, R.font.pacifico, PacificoFamily),
        FontAssetInfo("JetBrains Mono", false, R.font.jetbrains_mono, JetBrainsMonoFamily)
    )

    private val typefaceCache = mutableMapOf<String, Typeface>()
    private val customTypefaces = mutableMapOf<String, Typeface>()

    fun registerCustomTypeface(name: String, typeface: Typeface) {
        customTypefaces[name.lowercase()] = typeface
    }

    fun getComposeFamily(fontName: String): FontFamily {
        return builtInFonts.firstOrNull { it.name.equals(fontName, ignoreCase = true) }?.composeFamily
            ?: HindSiliguriFamily
    }

    fun getTypeface(context: Context, fontName: String, weight: Int = 400): Typeface {
        val key = "${fontName.lowercase()}_$weight"
        typefaceCache[key]?.let { return it }

        customTypefaces[fontName.lowercase()]?.let { custom ->
            val styled = if (weight >= 600) Typeface.create(custom, Typeface.BOLD) else custom
            typefaceCache[key] = styled
            return styled
        }

        val info = builtInFonts.firstOrNull { it.name.equals(fontName, ignoreCase = true) }
            ?: builtInFonts.first()
        val base = try {
            info.resId?.let { ResourcesCompat.getFont(context, it) } ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        val styled = if (weight >= 600) Typeface.create(base, Typeface.BOLD) else base
        typefaceCache[key] = styled
        return styled
    }

    fun preloadAll(context: Context) {
        builtInFonts.forEach { info ->
            getTypeface(context, info.name, 400)
            getTypeface(context, info.name, 700)
        }
    }
}

val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 33.sp,
        color = EditorColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 30.sp,
        color = EditorColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = EditorColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = EditorColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        color = EditorColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = EditorColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = HindSiliguriFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = EditorColors.TextPrimary
    )
)
