# Changelog

All notable changes to **Kestrel** are listed here. Newest version on top.

## [0.7.0] - 2026-12-16

### Added
- Added **Kizaku Craft & Engine** (Settings → Kizaku Craft & Engine): one hub for Chroma & Sky Studio, Dock & Interface Forge, Poster Frame Tuner, Detail Stage Designer, Playback HUD Studio, NetTunnel & Privacy, Parallel Vault Engine, Kizaku Circle & Badges and Vault Snapshot Sync.
- Added Chroma & Sky Studio: the bundled sky wallpaper (or a gallery wallpaper) as a global backdrop, Midnight / Daylight / System polarity, OLED black, accent bloom, film grain and launch emblem motion.
- Added Dock & Interface Forge: optional Extensions, IPTV and Music tabs for the navigation dock (hidden by default), tab reordering, 14 icon shapes, nav bar presets, bottom margin and fullscreen immersive mode.
- Added Poster Frame Tuner: live preview of the active provider's first 3 posters, 5 card presets, aspect ratio, 16:9 landscape cards and title line count; Home now follows these settings.
- Added Detail Stage Designer: drag-and-drop layout editor for the Details page buttons and blocks, plus backdrop blur style, scope, source and tint; the Details page renders your saved layout live.
- Added Playback HUD Studio: HUD themes, custom JSON skins, 3-zone touch gestures (brightness / overlay tap / volume), swipe indicators, seek track styles, hold-to-speed-up, MegaSkip, auto-skip rules and per-button HUD placement.
- Added NetTunnel & Privacy: request User-Agent identity, strict TLS verification, encrypted DNS (DoH) with upstream picker, HTTP / SOCKS5 proxy with live latency probe, and Clear Cookies.
- Added Parallel Vault Engine: custom download folder, preferred quality, Wi-Fi only downloads, parallel queue cap, HLS lanes, file split streams, auto-retry of interrupted chunks and a live queue with Pause / Resume / Cancel / Clear Finished.
- Added Kizaku Circle & Badges: equippable user sigil badges, linked tracker chips (AniList, MAL, Simkl, Trakt), Circle Picks with voting and curator notes on Home, and comment voting with spoiler blocks on Details.
- Added Live Signal: edit `live_broadcast.json` on GitHub to show a live message card (with Telegram / Discord buttons) on Home without shipping an update.
- Added Vault Snapshot Sync: selective `.kestrel` backup and full restore of library, repositories, extensions, plugins and settings, multi-format import (`.kestrel`, `.anymex`, `.tachibk`, `.proto.gz`, `.zip`) and private GitHub Gist sync.

### Fixed
- Fixed the CI build failure of the previous Kizaku Craft drop: wrong Coil package imports, missing Details / Download / NetShield members, mismatched Hub and primitive parameters.

## [0.6.1] - 2026-12-14

### Added
- Added Dynamic Poster Background: the Home hero and the Details page now take their colors from the active poster (Settings → Appearance → Layout & UI Style → Details & Hero Customization, also under Theme).
- Added Poster Size (75%–140%) and Header / Hero Size (75%–135%) sliders to resize poster cards and the Home hero banner.
- Added Navigation Bar Size (75%–135%) and a "Big Box sliding effect" for the glass nav bar (Settings → Appearance → Navigation bar).
- Added pull-to-refresh on Home with a smooth Material 3 indicator tinted to the active poster color.
- Added clickable Cast & Staff portraits on Details: open their TMDB profile with every movie, series and anime they worked on, then tap a title to open it.
- Added live Elapsed Time and Estimated Remaining Time (ETA) for Hindi AI Dubbing, in the dub sheet and on the player bar.
- Added the Glass phone shell: full-bleed hero Home, floating glass nav bar (Home / Search / Schedule / Profile), Schedule tab (TMDB weekly airing) and Profile hub with My List.
- Added the streaming-style Details page (cast, staff, tags, ratings, studios, franchise) when Glass is active and Details layout is "Streaming".

### Fixed
- Fixed Hindi AI Dubbing crashes: native crash when stopping or switching dubs, and out-of-memory crashes on low-RAM devices.
- Fixed silent Hindi dub audio on HLS streams.
- Fixed white blobs spilling over characters and faces in Manga translation; text now stays inside the bubble.
- Fixed Manga pages collapsing or jumping while scrolling in the reader.
- Fixed the Manga Translate button being hard to see over white pages.
- Fixed the app freezing for a moment after adding a large repository.

### Improved
- Smoother Manga reading: pages load at screen width with a 5-page look-ahead, for scrolling above 60 FPS.
- Faster Hindi dubbing: voice pack extraction is 5–8x quicker and 5-minute blocks dub in under a minute.
- Cleaner Manga provider browse: one inline search bar next to Back, so the manga grid starts higher.
- Smoother startup and scrolling: repository sync is written to the database in one go, translation setup is deferred, and ambient background animations run on the GPU.

## [0.6.0] - 2026-12-07

- Added Music: a new Music tab for phone and Android TV with search, a full player (queue, shuffle, repeat, sleep timer, lyrics) and a mini player sheet.
- Added offline music: download songs and play them from the Library tab.
- Improved video decoding on devices with weak decoders: the player now retries automatically with a software HEVC fallback and relaxed decoder capabilities.
- Fixed opening CloudStream provider settings while the screen is resuming, and added a text fallback when the web configurator (WebView) is unavailable.
- Improved Android TV: the high refresh rate is re-applied whenever the window regains focus, and Music has its own entry in the TV menu.

## [0.5.0] - 2026-12-06

- Added App UI Editor Studio (Settings → Appearance & Layout): live-edit the Home header, poster cards, top bar and dock with ready-made presets.
- Added a 200% volume booster, "Subtitles on by default", and default Quality / Audio / fallback-language pickers that auto-pick the best matching stream.
- Updated Home and the Glass Dock to follow your Studio layout live (dock height, corner radius, compact mode, custom header).
- Added Studio entries to Settings search and removed the duplicate top bar when the custom Studio header is on.

## [0.4.0] - 2026-12-06

- Added Player UI customization with an on-device Icon Creator Studio: restyle or draw your own icon for every player button.
- Added real-time Watch Party (room code, synced playback, chat, optional self-hosted relay) with a live side panel in the player.
- Redesigned Library, Settings and the dock with the new Liquid Crystal Glass look that follows your active theme.
- Added Watch Party settings page and new player widgets: custom progress bar, brightness/volume sliders, content advisory overlay.

## [Unreleased]

### Added — Liquid-glass dock, poster motion, silkier scrolling
- **New  glass dock** (Home, Manga, Novels, Settings, Library ). Wider pill; a glass lens slides between the icons and stretches like liquid while it moves (spring based, so it runs at the display's native 90/120/144/160 Hz).
- **Poster scroll animation:** posters spring in (fade + scale + rise, tiny stagger) as they scroll into view, and posters sliding under the left/right edge of a row softly shrink and fade. Applied to Home, Manga, Novels, Search and the other poster grids.
- **Silkier scrolling:** longer, smoother fling on Home, Manga, Novels, Library, Search and the "Show all" grid, and the top refresh rate is requested again every time the app returns to the foreground.

## [0.2.1] - 2026-12-02

### Improved — Smooth scrolling while a provider is loading (lag fix 2)
- **No more freezing while browsing titles with a provider active:** all provider / plugin background threads (Dispatchers.IO / Default workers, Rx, plain thread pools, QuickJS scrapers, provider HTTP calls) now run at a lower CPU priority than the UI thread, so scrolling always wins.
- **New rows no longer interrupt scrolling:** catalog rows and feed pages that arrive from providers are held back while you swipe the page or a poster row, and appear the moment the scrolling stops.
- **One shared shimmer animation** for every poster placeholder (it only runs while a placeholder is on screen) instead of one animation per loading poster, and the shimmer no longer allocates a new gradient every frame.
- **Hero trailer pauses when scrolled away:** the trailer player is torn down once the hero banner scrolls off the top.
- **Doubled provider throughput without hurting the UI:** providers loading at once 4 → 8, CloudStream sections per provider 4 → 8, QuickJS scraper VMs 3 → 6, provider HTTP limit 64 → 128 calls (5 → 12 per host) on a separate low-priority pool. Posters keep their own normal-priority downloader.

## [0.2.0] - 2026-12-02

- Added New Dynamic Header for TV Home (Play/Add/Info, pagination dots, 7s auto-trailer); switch via Settings → Customize → TV Home Header Style, with Existing Header kept.
- Improved trailer loading with multi-candidate fallback (12s budget) and fixed trailers/seasons getting dropped during hero enrichment.
- 
### Added — TV Settings & customization
- Big new **TV Settings** area (D-pad friendly): Home Layout, Home Content, Detail Page, Streams, Continue Watching, Poster Card Style, and Player sections.
- **Home layouts** for TV: Modern View (sidebar), Classic View (top bar) and Grid View, plus Auto / Phone / TV device mode.
- **Poster card style**: width presets, corner radius, card depth effect, landscape posters, expand-focused-poster-to-backdrop, autoplay trailer on focus.
- **Detail page options**: episode click behavior, blur unwatched episodes (spoiler shield), episode ratings, auto-play trailers with delay, trailer button, full release date, vertical episode list.
- **Stream result options**: quality & format badges, badge position, provider/addon badge.
- **Continue Watching options**: show/hide, episode thumbnails, blur unwatched, sort order, style.
- **Player upgrades**: new TV player HUD and Cinema HUD, loading overlay, pause overlay, OSD clock, decoder priority, auto frame-rate, Dolby Vision mode.
- **Appearance**: theme presets, app font, app language, TV search style, TV settings style.
- **Tools**: built-in TV network speed test, and a "Clear image cache" action.
- **RGB565 image decoding** option (uses about half the RAM for posters on weak TVs).

### Improved — Performance (lag fix)
- **Browse lag fix (phone Home):** posters now load through their own network dispatcher (they no longer queue behind provider / catalog requests), provider scraping runs at a lower thread priority than the UI, rows are separate skipping composables, and the next posters of each row are pre-loaded just before they scroll into view.
- **Poster load animation:** shimmer placeholder while a poster loads, smooth fade-in with a small settle zoom when it arrives (already-cached posters appear instantly), and shimmering skeleton rows instead of a spinner while the first rows load.
- Release build now uses **R8 + resource shrinking + a baseline profile**, so the app feels much smoother than the old debug-like build.
- Home screen: catalog rows load in small batches, stable list keys, no per-card animation overhead, smoother hero parallax.
- Plugin/extension lists are throttled and decoded off the main thread (no more freezes while installing plugins).
- Settings screen: stable plugin keys and fewer recompositions.
- Image cache increased to **250 MB** and Coil can reuse already cached bitmaps.

### Changed — Builds & updates
- Updates now install **over the old app** (no uninstall needed). A private signing key is read from GitHub Secrets, and the version number goes up automatically on every GitHub build.
- Repository layout: all modules (`core`, `domain`, `data`, `plugin-host`, `feature-*`) now live inside the `app/` folder. Gradle files stay in the repo root.
- CI now builds both **Release** (recommended) and Debug APKs for 32-bit (armeabi-v7a) and 64-bit (arm64-v8a).

> **Note for users:** if your current install was signed with the old key, uninstall once, install this version, and every later update will install normally over it.

## [0.1.0] - Initial version
- First Kestrel release (phone + TV, Manga, plugins, providers).
