package ai.m3ecanvas.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import ai.m3ecanvas.R

/** The bundled typefaces as Compose families. Nothing is fetched: the files sit in res/font. */
object BundledFamilies {

    private fun regular(id: Int) = Font(id, FontWeight.Normal, FontStyle.Normal)
    private fun bold(id: Int) = Font(id, FontWeight.Bold, FontStyle.Normal)
    private fun italic(id: Int) = Font(id, FontWeight.Normal, FontStyle.Italic)

    private fun weighted(id: Int, weight: FontWeight, style: FontStyle = FontStyle.Normal) = Font(id, weight, style)

    val WorkSans = FontFamily(
        regular(R.font.work_sans_regular), bold(R.font.work_sans_bold), italic(R.font.work_sans_italic),
    )
    val Lora = FontFamily(
        regular(R.font.lora_regular), bold(R.font.lora_bold), italic(R.font.lora_italic),
    )
    val CrimsonPro = FontFamily(
        regular(R.font.crimson_pro_regular), bold(R.font.crimson_pro_bold), italic(R.font.crimson_pro_italic),
    )
    val Bricolage = FontFamily(regular(R.font.bricolage_regular), bold(R.font.bricolage_bold))
    val JetBrainsMono = FontFamily(regular(R.font.jetbrains_mono_regular), bold(R.font.jetbrains_mono_bold))
    val RedHatMono = FontFamily(regular(R.font.red_hat_mono_regular), bold(R.font.red_hat_mono_bold))
    val BigShoulders = FontFamily(regular(R.font.big_shoulders_regular), bold(R.font.big_shoulders_bold))
    val PlexSerif = FontFamily(
        regular(R.font.plex_serif_regular), bold(R.font.plex_serif_bold), italic(R.font.plex_serif_italic),
    )
    val DMMono = FontFamily(regular(R.font.dm_mono_regular))

    val GeistMono = FontFamily(regular(R.font.geist_mono_regular), weighted(R.font.geist_mono_bold, FontWeight.Bold))

    val PlexMono = FontFamily(regular(R.font.plex_mono_regular), weighted(R.font.plex_mono_bold, FontWeight.Bold))

    val InstrumentSans = FontFamily(regular(R.font.instrument_sans_regular), weighted(R.font.instrument_sans_bold, FontWeight.Bold), italic(R.font.instrument_sans_italic))

    val Outfit = FontFamily(regular(R.font.outfit_regular), weighted(R.font.outfit_bold, FontWeight.Bold))

    val Jura = FontFamily(weighted(R.font.jura_light, FontWeight.Light), weighted(R.font.jura_medium, FontWeight.Medium))

    val Gloock = FontFamily(regular(R.font.gloock_regular))

    val YoungSerif = FontFamily(regular(R.font.young_serif_regular))

    val LibreBaskerville = FontFamily(regular(R.font.libre_baskerville_regular))

    val Italiana = FontFamily(regular(R.font.italiana_regular))

    val PoiretOne = FontFamily(regular(R.font.poiret_one_regular))

    val SmoochSans = FontFamily(weighted(R.font.smooch_sans_medium, FontWeight.Medium))

    val Tektur = FontFamily(regular(R.font.tektur_regular), weighted(R.font.tektur_medium, FontWeight.Medium))
}
