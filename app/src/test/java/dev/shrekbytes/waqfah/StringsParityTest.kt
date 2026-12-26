package dev.shrekbytes.waqfah

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Enforces string parity between the default resource file and each
 * translation — the rule in AGENTS.md that every user-visible string in
 * `values/strings.xml` is mirrored in `values-bn/strings.xml` and
 * `values-ar/strings.xml`. A resource added to one file without the others
 * fails the build here instead of surfacing as untranslated UI at runtime.
 *
 * A resource may be excluded from translation with `translatable="false"`,
 * which removes it from the parity requirement in both directions.
 */
class StringsParityTest {

    @Test
    fun `values-bn mirrors every string in values`() = assertMirrors("bn")

    @Test
    fun `values-ar mirrors every string in values`() = assertMirrors("ar")

    // The feature tour tells the reader what to tap, so it has to use the words
    // that are on the controls in that language.
    @Test
    fun `the tour names controls by the labels each language shows`() {
        val namedLabels = mapOf(
            "tour_t_mark_body" to listOf("mark_read"),
            "tour_t_move_body" to listOf("mark_read"),
            "tour_set_hint" to listOf("settings_title", "reading_display_row"),
            "tour_p5_body" to listOf("settings_title", "more_section", "faq_row"),
        )
        for (dir in listOf("values", "values-bn", "values-ar")) {
            val texts = texts("$dir/strings.xml")
            for ((tourKey, labelKeys) in namedLabels) for (labelKey in labelKeys) {
                val label = texts.getValue(labelKey)
                assertTrue(
                    "$dir: $tourKey should name \"$label\" ($labelKey)",
                    label in texts.getValue(tourKey),
                )
            }
        }
    }

    private fun texts(path: String): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(resFile(path))
            .getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent }
    }

    private fun assertMirrors(language: String) {
        val default = parse("values/strings.xml")
        val translated = parse("values-$language/strings.xml")

        val missingInTranslation = default.keys - translated.keys
        val missingInDefault = translated.keys - default.keys

        assertEquals(
            "strings added to values/strings.xml but missing in values-$language/: " +
                missingInTranslation.sorted().joinToString(),
            emptySet<String>(),
            missingInTranslation,
        )
        assertEquals(
            "strings in values-$language/strings.xml without an entry in values/: " +
                missingInDefault.sorted().joinToString(),
            emptySet<String>(),
            missingInDefault,
        )
    }

    /** Named `<string>` and `<plurals>` resources, minus `translatable="false"`. */
    private fun parse(path: String): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(resFile(path))
        return listOf("string", "plurals").flatMap { tag ->
            val nodes = doc.getElementsByTagName(tag)
            (0 until nodes.length).map { nodes.item(it) as Element }
        }
            .filter { it.getAttribute("translatable") != "false" }
            .associate { it.getAttribute("name") to it.tagName }
    }

    /** Locates `app/src/main/res` whether the working dir is the repo or module. */
    private fun resFile(relative: String): File {
        var dir: File? = File(System.getProperty("user.dir"))
        while (dir != null) {
            val candidate = File(dir, "app/src/main/res/$relative")
            if (candidate.isFile) return candidate
            dir = dir.parentFile
        }
        error("could not locate app/src/main/res/$relative from ${System.getProperty("user.dir")}")
    }
}
