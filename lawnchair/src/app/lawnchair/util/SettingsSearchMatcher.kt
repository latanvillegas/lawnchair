package app.lawnchair.util

import java.text.Normalizer
import java.util.Locale

/** Locale-independent matching of localized settings titles and section names. */
object SettingsSearchMatcher {
    private val diacritics = Regex("\\p{M}+")
    private val separators = Regex("[^\\p{L}\\p{N}]+")
    private val whitespace = Regex("\\s+")

    fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(diacritics, "")
        .lowercase(Locale.ROOT)
        .replace(separators, " ")
        .trim()

    @JvmStatic
    fun matches(query: String, title: String, section: String): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return false
        val text = normalize("$title $section")
        return normalizedQuery.split(whitespace).all { it in text }
    }

}
