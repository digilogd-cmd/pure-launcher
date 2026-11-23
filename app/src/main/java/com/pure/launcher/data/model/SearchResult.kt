package com.pure.launcher.data.model

enum class SearchResultType {
    APP,
    WEB
}

data class SearchResult(
    val id: String,
    val type: SearchResultType,
    val primaryText: String,
    val secondaryText: String? = null,
    val app: InstalledApp? = null,
    val query: String? = null
)
