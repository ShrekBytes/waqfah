package dev.shrekbytes.waqfah.data.model

enum class TranslationLanguage(val code: String) { ENGLISH("en"), BENGALI("bn") }

// Which catalog language corresponds to an aid display language; null when no
// aid text should be shown at all.
fun AidLanguage.toTranslationLanguage(): TranslationLanguage? = when (this) {
    AidLanguage.NONE -> null
    AidLanguage.ENGLISH -> TranslationLanguage.ENGLISH
    AidLanguage.BENGALI -> TranslationLanguage.BENGALI
}

data class TranslationMeta(
    val id: String,
    val name: String,
    val language: TranslationLanguage,
    val isBundled: Boolean,
    val downloadUrl: String?, // null for bundled — comes from assets instead
    // SHA-256 of the published .db file, verified before a download is moved
    // into place (see TranslationRepository.verifyChecksum). Null for bundled
    // translations — APK signing already covers their integrity.
    val checksumSha256: String? = null,
)

object TranslationCatalog {
    // The commit of ShrekBytes/waqfah-translations the files are fetched from.
    // A commit, never a branch: the checksums below ship inside the app, so a
    // file edited on a branch would fail its integrity check in every version
    // already installed.
    private const val PUBLISHED_FILES =
        "https://raw.githubusercontent.com/ShrekBytes/waqfah-translations/facdba738f26c5bf298e08ef50066179e206254a"

    // MAINTENANCE: when a .db file in that repo changes, move the commit above
    // to one that has it, regenerate its checksum (`sha256sum <id>.db`) and
    // update the matching entry below.
    val all = listOf(
        TranslationMeta("sahih", "Sahih International", TranslationLanguage.ENGLISH, isBundled = true, downloadUrl = null),
        TranslationMeta("pickthall", "Pickthall", TranslationLanguage.ENGLISH, isBundled = false, downloadUrl = "$PUBLISHED_FILES/en/pickthall.db", checksumSha256 = "41f7ee525abe40f87c3dfc342b681b11e2ab78866d58803b9971ef2dad4127df"),
        TranslationMeta("yusufali", "Yusuf Ali", TranslationLanguage.ENGLISH, isBundled = false, downloadUrl = "$PUBLISHED_FILES/en/yusufali.db", checksumSha256 = "2b63fc9868938124e9ac814b58c133cd2b0754753293eaef09193ec760c7742e"),
        TranslationMeta("hilalimuhsinkhan", "Hilali & Muhsin Khan", TranslationLanguage.ENGLISH, isBundled = false, downloadUrl = "$PUBLISHED_FILES/en/hilalimuhsinkhan.db", checksumSha256 = "fa2df58d7c910f73a81110c2756c55f3a0ac2274b840957e12c76df966f34d18"),
        TranslationMeta("maududi", "Al Maududi", TranslationLanguage.ENGLISH, isBundled = false, downloadUrl = "$PUBLISHED_FILES/en/maududi.db", checksumSha256 = "96fe2ebdf718937ccda5ad74eb01f37adc8241e78a540d9721eafc5e9283dcfa"),
        // Bundled for Bengali: Tanzil distributes Muhiuddin Khan's translation
        // under terms that allow non-commercial use in applications (see the
        // Gratitude screen's Tanzil credit), so it can ship inside the APK.
        // Taisirul Quran cannot — it is a commercially published book, so it
        // moved to the download-only list below.
        TranslationMeta("muhiuddinkhan", "Muhiuddin Khan", TranslationLanguage.BENGALI, isBundled = true, downloadUrl = null),
        TranslationMeta("taisirul", "Taisirul Quran", TranslationLanguage.BENGALI, isBundled = false, downloadUrl = "$PUBLISHED_FILES/bn/taisirul.db", checksumSha256 = "d79f5fc49c072c6432f8521f5ad4dd2f742e98a8a94bad95672b45e6532112d9"),
        TranslationMeta("rawaialbayan", "Rawai Al-Bayan", TranslationLanguage.BENGALI, isBundled = false, downloadUrl = "$PUBLISHED_FILES/bn/rawaialbayan.db", checksumSha256 = "149ac219cae22b181fee46f5694d4611147a90a02bebe57ce706ddda1378f01c"),
        TranslationMeta("fathulmajid", "Fathul Majid", TranslationLanguage.BENGALI, isBundled = false, downloadUrl = "$PUBLISHED_FILES/bn/fathulmajid.db", checksumSha256 = "1fa7f6f9d782e7a71522a786a7711bc43bd7c62b0ea48fb11189828619ab7355"),
        TranslationMeta("mujiburrahman", "Sheikh Mujibur Rahman", TranslationLanguage.BENGALI, isBundled = false, downloadUrl = "$PUBLISHED_FILES/bn/mujiburrahman.db", checksumSha256 = "c89346bf409fd546e3d071c07844da97265861bf7e54a2ccb123df31d56d1bed"),
        TranslationMeta("johurulhaque", "Johurul Haque", TranslationLanguage.BENGALI, isBundled = false, downloadUrl = "$PUBLISHED_FILES/bn/johurulhaque.db", checksumSha256 = "638aa3b2138f5f80e09d5e6b03ddfe72a0079a316c76630b317ce02d7bf4f1f6"),
    )
}