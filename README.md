# Pages Bank

**Pages Bank** is a native Android bookmarking app (Kotlin + Jetpack Compose + Material 3 + Room) built for saving links from **YouTube**, **TikTok**, **Instagram**, and the web with rich previews and effortless sharing to other users.

## Download & Install (Android 8.0+)

- **Direct APK Download**: [PageBank-v1.2.3-debug.apk](https://github.com/godfrey-developer/page-bank/raw/apk/PageBank-v1.2.3-debug.apk)
- **GitHub Download Page**: [View `apk` branch](https://github.com/godfrey-developer/page-bank/tree/apk)

Tap the link on your Android phone, open the downloaded APK, and allow *Install unknown apps* if prompted.

## Features

- **Animated Splash Screen**: Android 12+ system splash screen plus an animated **Pages Bank** launch screen.
- **How to Use Guide**: Interactive 7-step onboarding walkthrough on first launch (including QR code sharing/scanning and camera text-link OCR), always re-openable via the **?** icon or **Tools → How to Use**.
- **6-Digit PIN & Fingerprint Lock**: Strictly 6-digit numbers-only PIN protection (salted SHA-256) with native Android biometric/fingerprint unlock (`BiometricPrompt`), numeric keypad, **Auto-Lock Delay** (`Now`, `1m`, `5m`, `15m`), **`FLAG_SECURE` Recents/screenshot privacy**, and a quick Lock button.
- **QR Code Sharing, Scanner & Text Link OCR**:
  - Convert any saved link into a scannable QR code (`Direct Link` for any phone camera, or `Pages Bank Save` deep link).
  - **Save to Gallery** (`Pictures/Pages Bank`) or **Share QR Code Image** as a branded PNG card.
  - **Scan QR Code** right inside Pages Bank using the live CameraX + ZXing scanner (with flashlight) or **Scan from Gallery**.
  - **Scan Text Link (Camera OCR)**: Point your camera at a printed or on-screen URL (poster, laptop, TV, book, or Gallery screenshot) powered by offline **ML Kit Text Recognition**, pause to pick detected links, and save in one tap.
- **Dynamic Website Filter Pills**: Always shows **YouTube**, **TikTok**, and **Instagram** counts, and **automatically detects any other website** you save (e.g., Reddit, X, Facebook, GitHub, Android) with live counts grouping subdomains together.
- **Share-Sheet Capture**: Tap **Share → Pages Bank** directly from YouTube, TikTok, Instagram, or any browser (`ACTION_SEND`). Automatically extracts URLs even from messy share captions.
- **Rich Link Previews**:
  - **YouTube** videos & Shorts via YouTube oEmbed + HD thumbnail fallback.
  - **TikTok** videos (including `vm.tiktok.com` / `vt.tiktok.com` redirects) via TikTok oEmbed + OpenGraph fallback.
  - **Instagram** Reels & Posts via OpenGraph metadata with stylized fallback cards when Instagram limits unauthenticated scraping.
  - **Web links** via OpenGraph & Twitter card tags.
- **Offline-First Storage**: Room database (`page_bank.db`) stores all bookmarks, notes, favorites, and collections locally.
- **Share Links With Other Users**:
  - Formatted message + link share sheet (WhatsApp, Telegram, SMS, Email, DMs) with optional personal note toggle.
  - Direct URL share or clipboard copy.
  - **Pages Bank direct-save deep links** (`pagebank://save?...`) for sharing straight into another Pages Bank user's vault.
  - **Share Collection** digest for sending a numbered list of links in one tap.
- **Collections, Search & Layouts**: Search across titles/creators/websites/notes/URLs, switch between rich **List** and **2-column Grid** views, star **Favorites**, and export/import JSON backups.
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
