# Pocketwatch — Personal Media Diary

*"Your life, in media."*

A private, local-first native Android application built with Kotlin, Jetpack Compose, Material 3, Room, Hilt, Retrofit, Coil, DataStore, and WorkManager.

## Setup & API Credentials

Never hardcode API secrets in source code. Configure credentials in `local.properties` (see `local.properties.example`) or in-app under **Profile → Settings → External API Configuration**:

- **TMDB (Movies & TV):** Set `TMDB_API_KEY=<your_v3_api_key>`.
- **MusicBrainz & Cover Art Archive (Music):** Public API; Pocketwatch sends a compliant `User-Agent` header and enforces a 1 req/sec rate limit automatically.
- **Google Books (Books):** Works with or without an API key; optionally set `GOOGLE_BOOKS_API_KEY=<your_key>`.
- **IGDB (Video Games):** Requires Twitch OAuth credentials, which must **not** be embedded in the Android APK. Deploy a lightweight backend proxy exposing `GET /games/search?q=...` and `GET /games/{id}` and set `IGDB_PROXY_BASE_URL=https://your-proxy.example.com/`.

## Opening & Building

Open `/home/shafin/.gemini/antigravity/scratch/pocketwatch` in Android Studio (Ladybug or newer) with JDK 17+ and Android SDK 35, then sync Gradle and run on an emulator or device (`minSdk = 26`, `targetSdk = 35`).
