package com.thelightphone.sanntid

/** One text in one language, as Entur sends it ("no", "en", or no language at all). */
data class NoticeText(val language: String?, val value: String)

/** A service message (avvik) on a departure: what the [SITUATION_FLAG] stands for. */
data class ServiceNotice(
    val summary: List<NoticeText>,
    val description: List<NoticeText> = emptyList(),
    val advice: List<NoticeText> = emptyList(),
) {
    /** The headline and the paragraphs under it, in [language], without blanks or repeats. */
    fun paragraphs(language: AppLanguage): List<String> =
        listOf(summary, description, advice).mapNotNull { it.inLanguage(language) }.distinct()
}

private val NORWEGIAN_CODES = setOf("no", "nb", "nn", "nor", "nob", "nno")
private val ENGLISH_CODES = setOf("en", "eng")

/** The text in [language], else whatever there is: some operators only write Norwegian. */
private fun List<NoticeText>.inLanguage(language: AppLanguage): String? {
    val codes = when (language) {
        AppLanguage.NB -> NORWEGIAN_CODES
        AppLanguage.EN -> ENGLISH_CODES
    }
    val written = filter { it.value.isNotBlank() }
    return (written.firstOrNull { it.language?.lowercase() in codes } ?: written.firstOrNull())?.value?.trim()
}
