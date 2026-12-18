// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.domain.model

import kotlinx.serialization.Serializable

/**
 * Watch status buckets shown under Profile -> My List (replaces the old Library tab).
 */
@Serializable
enum class WatchlistBucket(val displayName: String) {
    FAVOURITES("Favourites"),
    WATCHING("Watching"),
    PLANNING("Planning"),
    COMPLETED("Completed"),
    DROPPED("Dropped")
}

/**
 * Solid and multi-colour UI accent palettes matching the Appearance -> Theme screen.
 */
@Serializable
enum class AnisuColorSwatch(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long? = null,
    val isMultiColour: Boolean = false
) {
    WHITE("White", 0xFFFFFFFFL),
    SKY_BLUE("Sky Blue", 0xFF38BDF8L),
    INDIGO("Indigo", 0xFF6366F1L),
    VIOLET("Violet", 0xFFA855F7L),
    EMERALD("Emerald", 0xFF22C55EL),
    AMBER("Amber", 0xFFF59E0BL),
    CORAL("Coral", 0xFFF97316L),

    // Multi-colour gradients
    AURORA_MINT("Aurora Mint", 0xFF34D399L, 0xFF38BDF8L, isMultiColour = true),
    CYBER_INDIGO("Cyber Indigo", 0xFF38BDF8L, 0xFFA855F7L, isMultiColour = true),
    SAKURA_BLOOM("Sakura Bloom", 0xFFC084FCL, 0xFFF472B6L, isMultiColour = true),
    SUNSET_CORAL("Sunset Coral", 0xFFF472B6L, 0xFFFB923CL, isMultiColour = true),
    SOLAR_FLARE("Solar Flare", 0xFFFB923CL, 0xFFFACC15L, isMultiColour = true),
    NEON_MEADOW("Neon Meadow", 0xFF4ADE80L, 0xFF2DD4BFL, isMultiColour = true)
}

@Serializable
enum class BackgroundAnimationStyle(val displayName: String) {
    CIRCLES("Circles"),
    AURORA("Aurora"),
    MESH("Soft Mesh"),
    ICE_CRYSTALS("Ice Crystals"),
    EMOJI_EFFECT("Emoji Effect"),
    NONE("Off")
}

@Serializable
enum class NavBarShapePreset(
    val displayName: String,
    val roundnessPercent: Int
) {
    SHARP("Sharp", 12),
    SUBTLE("Subtle", 30),
    ROUNDED("Rounded", 52),
    PILL("Pill", 75),
    CAPSULE("Full Pill", 100)
}

@Serializable
enum class AnisuDetailsLayoutMode(val displayName: String) {
    CLASSIC("Classic"),
    STREAMING("Streaming")
}

@Serializable
enum class AnisuAppIconOption(
    val displayName: String,
    val activityAliasName: String,
    val bgStartHex: Long,
    val bgEndHex: Long,
    val fgHex: Long
) {
    CLASSIC("Classic", ".MainActivityAliasClassic", 0xFF1A1B20L, 0xFF101116L, 0xFFF5F5F7L),
    SAKURA("Sakura", ".MainActivityAliasSakura", 0xFFF9A8D4L, 0xFFF472B6L, 0xFF1E1B24L),
    KITTY("Kitty", ".MainActivityAliasKitty", 0xFF27272AL, 0xFF18181BL, 0xFFF4F4F5L),
    CANDY("Candy", ".MainActivityAliasCandy", 0xFF34D399L, 0xFF2DD4BFL, 0xFF062C22L),
    LAVENDER("Lavender", ".MainActivityAliasLavender", 0xFFC4B5FDL, 0xFFA78BFAL, 0xFF1F1638L),
    PEACH("Peach", ".MainActivityAliasPeach", 0xFFFDBA74L, 0xFFFB7185L, 0xFF2B1218L),
    MIDNIGHT("Midnight", ".MainActivityAliasMidnight", 0xFF1E1B4BL, 0xFF312E81L, 0xFFE0E7FFL),
    BREAD("Bread", ".MainActivityAliasBread", 0xFF78350FL, 0xFFF59E0BL, 0xFFFFFBEBL)
}

@Serializable
enum class PlayerSeekBarStyle(val displayName: String) {
    CLASSIC("Classic"),
    GLOW_WAVE("Glow Wave"),
    THIN_MINIMAL("Thin Minimal"),
    SEGMENTED("Chapter Segments")
}

@Serializable
enum class TitleLanguagePreference(val displayName: String) {
    ENGLISH("English"),
    ROMAJI("Romaji"),
    NATIVE("Native")
}

@Serializable
data class HomeRowConfig(
    val id: String,
    val title: String,
    val enabled: Boolean = true
)

val DefaultAnisuHomeRows: List<HomeRowConfig> = listOf(
    HomeRowConfig("continue_watching", "Continue Watching", true),
    HomeRowConfig("your_next_watch", "Your Next Watch", true),
    HomeRowConfig("trending_now", "Trending Now", true),
    HomeRowConfig("currently_airing", "Currently Airing", true),
    HomeRowConfig("trending_movies", "Trending Movies", true),
    HomeRowConfig("all_time_popular_anime", "All-Time Popular Anime", true),
    HomeRowConfig("all_time_popular_movies", "All-Time Popular Movies", true),
    HomeRowConfig("upcoming_anime", "Upcoming Anime", true),
    HomeRowConfig("upcoming_movies", "Upcoming Movies", true),
    HomeRowConfig("top_rated_anime", "Top Rated Anime", true),
    HomeRowConfig("top_rated_movies", "Top Rated Movies", true)
)

/**
 * Pixel OS Frosted Glass fine-tuning parameters shown in Appearance -> Frosted Blur.
 */
@Serializable
data class FrostedBlurSettings(
    val backdropBlurRadiusDp: Int = 44,
    val cardFrostedOpacityPercent: Int = 90,
    val menuSheetOpacityPercent: Int = 82,
    val windowBlurBehindPopupsDp: Int = 55,
    val topSpecularSheenPercent: Int = 4,
    val borderRimOpacityPercent: Int = 14
) {
    companion object {
        val PixelOsDefault = FrostedBlurSettings()
    }
}

/**
 * Navigation bar customization shown in Appearance -> Navigation bar.
 */
@Serializable
data class AnisuNavBarSettings(
    val preset: NavBarShapePreset = NavBarShapePreset.PILL,
    val roundnessPercent: Int = 75,
    val opacityPercent: Int = 50,
    val blurEnabled: Boolean = true,
    val hideOnScrollDown: Boolean = true,
    /** Scales navigation bar height, padding & icons (0.75 = Compact .. 1.35 = Large). */
    val barScale: Float = 1.0f,
    /** Vertical distance from bottom screen edge in dp (0 = flush bottom .. 32 = elevated). */
    val bottomMarginDp: Int = 14,
    /** Hikari-inspired bottom dock with integrated white indicator line. */
    val hikariIndicatorStyle: Boolean = false,
    /** When true, renders the bold rounded-rectangle "Big Box" elastic sliding indicator. */
    val bigBoxSlidingIndicator: Boolean = true
)

/**
 * Subtitle appearance settings shown in Appearance -> Subtitles.
 */
@Serializable
data class AnisuSubtitleAppearance(
    val textColorHex: Long = 0xFFFFFFFFL,
    val textSizeSp: Int = 18,
    val verticalPositionPercent: Int = 8,
    val backgroundColorHex: Long = 0xFF000000L,
    val backgroundOpacityPercent: Int = 50,
    val roundedBackground: Boolean = true,
    val useSeparateSubtitleFont: Boolean = false,
    val subtitleFontPath: String? = null
)

/**
 * Player UI appearance settings shown in Appearance -> Player.
 */
@Serializable
data class AnisuPlayerAppearance(
    val seekBarStyle: PlayerSeekBarStyle = PlayerSeekBarStyle.CLASSIC,
    val skipDurationSeconds: Int = 15,
    val hideNextAndPrevious: Boolean = false,
    val orientationLock: PlayerOrientationMode = PlayerOrientationMode.LANDSCAPE
)

/**
 * Playback & Download settings shown in Settings -> Playback.
 */
@Serializable
data class AnisuPlaybackPreferences(
    val autoSource: Boolean = true,
    val fasterStart: Boolean = true,
    val preferredQuality: String = "720p",
    val preferredLanguage: String = "Sub",
    val sourcePriorityOrder: List<String> = emptyList(),
    val swipeToSeek: Boolean = false,
    val swipeControls: Boolean = true,
    val pictureInPictureEnabled: Boolean = true,
    val downloadsWifiOnly: Boolean = false,
    val concurrentDownloads: Int = 2,
    val downloadQuality: String = "Same as streaming",
    val incognitoMode: Boolean = false
)

/**
 * Updates, Diagnostics & Backup settings shown in Settings -> App.
 */
@Serializable
data class AnisuSystemAndBackupSettings(
    val automaticUpdateCheck: Boolean = true,
    val nightlyUpdates: Boolean = false,
    val updateNotificationsEnabled: Boolean = false,
    val keepLocalLogs: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val lastBackupLabel: String = "Not yet backed up",
    val lastBackupFileName: String? = null
)

/**
 * Master Aura Glass configuration stored alongside AppCustomizeSettings.
 */
@Serializable
data class AnisuUiRedesignSettings(
    val colorSwatch: AnisuColorSwatch = AnisuColorSwatch.CORAL,
    val amoledBlack: Boolean = false,
    val backgroundAnimation: BackgroundAnimationStyle = BackgroundAnimationStyle.CIRCLES,
    val customEffectEmoji: String = "❄️",
    val customAppLogoPath: String? = null,
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val navBar: AnisuNavBarSettings = AnisuNavBarSettings(),
    val frostedBlur: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    val detailsLayoutMode: AnisuDetailsLayoutMode = AnisuDetailsLayoutMode.STREAMING,
    val whiteYellowDetailsTheme: Boolean = false,
    val verticalHeroBanner: Boolean = true,
    val commentsUnderPlayer: Boolean = true,
    val selectedAppIcon: AnisuAppIconOption = AnisuAppIconOption.CANDY,
    val subtitles: AnisuSubtitleAppearance = AnisuSubtitleAppearance(),
    val playerAppearance: AnisuPlayerAppearance = AnisuPlayerAppearance(),
    val titleLanguage: TitleLanguagePreference = TitleLanguagePreference.ENGLISH,
    val homeRows: List<HomeRowConfig> = DefaultAnisuHomeRows,
    val playback: AnisuPlaybackPreferences = AnisuPlaybackPreferences(),
    val systemAndBackup: AnisuSystemAndBackupSettings = AnisuSystemAndBackupSettings(),
    /** Scales poster card width across Home rows & category grids (0.75f..1.40f). */
    val posterSizeScale: Float = 1.0f,
    /** Scales Home Hero Header height (0.75f..1.35f). */
    val heroHeaderScale: Float = 1.0f,
    /** Extracts active Hero/Details poster color to smoothly tint Home & Details backgrounds. */
    val dynamicPosterBackground: Boolean = true,
    /** Selects Phone home header design (Aura Classic / Spotlight / Showcase Card). */
    val phoneHeaderStyle: PhoneHeaderStyle = PhoneHeaderStyle.AURA_CLASSIC,
    /** Toggles poster titles across poster cards and grids. */
    val showPosterTitles: Boolean = true,
    /** Enables Hikari-inspired soft artwork perimeter glow around posters. */
    val hikariPosterGlow: Boolean = false,
    /** Selects Extensions repository design style. */
    val extensionRepoDesign: ExtensionRepoDesignStyle = ExtensionRepoDesignStyle.COMPACT_HUB,
    /** Global application UI scale factor (0.85f..1.20f). */
    val appUiScale: Float = 1.0f
)

/**
 * Extended metadata populated from TMDB v3 & AniList GraphQL enrichment.
 */
@Serializable
data class MediaTagPercent(
    val name: String,
    val rankPercent: Int,
    val isSpoiler: Boolean = false
)

@Serializable
data class RatingBucketStat(
    val stars: Int,
    val percent: Int
)

@Serializable
data class PopularityRankBadge(
    val rank: Int,
    val label: String,
    val isRatingRank: Boolean
)

@Serializable
data class StaffCredit(
    val id: String,
    val name: String,
    val role: String,
    val department: String,
    val imageUrl: String? = null
)

@Serializable
data class RelatedMediaItem(
    val id: String,
    val title: String,
    val relationLabel: String,
    val formatLabel: String,
    val posterUrl: String? = null,
    val providerId: String = "tmdb",
    val url: String = ""
)

@Serializable
data class StudioCredit(
    val id: String,
    val name: String,
    val logoUrl: String? = null,
    val originCountry: String? = null
)

@Serializable
data class MediaCommentItem(
    val id: String,
    val author: String,
    val avatarColorHex: Long,
    val timeAgo: String,
    val body: String,
    val likes: Int = 0
)

@Serializable
data class TmdbExtendedMediaDetails(
    val tmdbId: Int? = null,
    val contentRating: String? = null,
    val writer: String? = null,
    val director: String? = null,
    val totalRatingsCount: Int = 0,
    val ratingDistribution: List<RatingBucketStat> = emptyList(),
    val popularityRanks: List<PopularityRankBadge> = emptyList(),
    val weightedTags: List<MediaTagPercent> = emptyList(),
    val staff: List<StaffCredit> = emptyList(),
    val productionCrew: List<StaffCredit> = emptyList(),
    val relatedFranchise: List<RelatedMediaItem> = emptyList(),
    val studios: List<StudioCredit> = emptyList(),
    val comments: List<MediaCommentItem> = emptyList(),
    val originalLanguage: String? = null,
    val homepageUrl: String? = null
)

/**
 * Weekly Schedule entry backed by TMDB /tv/on_the_air + /tv/airing_today & AniList airing API.
 */
@Serializable
data class ScheduleAiringItem(
    val id: String,
    val providerId: String,
    val url: String,
    val title: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val episodeNumber: Int,
    val seasonNumber: Int = 1,
    val dayOfWeekIndex: Int, // 0 = Mon .. 6 = Sun
    val airTimeLabel: String,
    val countdownLabel: String,
    val rating: Double? = null,
    val genres: List<String> = emptyList(),
    val isNotified: Boolean = false
)

/**
 * Persisted title subscription for new-episode provider notifications.
 */
@Serializable
data class WatchedTitleNotification(
    val mediaId: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val mediaUrl: String,
    val posterUrl: String? = null,
    val lastKnownEpisodeCount: Int = 0,
    val subscribedAtEpochMs: Long = 0L
)

/**
 * GitHub commit metadata displayed in Aura Glass -> Settings -> Updates.
 */
@Serializable
data class RepoCommitItem(
    val sha: String,
    val message: String,
    val author: String,
    val dateLabel: String
)

/**
 * GitHub release changelog & download count summary.
 */
@Serializable
data class RepoReleaseSummary(
    val tagName: String,
    val title: String,
    val publishedAt: String,
    val downloadCount: Long,
    val addedNotes: List<String> = emptyList(),
    val fixedNotes: List<String> = emptyList(),
    val changedNotes: List<String> = emptyList(),
    val rawBody: String = ""
)

/**
 * Aggregated GitHub repository insights for the Updates screen (commits, changelog, downloads).
 */
@Serializable
data class AppUpdatesOverview(
    val latestVersion: String = "",
    val totalDownloads: Long = 0L,
    val repoStars: Int = 0,
    val repoForks: Int = 0,
    val commits: List<RepoCommitItem> = emptyList(),
    val releases: List<RepoReleaseSummary> = emptyList()
)


@Serializable
data class CastFilmographyItem(
    val tmdbId: Int,
    val title: String,
    val mediaType: String, // "movie" or "tv"
    val year: Int? = null,
    val rating: Double? = null,
    val role: String? = null,
    val department: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val popularity: Double = 0.0
)

@Serializable
data class CastPersonFilmography(
    val tmdbPersonId: Int,
    val name: String,
    val profileUrl: String? = null,
    val knownForDepartment: String? = null,
    val biography: String? = null,
    val birthday: String? = null,
    val placeOfBirth: String? = null,
    val credits: List<CastFilmographyItem> = emptyList()
)
