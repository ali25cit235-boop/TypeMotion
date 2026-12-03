package com.typemotion.app.ui.fonts

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import java.util.concurrent.ConcurrentHashMap

/**
 * TypeMotion font registry — every font bundled offline in the APK.
 *
 * Source: bundled Google Fonts (SIL Open Font License 1.1),
 * copied unmodified into `app/src/main/assets/fonts/`. One font = one
 * [AppFont] entry below — adding a font later means adding one list entry
 * (and the .ttf file); no per-font code paths exist anywhere in this file.
 * Script coverage was verified from each file's own cmap table, not guessed.
 *
 * Standalone: loads fonts directly with [Typeface.createFromAsset] and its
 * own per-path cache. It does NOT depend on ui/theme (Part 1, parked).
 */

enum class FontCategory { MAIN, CAPTION, LANGUAGE }

/** Scripts a font file actually covers (verified from its cmap table). */
enum class FontScript {
    LATIN, ARABIC_URDU, DEVANAGARI, BENGALI, GUJARATI, GURMUKHI, KANNADA,
    MALAYALAM, ORIYA, TAMIL, TELUGU, ARMENIAN, ETHIOPIC
}

/** One bundled font. [assetPath] is relative to the APK `assets/` folder. */
data class AppFont(
    /** Stable id, e.g. "bebasneue-regular". */
    val id: String,
    /** Name shown in the picker, e.g. "Bebas Neue" or "Poppins Black". */
    val displayName: String,
    /** e.g. "fonts/BebasNeue-Regular.ttf". */
    val assetPath: String,
    val category: FontCategory,
    /** Scripts this file really covers (from its cmap). LATIN is always present. */
    val scripts: Set<FontScript>,
    /** OS/2 usWeightClass from the file (400 = Regular, 700 = Bold, 900 = Black). */
    val weight: Int,
    /** True for variable fonts (Baloo 2, Inter, Montserrat, League Spartan,
     *  Playfair Display Italic). Loaded at their default instance. */
    val isVariable: Boolean
)

/** Sample text for live font previews in the picker. */
const val FONT_PREVIEW_SAMPLE_LATIN = "TypeMotion AaBb 123"
/** Urdu sample, used when the font covers [FontScript.ARABIC_URDU]. */
const val FONT_PREVIEW_SAMPLE_URDU = "ٹائپ موشن"

object FontRegistry {

    /**
     * The full bundled set. DATA-DRIVEN: to add a font, copy its .ttf into
     * `assets/fonts/` (or `caption/` / `lang/`) and add ONE [AppFont] entry here.
     * [allFonts], [fontsByCategory], [fontsByScript] and [searchFonts] all read
     * this list, so they work for future entries with no code changes.
     */
    val fonts: List<AppFont> = listOf(
        AppFont("abrilfatface-regular", "Abril Fatface", "fonts/AbrilFatface-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("amaticsc-bold", "Amatic SC Bold", "fonts/AmaticSC-Bold.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 700, false),
        AppFont("amaticsc-regular", "Amatic SC", "fonts/AmaticSC-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("amita-bold", "Amita Bold", "fonts/Amita-Bold.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 700, false),
        AppFont("amita-regular", "Amita", "fonts/Amita-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("anton-regular", "Anton", "fonts/Anton-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("baloobhai2-regular", "Baloo Bhai 2", "fonts/BalooBhai2-Regular.ttf", FontCategory.MAIN, setOf(FontScript.GUJARATI, FontScript.LATIN), 400, false),
        AppFont("bebasneue-regular", "Bebas Neue", "fonts/BebasNeue-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("cherryswash-bold", "Cherry Swash Bold", "fonts/CherrySwash-Bold.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 700, false),
        AppFont("cinzel-regular", "Cinzel", "fonts/Cinzel-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("cormorantgaramond-light", "Cormorant Garamond Light", "fonts/CormorantGaramond-Light.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 300, false),
        AppFont("cormorantgaramond-semibolditalic", "Cormorant Garamond SemiBold Italic", "fonts/CormorantGaramond-SemiBoldItalic.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 600, false),
        AppFont("fasterone-regular", "Faster One", "fonts/FasterOne-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("greatvibes-regular", "Great Vibes", "fonts/GreatVibes-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("hind-regular", "Hind", "fonts/Hind-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("kalam-regular", "Kalam", "fonts/Kalam-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("kaushanscript-regular", "Kaushan Script", "fonts/KaushanScript-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("khand-bold", "Khand Bold", "fonts/Khand-Bold.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 700, false),
        AppFont("lobster-regular", "Lobster", "fonts/Lobster-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("montserrat-regular", "Montserrat", "fonts/Montserrat-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("mukta-regular", "Mukta", "fonts/Mukta-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("notoserifdevanagari-regular", "Noto Serif Devanagari", "fonts/NotoSerifDevanagari-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("playfairdisplay-regular", "Playfair Display", "fonts/PlayfairDisplay-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("poppins-black", "Poppins Black", "fonts/Poppins-Black.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 900, false),
        AppFont("poppins-bold", "Poppins Bold", "fonts/Poppins-Bold.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 700, false),
        AppFont("poppins-extrabold", "Poppins ExtraBold", "fonts/Poppins-ExtraBold.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 800, false),
        AppFont("poppins-regular", "Poppins", "fonts/Poppins-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("ranga-bold", "Ranga Bold", "fonts/Ranga-Bold.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 700, false),
        AppFont("ranga-regular", "Ranga", "fonts/Ranga-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("roadrage-regular", "Road Rage", "fonts/RoadRage-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("rozhaone-regular", "Rozha One", "fonts/RozhaOne-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("sarpanch-regular", "Sarpanch", "fonts/Sarpanch-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("sumana-bold", "Sumana Bold", "fonts/Sumana-Bold.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 700, false),
        AppFont("sumana-regular", "Sumana", "fonts/Sumana-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("teko-regular", "Teko", "fonts/Teko-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("tillana-regular", "Tillana", "fonts/Tillana-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("tradewinds-regular", "Trade Winds", "fonts/TradeWinds-Regular.ttf", FontCategory.MAIN, setOf(FontScript.LATIN), 400, false),
        AppFont("vesperlibre-regular", "Vesper Libre", "fonts/VesperLibre-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("yatraone-regular", "Yatra One", "fonts/YatraOne-Regular.ttf", FontCategory.MAIN, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, false),
        AppFont("archivosemiexpanded-black", "Archivo SemiExpanded Black", "fonts/caption/ArchivoSemiExpanded-Black.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 900, false),
        AppFont("baloo2-variable", "Baloo 2 Variable", "fonts/caption/Baloo2-Variable.ttf", FontCategory.CAPTION, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 400, true),
        AppFont("bangers-regular", "Bangers", "fonts/caption/Bangers-Regular.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 400, false),
        AppFont("indieflower-regular", "Indie Flower", "fonts/caption/IndieFlower-Regular.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 400, false),
        AppFont("inter-variable", "Inter Variable", "fonts/caption/Inter-Variable.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 400, true),
        AppFont("kalam-light", "Kalam Light", "fonts/caption/Kalam-Light.ttf", FontCategory.CAPTION, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 300, false),
        AppFont("leaguespartan-variable", "League Spartan Thin Variable", "fonts/caption/LeagueSpartan-Variable.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 100, true),
        AppFont("marckscript-regular", "Marck Script", "fonts/caption/MarckScript-Regular.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 400, false),
        AppFont("montserrat-variable", "Montserrat Thin Variable", "fonts/caption/Montserrat-Variable.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 100, true),
        AppFont("mukta-extrabold", "Mukta ExtraBold", "fonts/caption/Mukta-ExtraBold.ttf", FontCategory.CAPTION, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 800, false),
        AppFont("playfairdisplay-italic-variable", "Playfair Display Italic Variable", "fonts/caption/PlayfairDisplay-Italic-Variable.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 400, true),
        AppFont("poppins-semibold", "Poppins SemiBold", "fonts/caption/Poppins-SemiBold.ttf", FontCategory.CAPTION, setOf(FontScript.DEVANAGARI, FontScript.LATIN), 600, false),
        AppFont("quicksand-bold", "Quicksand Bold", "fonts/caption/Quicksand-Bold.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 700, false),
        AppFont("spacemono-bold", "Space Mono Bold", "fonts/caption/SpaceMono-Bold.ttf", FontCategory.CAPTION, setOf(FontScript.LATIN), 700, false),
        AppFont("abyssinicasil-regular", "Abyssinica SIL", "fonts/lang/AbyssinicaSIL-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ETHIOPIC, FontScript.LATIN), 400, false),
        AppFont("akayakanadaka-regular", "Akaya Kanadaka", "fonts/lang/AkayaKanadaka-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.KANNADA, FontScript.LATIN), 400, false),
        AppFont("alkatra-regular", "Alkatra", "fonts/lang/Alkatra-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ORIYA, FontScript.LATIN), 400, false),
        AppFont("amiri-regular", "Amiri", "fonts/lang/Amiri-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("anekodia-regular", "Anek Odia Medium", "fonts/lang/AnekOdia-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ORIYA, FontScript.LATIN), 400, false),
        AppFont("arima-regular", "Arima", "fonts/lang/Arima-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.MALAYALAM, FontScript.TAMIL, FontScript.LATIN), 400, false),
        AppFont("atma-regular", "Atma", "fonts/lang/Atma-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.BENGALI, FontScript.LATIN), 400, false),
        AppFont("baloobhaijaan2-regular", "Baloo Bhaijaan 2", "fonts/lang/BalooBhaijaan2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("baloobhaina2-regular", "Baloo Bhaina 2", "fonts/lang/BalooBhaina2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ORIYA, FontScript.LATIN), 400, false),
        AppFont("baloochettan2-regular", "Baloo Chettan 2", "fonts/lang/BalooChettan2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.MALAYALAM, FontScript.LATIN), 400, false),
        AppFont("balooda2-regular", "Baloo Da 2", "fonts/lang/BalooDa2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.BENGALI, FontScript.LATIN), 400, false),
        AppFont("baloopaaji2-regular", "Baloo Paaji 2", "fonts/lang/BalooPaaji2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GURMUKHI, FontScript.LATIN), 400, false),
        AppFont("balootamma2-regular", "Baloo Tamma 2", "fonts/lang/BalooTamma2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.KANNADA, FontScript.LATIN), 400, false),
        AppFont("balootammudu2-regular", "Baloo Tammudu 2", "fonts/lang/BalooTammudu2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.TELUGU, FontScript.LATIN), 400, false),
        AppFont("baloothambi2-regular", "Baloo Thambi 2", "fonts/lang/BalooThambi2-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.TAMIL, FontScript.LATIN), 400, false),
        AppFont("braahone-regular", "Braah One", "fonts/lang/BraahOne-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GURMUKHI, FontScript.LATIN), 400, false),
        AppFont("cairo-regular", "Cairo", "fonts/lang/Cairo-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("catamaran-regular", "Catamaran", "fonts/lang/Catamaran-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.TAMIL, FontScript.LATIN), 400, false),
        AppFont("chilanka-regular", "Chilanka", "fonts/lang/Chilanka-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.MALAYALAM, FontScript.LATIN), 400, false),
        AppFont("galada-regular", "Galada", "fonts/lang/Galada-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.BENGALI, FontScript.LATIN), 400, false),
        AppFont("gayathri-regular", "Gayathri", "fonts/lang/Gayathri-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.MALAYALAM, FontScript.LATIN), 400, false),
        AppFont("hindguntur-regular", "Hind Guntur", "fonts/lang/HindGuntur-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.TELUGU, FontScript.LATIN), 400, false),
        AppFont("hindmadurai-regular", "Hind Madurai", "fonts/lang/HindMadurai-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.TAMIL, FontScript.LATIN), 400, false),
        AppFont("hindsiliguri-regular", "Hind Siliguri", "fonts/lang/HindSiliguri-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.BENGALI, FontScript.LATIN), 400, false),
        AppFont("hindvadodara-regular", "Hind Vadodara", "fonts/lang/HindVadodara-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GUJARATI, FontScript.LATIN), 400, false),
        AppFont("hubballi-regular", "Hubballi", "fonts/lang/Hubballi-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.KANNADA, FontScript.LATIN), 400, false),
        AppFont("kavivanar-regular", "Kavivanar", "fonts/lang/Kavivanar-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.TAMIL, FontScript.LATIN), 400, false),
        AppFont("lalezar-regular", "Lalezar", "fonts/lang/Lalezar-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("lateef-regular", "Lateef", "fonts/lang/Lateef-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("mandali-regular", "Mandali", "fonts/lang/Mandali-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.DEVANAGARI, FontScript.TELUGU, FontScript.LATIN), 400, false),
        AppFont("manjari-regular", "Manjari", "fonts/lang/Manjari-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.MALAYALAM, FontScript.LATIN), 400, false),
        AppFont("mogra-regular", "Mogra", "fonts/lang/Mogra-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GUJARATI, FontScript.LATIN), 400, false),
        AppFont("muktamahee-regular", "Mukta Mahee", "fonts/lang/MuktaMahee-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GURMUKHI, FontScript.LATIN), 400, false),
        AppFont("notonaskharabic-regular", "Noto Naskh Arabic", "fonts/lang/NotoNaskhArabic-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("notonastaliqurdu-regular", "Noto Nastaliq Urdu", "fonts/lang/NotoNastaliqUrdu-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("notosansarmenian-regular", "Noto Sans Armenian", "fonts/lang/NotoSansArmenian-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARMENIAN, FontScript.LATIN), 400, false),
        AppFont("notosansethiopic-regular", "Noto Sans Ethiopic", "fonts/lang/NotoSansEthiopic-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ETHIOPIC, FontScript.LATIN), 400, false),
        AppFont("notosanskannada-regular", "Noto Sans Kannada", "fonts/lang/NotoSansKannada-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.KANNADA, FontScript.LATIN), 400, false),
        AppFont("notosansoriya-regular", "Noto Sans Oriya", "fonts/lang/NotoSansOriya-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ORIYA, FontScript.LATIN), 400, false),
        AppFont("notoserifarmenian-regular", "Noto Serif Armenian", "fonts/lang/NotoSerifArmenian-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARMENIAN, FontScript.LATIN), 400, false),
        AppFont("notoserifethiopic-regular", "Noto Serif Ethiopic", "fonts/lang/NotoSerifEthiopic-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ETHIOPIC, FontScript.LATIN), 400, false),
        AppFont("notoseriforiya-regular", "Noto Serif Oriya", "fonts/lang/NotoSerifOriya-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ORIYA, FontScript.LATIN), 400, false),
        AppFont("ramabhadra-regular", "Ramabhadra", "fonts/lang/Ramabhadra-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.DEVANAGARI, FontScript.TELUGU, FontScript.LATIN), 400, false),
        AppFont("reemkufi-regular", "Reem Kufi", "fonts/lang/ReemKufi-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("shrikhand-regular", "Shrikhand", "fonts/lang/Shrikhand-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GUJARATI, FontScript.LATIN), 400, false),
        AppFont("tajawal-regular", "Tajawal", "fonts/lang/Tajawal-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.ARABIC_URDU, FontScript.LATIN), 400, false),
        AppFont("tirogurmukhi-regular", "Tiro Gurmukhi", "fonts/lang/TiroGurmukhi-Regular.ttf", FontCategory.LANGUAGE, setOf(FontScript.GURMUKHI, FontScript.LATIN), 400, false),
    )

    /** All bundled fonts, in picker order (main, caption, language; A–Z). */
    fun allFonts(): List<AppFont> = fonts

    /** Fonts in one category, e.g. every caption font for the captions picker. */
    fun fontsByCategory(category: FontCategory): List<AppFont> =
        fonts.filter { it.category == category }

    /** Fonts covering a script, e.g. [FontScript.ARABIC_URDU] for Urdu text. */
    fun fontsByScript(script: FontScript): List<AppFont> =
        fonts.filter { script in it.scripts }

    /** Case-insensitive match on display name or id. Empty query returns all. */
    fun searchFonts(query: String): List<AppFont> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return fonts
        return fonts.filter {
            it.displayName.lowercase().contains(q) || it.id.contains(q)
        }
    }

    /** Lookup by [AppFont.id], or null. */
    fun fontById(id: String): AppFont? = fonts.firstOrNull { it.id == id }

    /** Preview text for a font: Urdu sample for Arabic-script fonts. */
    fun previewText(font: AppFont): String =
        if (FontScript.ARABIC_URDU in font.scripts) FONT_PREVIEW_SAMPLE_URDU
        else FONT_PREVIEW_SAMPLE_LATIN

    // ---- Loading (standalone — no dependency on ui/theme) ----

    /** Per-asset-path cache: a Typeface is loaded once, never per frame. */
    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    /**
     * Compose [FontFamily] for a registry font. Falls back to
     * [FontFamily.Default] if the asset is missing or corrupt — a bad font
     * file must never crash the editor.
     */
    fun fontFamilyFor(context: Context, font: AppFont): FontFamily =
        fontFamilyForAssetPath(context, font.assetPath)

    /** Same as [fontFamilyFor] but by raw asset path (for future fonts). */
    fun fontFamilyForAssetPath(context: Context, assetPath: String): FontFamily {
        val typeface = typefaceForAssetPath(context, assetPath) ?: return FontFamily.Default
        return FontFamily(typeface)
    }

    /**
     * Raw [Typeface] for a registry font, or null if the asset is missing or
     * corrupt. Used by the Canvas preview and the export frame renderer,
     * which draw with android.graphics.Paint (not Compose text). Cached.
     */
    fun typefaceFor(context: Context, font: AppFont): Typeface? =
        typefaceForAssetPath(context, font.assetPath)

    /** Same as [typefaceFor] but by raw asset path (for future fonts). */
    fun typefaceForAssetPath(context: Context, assetPath: String): Typeface? {
        return typefaceCache.getOrPut(assetPath) {
            try {
                Typeface.createFromAsset(context.assets, assetPath)
            } catch (e: Exception) {
                return null
            }
        }
    }

    /**
     * Warm the cache (e.g. when the editor opens) so the picker never stalls
     * on first scroll. Safe to call repeatedly; already-loaded fonts are skipped.
     */
    fun preloadAll(context: Context) {
        for (font in fonts) fontFamilyFor(context, font)
    }

    /** Drop cached Typefaces (e.g. on a low-memory callback). Reloads lazily. */
    fun clearCache() {
        typefaceCache.clear()
    }
}
