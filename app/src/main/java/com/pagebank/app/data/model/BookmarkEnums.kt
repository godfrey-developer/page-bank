package com.pagebank.app.data.model

enum class LinkPlatform(val displayName: String) {
    YOUTUBE("YouTube"),
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    WEB("Web");

    companion object {
        fun fromStored(value: String): LinkPlatform =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: WEB
    }
}

enum class PreviewStatus {
    PENDING,
    READY,
    PARTIAL,
    FAILED;

    companion object {
        fun fromStored(value: String): PreviewStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PARTIAL
    }
}

object DefaultCollections {
    const val WATCH_LATER = "Watch Later"
    const val RECIPES = "Recipes"
    const val INSPIRATION = "Inspiration"
    const val TECH = "Tech & Coding"
    const val FITNESS = "Fitness"
    const val TRAVEL = "Travel"

    val presets: List<String> = listOf(
        WATCH_LATER,
        INSPIRATION,
        RECIPES,
        TECH,
        FITNESS,
        TRAVEL
    )
}
