# Module: DOWNLOADS

## What It Does
Full offline download pipeline for music and video. Supports Opus/WebM (YouTube), AAC/MP4, FLAC from configured sources, HLS/DASH offline packages. Tags all files with artwork, metadata, and embedded lyrics. Exports to public Music folder.

## Files
- `download/Downloader.kt` — Range-based chunked HTTP download (2MB chunks to defeat YouTube throttling)
- `download/Downloads.kt` — Download state tracker (active queue + completed map)
- `download/DownloadSession.kt` — Per-download session lifecycle
- `download/DownloadService.kt` — Foreground service for background downloads
- `download/DownloadStore.kt` — File system management
- `download/MediaTagger.kt` — Dispatches to format-specific tagger
- `download/FlacTagger.kt` — FLAC metadata + artwork embedding
- `download/Mp4Tagger.kt` + `Mp4Boxes.kt` + `Mp4Sidx.kt` — AAC/M4A metadata
- `download/WebmTagger.kt` — Opus/WebM metadata
- `download/LyricsTag.kt` — Embeds LRC lyrics into downloaded files
- `download/OfflineHls.kt` — HLS offline package download
- `download/OfflineDash.kt` — DASH offline package download
- `download/ManifestFile.kt` — Manifest handling for HLS/DASH

## Features

| Feature | Status |
|---|---|
| Download to device (Opus/WebM YouTube) | ✅ Complete |
| Download high-quality AAC/FLAC from sources | ✅ Complete |
| HLS offline download | ✅ Complete |
| DASH offline download | ✅ Complete |
| Quality tiers: Standard/High/Lossless | ✅ Complete |
| Artwork embedded in files | ✅ Complete |
| ID3/metadata tagging (MP4, FLAC, WebM) | ✅ Complete |
| Lyrics embedded in downloads | ✅ Complete |
| Export to public Music/AuraMusic folder | ✅ Complete |
| WiFi-only downloads (default on) | ✅ Complete |
| Download manager sheet (progress) | ✅ Complete |
| Cancel individual downloads | ✅ Complete |
| Auto-resume on failure | ✅ Partial |
| Concurrent download limit | ✅ (sequential, by design) |
| Offline playback of downloaded files | ✅ Complete |
| Local music scanner (MediaStore) | ✅ Complete |

## Performance
- 2MB chunk strategy avoids YouTube rate throttling (measured 5.7 MB/s vs 15 kB/s continuous)
- Sequential by design — no temp file overhead from parallel chunks

## Bugs / Issues
- No clear UI indication when WiFi-only blocks a download while on cellular
- Downloaded files in public folder are visible to other music apps (intentional, but could confuse users)
- Resume on failure is partial — full re-download triggered for DASH/HLS

## Score: 9/10
One of the best-implemented modules. The chunked download strategy, format tagging pipeline, and lyrics embedding are production-quality.
