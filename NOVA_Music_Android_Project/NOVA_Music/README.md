# NOVA Music (Android)

An offline-first Android music-player starter for Android 6.0+.

## Included
- Scans local device audio using Android MediaStore
- Search by title, artist, or album
- Favourite filter (session-only in this starter)
- Queue playback, play/pause, previous/next
- Media3 `MediaSessionService` for background playback and Android lock-screen/notification media controls
- No account, server, streaming service, or network permission required for playback

## Important
This is a functional starter, not a finished commercial-grade player. Album-art rendering, persistent playlists/favourites, equalizer, lyrics, sleep timer, crossfade, and polished artwork/now-playing visualisations are not implemented yet. Background playback is implemented through a media session service; Android/Samsung battery restrictions can still affect long-running background apps, so allow background activity if One UI prompts you.

## Build
Requires JDK 17, Android SDK platform 35/build-tools, and Gradle 8.9. Open this folder in Android Studio and build `:app:assembleDebug`, or run `gradle assembleDebug` from this directory if Gradle and the Android SDK are already installed. First build downloads Gradle dependencies; after that, normal playback is offline.

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.
