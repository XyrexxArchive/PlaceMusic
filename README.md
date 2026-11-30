<div align="center">

<img src="assets/logo.svg" width="120" alt="PlaceMusic logo" />

# PlaceMusic

**Musik buat tempatmu.**

Pemutar musik Android ringan dengan tampilan hitam dominan, Dynamic Island ala iOS,
dan lirik karaoke horizontal. Backend Rust + Kotlin porting dari heast-music.

**PlaceMusic v1.0.0 · Developer · dapskikir**

![Android](https://img.shields.io/badge/Android-8.0%2B-000000?style=flat-square&logo=android&logoColor=7DD3A8)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-000000?style=flat-square&logo=kotlin&logoColor=7DD3A8)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-2024.05-000000?style=flat-square&logo=jetpackcompose&logoColor=7DD3A8)
![Rust](https://img.shields.io/badge/Rust-native%20core-000000?style=flat-square&logo=rust&logoColor=7DD3A8)
![License](https://img.shields.io/badge/License-GPL--3.0-000000?style=flat-square)

</div>

## Tentang

PlaceMusic adalah aplikasi musik Android yang dibangun khusus biar **gak berat di HP low spek**.
Framework dan backend diambil dari arsitektur [heast-music](https://github.com/XyrexxArchive/heast-music):
Rust native core lewat JNI, YouTube Music innertube, NewPipeExtractor untuk stream, dan Media3 ExoPlayer.
UI/UX-nya terinspirasi [SimpMusic](https://github.com/maxrave-dev/SimpMusic) dengan dua tema pilihan.

## Fitur

- **Dua tema:** Midnight Black (hitam dominan, paling enteng) dan Liquid Glass (kaca beku transparan ala SimpMusic)
- **Warna aksen bisa diatur:** 8 preset warna langsung dari Pengaturan
- **Dynamic Island ala iOS:** pil melayang 3 tingkat (kecil → sedang → besar), ketuk buat ganti ukuran
  - Mode in-app: pil di atas layar dalam aplikasi
  - Mode overlay: pil melayang di atas semua aplikasi (butuh izin "Display over other apps")
- **Navbar bawah:** Beranda, Search, Playlist, Pengaturan
- **Beranda super ringan:** cukup satu daftar lagu — tanpa cover playlist, tanpa grid, biar gak berat
- **Lirik karaoke horizontal:** teks putih bergerak perlahan ke kanan per kata, sinkron dengan lagunya
  (mendukung word-by-word timing + line timing dengan distribusi merata)
- Pencarian lagu YouTube Music, radio/automix, antrean, shuffle
- Favorit, riwayat, playlist buatan sendiri (disimpan lokal, tanpa database berat)
- Lirik multi-provider: parser lyra native (Rust) + LRCLIB
- Terjemahan lirik + offset timing
- Mode hemat untuk perangkat kentang
- Notifikasi media, playback background, audio focus (Media3)

## Teknologi

| Lapisan | Teknologi |
| --- | --- |
| UI | Kotlin, Jetpack Compose (Material 3) |
| Player | AndroidX Media3 (ExoPlayer + MediaSessionService) |
| Stream | NewPipeExtractor + Innertube (WEB_REMIX / ANDROID client) |
| Native core | Rust (`place-core`, cdylib + JNI): sanitizer, innertube parser, lyra lyrics, translator, recommendation |
| Jaringan | OkHttp |
| Gambar | Coil |
| Build | Gradle 8.7 (Kotlin DSL), AGP 8.4.2, JDK 17, cargo-ndk |

## Struktur Proyek

```
PlaceMusic/
├── app/                        # Aplikasi Android (Kotlin + Compose)
│   └── src/main/java/com/dapskikir/placemusic/
│       ├── data/               # Backend layer
│       │   ├── lyrics/         #   LrcParser, LyricsRepository (lyra + LRCLIB)
│       │   ├── model/          #   Track, LyricsData, PlaylistInfo
│       │   ├── native/         #   PlaceNativeCore (JNI bridge ke Rust)
│       │   ├── player/         #   PlayerManager (Media3), IslandState
│       │   ├── playlist/       #   Favorit, riwayat, playlist (JSON lokal)
│       │   ├── remote/         #   MusicRepository (innertube + NewPipe), OkHttp
│       │   └── settings/       #   Tema, warna aksen, preferensi
│       ├── service/            # PlaybackService + DynamicIslandOverlay
│       ├── ui/
│       │   ├── components/     # Island, MiniPlayer, KaraokeLyrics, BottomNav...
│       │   ├── navigation/     # PlaceNavHost (Beranda/Search/Playlist/Pengaturan)
│       │   ├── screens/        # Home, Search, Playlist, Settings, Player
│       │   └── theme/          # Midnight Black + Liquid Glass + aksen
│       └── viewmodel/          # MusicViewModel
├── place-core/                 # Rust native core (cdylib)
│   └── src/
│       ├── lib.rs              # JNI bridge
│       ├── innertube.rs        # Parser YouTube Music
│       ├── lyra.rs             # Aggregator lirik multi-provider
│       ├── sanitizer.rs        # Pembersih judul lagu
│       ├── translator.rs       # Payload DeepL
│       └── recommendation.rs   # Ranking (pass-through YTM)
└── .github/workflows/          # CI: build Rust + APK + release otomatis
```

## Build

### Prasyarat

- JDK 17
- Android SDK (compileSdk 34) + NDK 26
- Rust stable + `cargo install cargo-ndk`
- Gradle 8.7 (atau biarkan Android Studio menangani)

### Android Studio

1. Clone repo ini
2. Open di Android Studio
3. Sync Gradle, lalu Run

> Catatan: wrapper jar tidak disertakan di repo. Kalau Android Studio minta,
> jalankan `gradle wrapper --gradle-version 8.7` atau biarkan AS memakai distribusi lokalnya.

### CLI

```bash
# 1. Build native core Rust ke jniLibs
cargo ndk -t arm64-v8a -t armeabi-v7a -o app/src/main/jniLibs build --release --manifest-path place-core/Cargo.toml

# 2. Build APK
gradle assembleRelease
```

Tanpa `.so` Rust pun aplikasi tetap jalan — `PlaceNativeCore` otomatis pakai fallback Kotlin
yang 100% setara. Build Rust cuma bikin parsing lebih cepat.

### Release otomatis

Setiap push ke `main`, GitHub Actions akan:
1. Build `place-core` untuk arm64-v8a + armeabi-v7a (cargo-ndk)
2. Build APK universal + per-ABI
3. Bikin GitHub Release `v1.0.0` dengan semua APK terlampir

## Perbedaan dengan heast-music

| Aspek | heast-music | PlaceMusic |
| --- | --- | --- |
| Tema | Midnight liquid-glass + icy blue | Midnight Black **atau** Liquid Glass, aksen bebas |
| Beranda | Shelf lengkap | Satu list lagu saja (hemat memori) |
| Lirik | Synced + plain + translate | + **karaoke horizontal word-by-word** |
| Dynamic Island | Overlay 3-stage | 3-stage in-app + overlay, bisa dimatikan |
| Bottom nav | Dock glass | Beranda / Search / Playlist / Pengaturan |
| Package | com.xyrcodex.heast | com.dapskikir.placemusic |

## Kredit

- [heast-music](https://github.com/XyrexxArchive/heast-music) — backend & arsitektur asli
- [SimpMusic](https://github.com/maxrave-dev/SimpMusic) — inspirasi UI/UX (tema & lirik)
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)
- [AndroidX Media3](https://developer.android.com/media/media3)
- [LRCLIB](https://lrclib.net) — sumber lirik terbuka
- [Jetpack Compose](https://developer.android.com/compose)

## Lisensi

GNU General Public License v3.0 — lihat [LICENSE](LICENSE).

---

**PlaceMusic v1.0.0** · Developer **dapskikir** · Music for your place
