// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import com.kestrel.domain.model.MediaDetails

/**
 * Fills gaps of the provider/addon details with the TMDB/AniList-enriched copy for the Aura Glass
 * details page. Preserves provider data while ensuring cast portraits, genres, logos, and ratings
 * always populate when missing from the provider.
 */
internal fun mergeTmdbFallback(base: MediaDetails, tmdb: MediaDetails?): MediaDetails {
    if (tmdb == null || tmdb.id != base.id) return base
    val mergedActors = when {
        base.actors.isEmpty() -> tmdb.actors
        base.actors.none { !it.imageUrl.isNullOrBlank() } && tmdb.actors.any { !it.imageUrl.isNullOrBlank() } ->
            tmdb.actors
        else -> {
            val tmdbByName = tmdb.actors.associateBy { it.name.lowercase().trim() }
            base.actors.map { actor ->
                if (!actor.imageUrl.isNullOrBlank()) actor
                else {
                    val match = tmdbByName[actor.name.lowercase().trim()]
                    if (match != null && !match.imageUrl.isNullOrBlank()) {
                        actor.copy(imageUrl = match.imageUrl, role = actor.role ?: match.role)
                    } else {
                        actor
                    }
                }
            }
        }
    }
    return base.copy(
        logoUrl = base.logoUrl?.takeIf { it.isNotBlank() } ?: tmdb.logoUrl,
        backdropUrl = base.backdropUrl?.takeIf { it.isNotBlank() } ?: tmdb.backdropUrl,
        director = base.director?.takeIf { it.isNotBlank() } ?: tmdb.director,
        rating = base.rating?.takeIf { it > 0.0 } ?: tmdb.rating,
        tags = base.tags.ifEmpty { tmdb.tags },
        actors = mergedActors,
        trailers = base.trailers.ifEmpty { tmdb.trailers },
        recommendations = base.recommendations.ifEmpty { tmdb.recommendations }
    )
}
