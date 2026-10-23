package dev.quxomiya.powerline.search

data class SearchRequest(
    // Width-folded (NFKC) with whitespace collapsed; case kept for display and sharing
    val text: String,
    // `text` lowercased; what matching compares against
    val normalizedQuery: String,
    val tokens: List<String>,
    // Set when the query starts with an alias: a search engine's ("yt laneige", only Web runs),
    // a share target's ("cl hello", only Share runs) or a reserved one ("set wifi", only System
    // runs). Never more than one.
    val engine: SearchEngine? = null,
    val shareTarget: ShareTarget? = null,
    val system: SystemAlias? = null,
    // With an alias, the text after it
    val aliasQuery: String = ""
) {
    val isAlias: Boolean get() = engine != null || shareTarget != null || system != null

    // The text after the alias as a request of its own, to match against ("set wi" -> "wi")
    fun aliasRequest(): SearchRequest {
        val normalized = aliasQuery.lowercase()
        return SearchRequest(aliasQuery, normalized, if (normalized.isEmpty()) emptyList() else normalized.split(' '))
    }
}
