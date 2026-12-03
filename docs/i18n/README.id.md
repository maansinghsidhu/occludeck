<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Ikon OccluDeck" />
</p>

# OccluDeck

> **Studio flashcard FSRS-5 dengan oklusi otomatis diagram sekali ketuk & Snap-Notes — 100% offline, nol iklan, sumber terbuka.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**ID Paket:** `io.appfactory.occludeck` · **Versi:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="Grafik Fitur OccluDeck" />
</p>

---

## Identitas Visual & Permukaan

OccluDeck dirancang di sekitar sistem visual **Meja Kartu Indeks Taktil** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) yang memadukan **Young Serif**, **IBM Plex Sans**, dan **IBM Plex Mono** (semuanya dibundel offline dengan lisensi SIL OFL):

| Mode Terang — Meja Alabaster Hangat | Mode Gelap — Meja Tinta Grafit | Interaksi Mikro Taktil |
| :--- | :--- | :--- |
| Kartu indeks alabaster hangat (`#FAF7F0`) di atas alas meja (`#EFE9DB`), tinta arsip (`#1E3A5F`), dan garis batas merah tua (`#C81E3A`). | Kartu tinta grafit dalam (`#14161A`) di papan tulis matte (`#0D0F12`) dengan tinta cerah (`#9DB9E0`) dan penanda merah tua (`#FF6B81`). | Balik kartu 3D fisika pegas, bukaan masker merah tua, dan umpan balik haptik tajam pada tombol FSRS (`Ulangi`, `Sulit`, `Bagus`, `Mudah`). |

### Kemampuan Asli Android
- **Widget Ulasan Interaktif Glance (`ReviewWidgetReceiver`)**: Cek kartu jatuh tempo, balik kartu, dan nilai ulasan FSRS langsung dari layar utama.
- **Target Berbagi Android (`ACTION_SEND image/*`)**: Bagikan foto buku, diagram, atau tangkapan layar dari Galeri atau browser langsung ke Studio Oklusi.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Tekan lama ikon peluncur untuk langsung membuka *Belajar jatuh tempo* atau *Diagram baru*.
- **Tangkapan CameraX & Suara Offline**: Foto diagram dengan koreksi perspektif dan latih ingatan lisan bebas genggam dengan pengenalan ucapan lokal.

---

## Fitur Gratis vs. Pro

Penjadwalan FSRS-5, oklusi gambar manual, Markdown/LaTeX, impor/ekspor `.apkg`, dan widget Glance sepenuhnya gratis. Anda dapat mencoba seluruh fitur Pro secara lokal melalui **Langganan & Paket** atau **Pengaturan → Pengembang & Pratinjau**.

| Kemampuan | Gratis | Pro (100% di Perangkat) |
| :--- | :---: | :---: |
| Penjadwal FSRS-5, kurva retensi & peta panas beruntun belajar | Ya | Ya |
| Tangkapan CameraX + Studio oklusi manual (cubit-zoom, Sembunyikan Semua / Satu) | Ya | Ya |
| Markdown penuh + render matematika LaTeX sebaris offline | Ya | Ya |
| Impor/ekspor dua arah Anki `.apkg` & cadangan JSON lokal | Ya | Ya |
| Widget Glance layar utama, Target Berbagi (`image/*`) & Pintasan Aplikasi | Ya | Ya |
| Tema Sistem / Terang / Gelap + aksen dinamis Material You opsional | Ya | Ya |
| Oklusi otomatis diagram sekali ketuk (deteksi label teks otomatis) | — | Ya |
| Snap-Notes ke Kartu Atomik (catatan & papan tulis jadi Tanya-Jawab / Cloze) | — | Ya |
| Pembuat dek massal multi-halaman (1–20 halaman dengan deteksi duplikat) | — | Ya |
| Penilaian suara offline bebas genggam (ucapan lokal & skor kemiripan) | — | Ya |

---

## Jaminan Privasi (`foss` vs. `play`)

| Jaminan | Varian `foss` (F-Droid / IzzyOnDroid / GitHub) | Varian `play` (Google Play) |
| :--- | :--- | :--- |
| **Akses Jaringan** | **Nol izin `INTERNET`** — offline ketat di manifes | **Offline-first** — belajar, OCR, dan FSRS berjalan lokal |
| **Mesin OCR & Visi** | **100% sumber terbuka** Apache-2.0 **Tesseract4Android** (`4.9.0`) | **Google ML Kit Text Recognition v2** terintegrasi di perangkat |
| **Akun & Login** | **Nol akun / nol daftar** (`PlatformAccountAuthRepository`) | **Tanpa wajib daftar** — Google atau Email opsional di Pengaturan |
| **Isolasi Cloud** | Tidak ada — bebas Firebase dan Layanan Google Play | Tenant terisolasi (`occludeck-4ss37`) & Firestore (`occludeck`) + **Hapus Akun** |
| **Iklan & Pelacak** | **Nol iklan, nol SDK, nol analitik** | **Nol iklan, nol SDK, nol analitik** |
| **Kepemilikan Data** | Dek, masker, dan log tetap di Room & DataStore lokal | Penyimpanan lokal utama + ekspor `.apkg`/JSON & sinkronisasi opsional |

---

## Arsitektur Ganda (`foss` vs. `play`)

Dependensi khusus distribusi diisolasi melalui flavor Gradle pada dimensi `distribution` di [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Build Apache-2.0 yang dapat direproduksi untuk **F-Droid**, **IzzyOnDroid**, dan **GitHub Releases** (`Tesseract4Android 4.9.0`, bebas Firebase, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: Menambahkan **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth**, dan **Cloud Firestore** di balik antarmuka `src/main/`, dengan fallback Pratinjau Lokal otomatis bila `google-services.json` tidak ada.

---

## Bangun dari Sumber

Memerlukan **JDK 17** dan **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
