package ai.m3ecanvas.core

/**
 * The typefaces the app carries inside the APK instead of asking the platform for a generic family.
 * All twenty-one are open-licensed (SIL OFL / Apache); their licence files ship under `assets/licenses`.
 */
object BundledFonts {

    private val files = mapOf(
        FontKey.WorkSans to listOf("work_sans_regular", "work_sans_bold", "work_sans_italic"),
        FontKey.Lora to listOf("lora_regular", "lora_bold", "lora_italic"),
        FontKey.CrimsonPro to listOf("crimson_pro_regular", "crimson_pro_bold", "crimson_pro_italic"),
        FontKey.Bricolage to listOf("bricolage_regular", "bricolage_bold"),
        FontKey.JetBrainsMono to listOf("jetbrains_mono_regular", "jetbrains_mono_bold"),
        FontKey.RedHatMono to listOf("red_hat_mono_regular", "red_hat_mono_bold"),
        FontKey.BigShoulders to listOf("big_shoulders_regular", "big_shoulders_bold"),
        FontKey.PlexSerif to listOf("plex_serif_regular", "plex_serif_bold", "plex_serif_italic"),
        FontKey.DMMono to listOf("dm_mono_regular"),
        FontKey.GeistMono to listOf("geist_mono_regular", "geist_mono_bold"),
        FontKey.PlexMono to listOf("plex_mono_regular", "plex_mono_bold"),
        FontKey.InstrumentSans to listOf("instrument_sans_regular", "instrument_sans_bold", "instrument_sans_italic"),
        FontKey.Outfit to listOf("outfit_regular", "outfit_bold"),
        FontKey.Jura to listOf("jura_light", "jura_medium"),
        FontKey.Gloock to listOf("gloock_regular"),
        FontKey.YoungSerif to listOf("young_serif_regular"),
        FontKey.LibreBaskerville to listOf("libre_baskerville_regular"),
        FontKey.Italiana to listOf("italiana_regular"),
        FontKey.PoiretOne to listOf("poiret_one_regular"),
        FontKey.SmoochSans to listOf("smooch_sans_medium"),
        FontKey.Tektur to listOf("tektur_regular", "tektur_medium"),
    )

    /** the file names under res/font for a bundled family, or empty for a family the platform owns */
    fun resNamesOf(key: FontKey): List<String> = files[key].orEmpty()

    fun isBundled(key: FontKey): Boolean = key in files

    val bundledKeys: List<FontKey> get() = files.keys.toList()

    fun labelOf(key: FontKey): String = when (key) {
        FontKey.Roboto -> "Roboto"
        FontKey.RobotoFlex -> "Roboto Flex"
        FontKey.RobotoSerif -> "Roboto Serif"
        FontKey.System -> "System"
        FontKey.WorkSans -> "Work Sans"
        FontKey.Lora -> "Lora"
        FontKey.CrimsonPro -> "Crimson Pro"
        FontKey.Bricolage -> "Bricolage"
        FontKey.JetBrainsMono -> "JetBrains Mono"
        FontKey.RedHatMono -> "Red Hat Mono"
        FontKey.BigShoulders -> "Big Shoulders"
        FontKey.PlexSerif -> "IBM Plex Serif"
        FontKey.DMMono -> "DM Mono"
        FontKey.GeistMono -> "Geist Mono"
        FontKey.PlexMono -> "IBM Plex Mono"
        FontKey.InstrumentSans -> "Instrument Sans"
        FontKey.Outfit -> "Outfit"
        FontKey.Jura -> "Jura"
        FontKey.Gloock -> "Gloock"
        FontKey.YoungSerif -> "Young Serif"
        FontKey.LibreBaskerville -> "Libre Baskerville"
        FontKey.Italiana -> "Italiana"
        FontKey.PoiretOne -> "Poiret One"
        FontKey.SmoochSans -> "Smooch Sans"
        FontKey.Tektur -> "Tektur"
    }
}
