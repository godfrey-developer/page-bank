# Page Bank

**Page Bank** is a native Android bookmarking app (Kotlin + Jetpack Compose + Material 3 + Room) built for saving links from **YouTube**, **TikTok**, **Instagram**, and the web with rich previews and effortless sharing to other users.

## Download & Install (Android 8.0+)

- **Direct APK Download**: [PageBank-v1.0.0-debug.apk (17 MB)](https://github.com/godfrey-developer/page-bank/raw/apk/PageBank-v1.0.0-debug.apk)
- **GitHub Download Page**: [View `apk` branch](https://github.com/godfrey-developer/page-bank/tree/apk)

Tap the link on your Android phone, open the downloaded APK, and allow *Install unknown apps* if prompted.

## Features

- **Share-Sheet Capture**: Tap **Share → Page Bank** directly from YouTube, TikTok, Instagram, or any browser (`ACTION_SEND`). Automatically extracts URLs even from messy share captions.
- **Rich Link Previews**:
  - **YouTube** videos & Shorts via YouTube oEmbed + HD thumbnail fallback.
  - **TikTok** videos (including `vm.tiktok.com` / `vt.tiktok.com` redirects) via TikTok oEmbed + OpenGraph fallback.
  - **Instagram** Reels & Posts via OpenGraph metadata with stylized fallback cards when Instagram limits unauthenticated scraping.
  - **Web links** via OpenGraph & Twitter card tags.
- **Offline-First Storage**: Room database (`page_bank.db`) stores all bookmarks, notes, favorites, and collections locally.
- **Share Links With Other Users**:
  - Formatted message + link share sheet (WhatsApp, Telegram, SMS, Email, DMs) with optional personal note toggle.
  - Direct URL share or clipboard copy.
  - **Page Bank direct-save deep links** (`pagebank://save?...`) for sharing straight into another Page Bank user's vault.
  - **Share Collection** digest for sending a numbered list of links in one tap.
- **Collections, Search & Layouts**: Filter by platform (`All`, `YouTube`, `TikTok`, `Instagram`, `Web`), search across titles/creators/notes/URLs, switch between rich **List** and **2-column Grid** views, star **Favorites**, and export/import JSON backups.
- **Light & Dark Themes**: Warm editorial Material 3 palette with custom adaptive launcher icon.

## Project Structure

```
app/src/main/java/com/pagebank/app/
├── PageBankApp.kt
├── MainActivity.kt               # Share intent & deep-link receiver
├── data/
│   ├── local/                    # Room DAO & database
│   ├── model/                    # BookmarkEntity, enums, collections
│   ├── remote/LinkPreviewFetcher.kt
│   ├── repository/BookmarkRepository.kt
│   └── util/                     # UrlExtractor & ShareHelper
└── ui/
    ├── MainViewModel.kt
    ├── PageBankScreen.kt
    ├── components/               # Preview media, cards, modal sheets
    └── theme/Theme.kt
```

## Build & Install

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
