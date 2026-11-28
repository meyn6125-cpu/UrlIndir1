package com.example.urlindir.engine

/** Paylaşılan/yapıştırılan metinden http(s) bağlantılarını ayıklar. */
object UrlExtractor {
    private val regex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    fun all(text: String): List<String> =
        regex.findAll(text).map { it.value.trimEnd('.', ',', ')', ']') }.distinct().toList()

    fun first(text: String): String? = all(text).firstOrNull()

    fun looksLikePlaylist(url: String) =
        "list=" in url || "/playlist" in url || "/sets/" in url
}
