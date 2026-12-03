# TypeMotion bundled fonts

All fonts in this folder are bundled **offline** in the APK — no download,
no network needed. Source: the reference app's bundled Google Fonts, copied unmodified.

## License

Every font here is a Google Font licensed under the **SIL Open Font License,
Version 1.1 (OFL)** — free to use, copy, and embed, including in commercial
videos and apps. Copyright notices are per-family (see `licenses.txt`
in the source bundle for the full per-family attributions).
Verification: each file was checked against the `font_library.json`
catalog (`"l": "OFL"`) and the OFL section of `licenses.txt`, and its script
coverage was verified from the file's own cmap table.

**Excluded:** `LuckiestGuy-Regular.ttf` — the only bundled font that is
NOT OFL. Both `font_library.json` (`"l": "APACHE2"`) and `licenses.txt` list
Luckiest Guy under the **Apache License 2.0**. It was deliberately NOT copied;
it can be added later with an explicit Apache-2.0 note if the coordinator decides.

## Counts and sizes (TTF files only)

- **Total: 100 fonts, 24,633,948 bytes (24.63 MB (23.49 MiB))**
- Main: 39 fonts, 9,942,328 bytes (9.94 MB (9.48 MiB))
- Caption: 14 fonts, 4,262,120 bytes (4.26 MB (4.06 MiB))
- Language: 47 fonts, 10,429,500 bytes (10.43 MB (9.95 MiB))

## Urdu / Arabic-script fonts

These 9 fonts cover the Arabic script (verified from their cmap tables),
including the two Urdu fonts Ali needs — **Noto Nastaliq Urdu** (proper Urdu
nastaliq style) and **Amiri** — plus **Noto Naskh Arabic**:

- Amiri — `fonts/lang/Amiri-Regular.ttf`
- Baloo Bhaijaan 2 — `fonts/lang/BalooBhaijaan2-Regular.ttf`
- Cairo — `fonts/lang/Cairo-Regular.ttf`
- Lalezar — `fonts/lang/Lalezar-Regular.ttf`
- Lateef — `fonts/lang/Lateef-Regular.ttf`
- Noto Naskh Arabic — `fonts/lang/NotoNaskhArabic-Regular.ttf`
- Noto Nastaliq Urdu — `fonts/lang/NotoNastaliqUrdu-Regular.ttf`
- Reem Kufi — `fonts/lang/ReemKufi-Regular.ttf`
- Tajawal — `fonts/lang/Tajawal-Regular.ttf`

## Full list

| Font | File | Category | Scripts |
|---|---|---|---|
| Abril Fatface | `fonts/AbrilFatface-Regular.ttf` | Main | Latin |
| Amatic SC Bold | `fonts/AmaticSC-Bold.ttf` | Main | Latin |
| Amatic SC | `fonts/AmaticSC-Regular.ttf` | Main | Latin |
| Amita Bold | `fonts/Amita-Bold.ttf` | Main | Devanagari, Latin |
| Amita | `fonts/Amita-Regular.ttf` | Main | Devanagari, Latin |
| Anton | `fonts/Anton-Regular.ttf` | Main | Latin |
| Baloo Bhai 2 | `fonts/BalooBhai2-Regular.ttf` | Main | Gujarati, Latin |
| Bebas Neue | `fonts/BebasNeue-Regular.ttf` | Main | Latin |
| Cherry Swash Bold | `fonts/CherrySwash-Bold.ttf` | Main | Latin |
| Cinzel | `fonts/Cinzel-Regular.ttf` | Main | Latin |
| Cormorant Garamond Light | `fonts/CormorantGaramond-Light.ttf` | Main | Latin |
| Cormorant Garamond SemiBold Italic | `fonts/CormorantGaramond-SemiBoldItalic.ttf` | Main | Latin |
| Faster One | `fonts/FasterOne-Regular.ttf` | Main | Latin |
| Great Vibes | `fonts/GreatVibes-Regular.ttf` | Main | Latin |
| Hind | `fonts/Hind-Regular.ttf` | Main | Devanagari, Latin |
| Kalam | `fonts/Kalam-Regular.ttf` | Main | Devanagari, Latin |
| Kaushan Script | `fonts/KaushanScript-Regular.ttf` | Main | Latin |
| Khand Bold | `fonts/Khand-Bold.ttf` | Main | Devanagari, Latin |
| Lobster | `fonts/Lobster-Regular.ttf` | Main | Latin |
| Montserrat | `fonts/Montserrat-Regular.ttf` | Main | Latin |
| Mukta | `fonts/Mukta-Regular.ttf` | Main | Devanagari, Latin |
| Noto Serif Devanagari | `fonts/NotoSerifDevanagari-Regular.ttf` | Main | Devanagari, Latin |
| Playfair Display | `fonts/PlayfairDisplay-Regular.ttf` | Main | Latin |
| Poppins Black | `fonts/Poppins-Black.ttf` | Main | Devanagari, Latin |
| Poppins Bold | `fonts/Poppins-Bold.ttf` | Main | Devanagari, Latin |
| Poppins ExtraBold | `fonts/Poppins-ExtraBold.ttf` | Main | Devanagari, Latin |
| Poppins | `fonts/Poppins-Regular.ttf` | Main | Devanagari, Latin |
| Ranga Bold | `fonts/Ranga-Bold.ttf` | Main | Devanagari, Latin |
| Ranga | `fonts/Ranga-Regular.ttf` | Main | Devanagari, Latin |
| Road Rage | `fonts/RoadRage-Regular.ttf` | Main | Latin |
| Rozha One | `fonts/RozhaOne-Regular.ttf` | Main | Devanagari, Latin |
| Sarpanch | `fonts/Sarpanch-Regular.ttf` | Main | Devanagari, Latin |
| Sumana Bold | `fonts/Sumana-Bold.ttf` | Main | Devanagari, Latin |
| Sumana | `fonts/Sumana-Regular.ttf` | Main | Devanagari, Latin |
| Teko | `fonts/Teko-Regular.ttf` | Main | Devanagari, Latin |
| Tillana | `fonts/Tillana-Regular.ttf` | Main | Devanagari, Latin |
| Trade Winds | `fonts/TradeWinds-Regular.ttf` | Main | Latin |
| Vesper Libre | `fonts/VesperLibre-Regular.ttf` | Main | Devanagari, Latin |
| Yatra One | `fonts/YatraOne-Regular.ttf` | Main | Devanagari, Latin |
| Archivo SemiExpanded Black | `fonts/caption/ArchivoSemiExpanded-Black.ttf` | Caption | Latin |
| Baloo 2 Variable | `fonts/caption/Baloo2-Variable.ttf` | Caption | Devanagari, Latin |
| Bangers | `fonts/caption/Bangers-Regular.ttf` | Caption | Latin |
| Indie Flower | `fonts/caption/IndieFlower-Regular.ttf` | Caption | Latin |
| Inter Variable | `fonts/caption/Inter-Variable.ttf` | Caption | Latin |
| Kalam Light | `fonts/caption/Kalam-Light.ttf` | Caption | Devanagari, Latin |
| League Spartan Thin Variable | `fonts/caption/LeagueSpartan-Variable.ttf` | Caption | Latin |
| Marck Script | `fonts/caption/MarckScript-Regular.ttf` | Caption | Latin |
| Montserrat Thin Variable | `fonts/caption/Montserrat-Variable.ttf` | Caption | Latin |
| Mukta ExtraBold | `fonts/caption/Mukta-ExtraBold.ttf` | Caption | Devanagari, Latin |
| Playfair Display Italic Variable | `fonts/caption/PlayfairDisplay-Italic-Variable.ttf` | Caption | Latin |
| Poppins SemiBold | `fonts/caption/Poppins-SemiBold.ttf` | Caption | Devanagari, Latin |
| Quicksand Bold | `fonts/caption/Quicksand-Bold.ttf` | Caption | Latin |
| Space Mono Bold | `fonts/caption/SpaceMono-Bold.ttf` | Caption | Latin |
| Abyssinica SIL | `fonts/lang/AbyssinicaSIL-Regular.ttf` | Language | Ethiopic, Latin |
| Akaya Kanadaka | `fonts/lang/AkayaKanadaka-Regular.ttf` | Language | Kannada, Latin |
| Alkatra | `fonts/lang/Alkatra-Regular.ttf` | Language | Oriya, Latin |
| Amiri | `fonts/lang/Amiri-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Anek Odia Medium | `fonts/lang/AnekOdia-Regular.ttf` | Language | Oriya, Latin |
| Arima | `fonts/lang/Arima-Regular.ttf` | Language | Malayalam, Tamil, Latin |
| Atma | `fonts/lang/Atma-Regular.ttf` | Language | Bengali, Latin |
| Baloo Bhaijaan 2 | `fonts/lang/BalooBhaijaan2-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Baloo Bhaina 2 | `fonts/lang/BalooBhaina2-Regular.ttf` | Language | Oriya, Latin |
| Baloo Chettan 2 | `fonts/lang/BalooChettan2-Regular.ttf` | Language | Malayalam, Latin |
| Baloo Da 2 | `fonts/lang/BalooDa2-Regular.ttf` | Language | Bengali, Latin |
| Baloo Paaji 2 | `fonts/lang/BalooPaaji2-Regular.ttf` | Language | Gurmukhi, Latin |
| Baloo Tamma 2 | `fonts/lang/BalooTamma2-Regular.ttf` | Language | Kannada, Latin |
| Baloo Tammudu 2 | `fonts/lang/BalooTammudu2-Regular.ttf` | Language | Telugu, Latin |
| Baloo Thambi 2 | `fonts/lang/BalooThambi2-Regular.ttf` | Language | Tamil, Latin |
| Braah One | `fonts/lang/BraahOne-Regular.ttf` | Language | Gurmukhi, Latin |
| Cairo | `fonts/lang/Cairo-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Catamaran | `fonts/lang/Catamaran-Regular.ttf` | Language | Tamil, Latin |
| Chilanka | `fonts/lang/Chilanka-Regular.ttf` | Language | Malayalam, Latin |
| Galada | `fonts/lang/Galada-Regular.ttf` | Language | Bengali, Latin |
| Gayathri | `fonts/lang/Gayathri-Regular.ttf` | Language | Malayalam, Latin |
| Hind Guntur | `fonts/lang/HindGuntur-Regular.ttf` | Language | Telugu, Latin |
| Hind Madurai | `fonts/lang/HindMadurai-Regular.ttf` | Language | Tamil, Latin |
| Hind Siliguri | `fonts/lang/HindSiliguri-Regular.ttf` | Language | Bengali, Latin |
| Hind Vadodara | `fonts/lang/HindVadodara-Regular.ttf` | Language | Gujarati, Latin |
| Hubballi | `fonts/lang/Hubballi-Regular.ttf` | Language | Kannada, Latin |
| Kavivanar | `fonts/lang/Kavivanar-Regular.ttf` | Language | Tamil, Latin |
| Lalezar | `fonts/lang/Lalezar-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Lateef | `fonts/lang/Lateef-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Mandali | `fonts/lang/Mandali-Regular.ttf` | Language | Devanagari, Telugu, Latin |
| Manjari | `fonts/lang/Manjari-Regular.ttf` | Language | Malayalam, Latin |
| Mogra | `fonts/lang/Mogra-Regular.ttf` | Language | Gujarati, Latin |
| Mukta Mahee | `fonts/lang/MuktaMahee-Regular.ttf` | Language | Gurmukhi, Latin |
| Noto Naskh Arabic | `fonts/lang/NotoNaskhArabic-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Noto Nastaliq Urdu | `fonts/lang/NotoNastaliqUrdu-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Noto Sans Armenian | `fonts/lang/NotoSansArmenian-Regular.ttf` | Language | Armenian, Latin |
| Noto Sans Ethiopic | `fonts/lang/NotoSansEthiopic-Regular.ttf` | Language | Ethiopic, Latin |
| Noto Sans Kannada | `fonts/lang/NotoSansKannada-Regular.ttf` | Language | Kannada, Latin |
| Noto Sans Oriya | `fonts/lang/NotoSansOriya-Regular.ttf` | Language | Oriya, Latin |
| Noto Serif Armenian | `fonts/lang/NotoSerifArmenian-Regular.ttf` | Language | Armenian, Latin |
| Noto Serif Ethiopic | `fonts/lang/NotoSerifEthiopic-Regular.ttf` | Language | Ethiopic, Latin |
| Noto Serif Oriya | `fonts/lang/NotoSerifOriya-Regular.ttf` | Language | Oriya, Latin |
| Ramabhadra | `fonts/lang/Ramabhadra-Regular.ttf` | Language | Devanagari, Telugu, Latin |
| Reem Kufi | `fonts/lang/ReemKufi-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Shrikhand | `fonts/lang/Shrikhand-Regular.ttf` | Language | Gujarati, Latin |
| Tajawal | `fonts/lang/Tajawal-Regular.ttf` | Language | Arabic/Urdu, Latin |
| Tiro Gurmukhi | `fonts/lang/TiroGurmukhi-Regular.ttf` | Language | Gurmukhi, Latin |

Registry: `app/src/main/java/com/typemotion/app/ui/fonts/FontRegistry.kt` —
one `AppFont` entry per file above; the registry is verified 1:1 against this folder.
