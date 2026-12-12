# Module: SEARCH & DISCOVERY

## What It Does
Full-text search over YouTube Music catalog with category filters, search history, and persistent results. Explore tab for mood/genre browsing. Home feed with personalized shelves from YouTube Music.

## Files
- `sharedUi/screens/SearchScreen.kt` — Search composable
- `sharedUi/screens/HomeScreen.kt` — Home feed
- `sharedUi/screens/ExploreScreen.kt` — Explore / mood-genre browser
- `sharedUi/screens/DetailScreen.kt` — Album/playlist/artist detail page
- `shared/jvmSharedMain/YtMusicRepository.kt` — All feed/search API calls
- `shared/jvmSharedMain/SearchHistoryEntity.kt` — Search history persistence
- `app/ui/MainViewModel.kt` — Search state, results, library state

## Features

| Feature | Status |
|---|---|
| Full-text search (songs/albums/artists/playlists) | ✅ Complete |
| Category filters (Songs, Albums, Artists, etc.) | ✅ Complete |
| Search history (swipe to delete) | ✅ Complete |
| Auto-focus keyboard on search tab | ✅ Complete |
| Home feed (YouTube Music personalized) | ✅ Complete |
| Pull to refresh | ✅ Complete |
| Infinite scroll pagination | ✅ Complete |
| Explore / mood-genre browsing | ✅ Complete |
| Album / artist / playlist detail pages | ✅ Complete |
| Hold-to-long-press context menu | ✅ Complete |
| Trending / Quick Picks / New For You shelves | ✅ Complete |
| Local music search | ✅ Complete |
| Search requires login | No — anonymous search works |

## Score: 8/10
Solid YouTube Music catalog search. No fuzzy search, voice search, or lyrics-based search natively (the AI Radar handles lyrics search separately). Discovery relies entirely on YouTube Music's algorithm.
