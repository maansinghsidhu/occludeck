# OccluDeck — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.occludeck`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Belajar & OCR di Perangkat Utama
Penjadwalan FSRS-5, penyuntingan masker Oklusi Gambar, oklusi otomatis diagram, ekstraksi Snap-Notes, dan penilaian suara offline berjalan **100% di perangkat Anda**. Diagram buku teks, foto kuliah, masker, dan riwayat belajar tidak pernah meninggalkan ponsel kecuali Anda mengaktifkan sinkronisasi cloud opsional.

## 2. Nol Iklan & Nol Pelacak
OccluDeck **tidak memuat SDK iklan**, **tidak ada analitik perilaku**, dan **tidak ada pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`** dan menggunakan **Tesseract4Android** OCR (Apache-2.0). Dek, media, dan log ulasan tetap berada secara eksklusif di penyimpanan lokal Room dan DataStore.

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Masuk akun bersifat sepenuhnya opsional. Build Google Play memakai **Google ML Kit Text Recognition v2** bawaan di perangkat dan default ke penyimpanan lokal offline. Jika Anda memilih masuk dengan Google atau Email di **Pengaturan → Akun & Sinkronisasi Cloud**, hanya cuplikan cadangan dek yang disinkronkan ke ruang cloud terisolasi Anda (`occludeck-4ss37` / Firestore `occludeck`). Anda dapat keluar atau menghapus permanen akun serta data dari **Pengaturan**.

## 5. Kepemilikan & Portabilitas Data
Anda memegang kendali penuh atas materi belajar kapan saja:
- Ekspor dan impor dek standar **Anki `.apkg`** dua arah tanpa penguncian.
- Ekspor atau pulihkan cadangan **JSON** lokal lengkap langsung dari **Pengaturan**.
- Hapus data lokal atau hapus akun cloud secara permanen langsung di dalam aplikasi.
