# AuraSound

Aplikasi pemutar audio Android bergaya **Oceanic Teal & Sunset Coral** yang berjalan **100% lokal di perangkat** tanpa server VPS eksternal.

## Arsitektur
- **`core-go/`**: Modul Go (`gomobile bind` → `auracore.aar`) untuk pencarian musik, penyimpanan lokal (Favorit, Riwayat, Playlist), serta *loopback HTTP proxy*.
- **`android-app/`**: Aplikasi Android (Kotlin + Jetpack Compose + Media3 ExoPlayer + NewPipeExtractor) untuk pemutaran audio *background* & *screen-off*, visualizer waveform animasi, equalizer, dan *sleep timer*.

## Cara Build
1. Build Go Core AAR:
   ```bash
   cd core-go
   gomobile bind -ldflags="-s -w" -target=android/arm64,android/arm -androidapi 24 -o ../android-app/app/libs/auracore.aar .
   ```
2. Build Android APK:
   ```bash
   cd android-app
   gradle assembleDebug
   ```
   *(Untuk `assembleRelease`, siapkan keystore `app/aurasound-release.jks` terlebih dahulu.)*
