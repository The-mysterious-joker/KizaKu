// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.domain.model

enum class HomeDiscoverType(val label: String) {
    FOR_YOU("For you"),
    MOVIES("Movies"),
    TV_SHOWS("TV shows"),
    ANIME("Anime")
}

data class HomeGenreFilter(
    val id: String,
    val name: String,
    val movieGenreId: Int,
    val tvGenreId: Int
)

val DefaultHomeGenreFilters: List<HomeGenreFilter> = listOf(
    HomeGenreFilter("action", "Action", movieGenreId = 28, tvGenreId = 10759),
    HomeGenreFilter("comedy", "Comedy", movieGenreId = 35, tvGenreId = 35),
    HomeGenreFilter("sci-fi", "Sci-Fi", movieGenreId = 878, tvGenreId = 10765),
    HomeGenreFilter("horror", "Horror", movieGenreId = 27, tvGenreId = 9648),
    HomeGenreFilter("thriller", "Thriller", movieGenreId = 53, tvGenreId = 80),
    HomeGenreFilter("drama", "Drama", movieGenreId = 18, tvGenreId = 18),
    HomeGenreFilter("romance", "Romance", movieGenreId = 10749, tvGenreId = 10749),
    HomeGenreFilter("crime", "Crime", movieGenreId = 80, tvGenreId = 80),
    HomeGenreFilter("fantasy", "Fantasy", movieGenreId = 14, tvGenreId = 10765)
)
