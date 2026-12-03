<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="OccluDeck Simgesi" />
</p>

# OccluDeck

> **Tek dokunuşla diyagram otomatik gizleme ve Snap-Notes FSRS-5 bilgi kartı stüdyosu — %100 çevrimdışı, sıfır reklam, açık kaynak.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**Paket Kimliği:** `io.appfactory.occludeck` · **Sürüm:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Yığın:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck Tanıtım Görseli" />
</p>

---

## Görsel Kimlik ve Yüzeyler

OccluDeck, **Young Serif**, **IBM Plex Sans** ve **IBM Plex Mono** yazı tiplerini (tamamı SIL OFL ile çevrimdışı gömülü) birleştiren **Dokunsal Fiş Masası** tasarım sistemi ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) üzerine kurulmuştur:

| Açık Mod — Sıcak Kaymak Taşı Masa | Koyu Mod — Grafit Mürekkep Masa | Dokunsal Mikro Etkileşimler |
| :--- | :--- | :--- |
| Masa sümeni (`#EFE9DB`) üzerinde sıcak kaymak taşı fişler (`#FAF7F0`), arşiv mürekkebi (`#1E3A5F`) ve koyu kırmızı kenar çizgili satırlar (`#C81E3A`). | Mat karatahta (`#0D0F12`) üzerinde derin grafit kartlar (`#14161A`), parlak mürekkep (`#9DB9E0`) ve vurgulu koyu kırmızı (`#FF6B81`). | Yay fizikli 3D kart çevirme, koyu kırmızı maske açma animasyonu ve FSRS düğmelerinde (`Tekrar`, `Zor`, `İyi`, `Kolay`) net dokunsal geri bildirim. |

### Yerel Android Süper Güçleri
- **Etkileşimli Glance İnceleme Widget'ı (`ReviewWidgetReceiver`)**: Doğrudan ana ekrandan bekleyen kart sayısını görün, kartları çevirin ve FSRS puanlayın.
- **Android Paylaşım Hedefi (`ACTION_SEND image/*`)**: Galeri, tarayıcı veya mesajlaşma uygulamalarından herhangi bir ders fotoğrafını veya ekran görüntüsünü doğrudan Görsel Gizleme Stüdyosuna paylaşın.
- **Statik Uygulama Kısayolları (`shortcuts.xml`)**: Simgeye uzun basarak doğrudan *Bekleyenleri çalış* veya *Yeni diyagram* bölümüne atlayın.
- **CameraX Çekimi ve Çevrimdışı Sesli Hatırlama**: Perspektif düzeltmeli diyagram çekimi ve yerel ses tanıma ile eller serbest konuşarak çalışma.

---

## Ücretsiz ve Pro Özellikler

FSRS-5 zamanlaması, manuel görsel gizleme, Markdown/LaTeX, `.apkg` içe/dışa aktarma ve Glance ana ekran widget'ı tamamen ücretsizdir. Tüm Pro özelliklerini **Abonelik ve Plan** veya **Ayarlar → Geliştirici ve Önizleme** üzerinden yerel olarak deneyebilirsiniz.

| Özellik | Ücretsiz | Pro (%100 Cihazda) |
| :--- | :---: | :---: |
| FSRS-5 aralıklı tekrar zamanlayıcısı, kalıcılık eğrileri ve ısı haritaları | Evet | Evet |
| CameraX çekimi + Manuel gizleme stüdyosu (yakınlaştırma, Tümünü / Birini Gizle) | Evet | Evet |
| Tam Markdown + çevrimdışı satır içi LaTeX matematik işleme | Evet | Evet |
| Çift yönlü Anki `.apkg` içe/dışa aktarma ve yerel JSON yedeği | Evet | Evet |
| Glance ana ekran widget'ı, Paylaşım Hedefi (`image/*`) ve Kısayollar | Evet | Evet |
| Sistem / Açık / Koyu masa teması + isteğe bağlı Material You vurgusu | Evet | Evet |
| Tek dokunuşla otomatik diyagram gizleme (metin etiketi algılama) | — | Evet |
| Snap-Notes ile Atomik Kartlar (defter/tahtadan Soru-Cevap ve Cloze) | — | Evet |
| Çok sayfalı toplu deste oluşturucu (yinelenen kart algılamalı 1–20 sayfa) | — | Evet |
| Eller serbest çevrimdışı sesli hatırlama puanlaması (yerel ses ve benzerlik) | — | Evet |

---

## Gizlilik Garantisi (`foss` ve `play`)

| Garanti | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
| :--- | :--- | :--- |
| **Ağ Erişimi** | **Sıfır `INTERNET` izni** — manifest düzeyinde kesin çevrimdışı | **Önce çevrimdışı** — çalışma, OCR ve FSRS ağ olmadan yerel çalışır |
| **OCR ve Görüntü Motoru** | **%100 açık kaynak** Apache-2.0 **Tesseract4Android** (`4.9.0`) | Cihaz içi gömülü **Google ML Kit Text Recognition v2** |
| **Hesap ve Giriş** | **Hesapsız / kayıtsız** (yalnızca çevrimdışı `PlatformAccountAuthRepository`) | **Zorunlu kayıt yok** — Ayarlar'da isteğe bağlı Google veya E-posta |
| **Bulut Yalıtımı** | Yok — Firebase veya Google Play Hizmetleri içermez | Yalıtılmış kiracı (`occludeck-4ss37`) & Firestore (`occludeck`) + **Hesabı Sil** |
| **Reklam ve İzleme** | **Sıfır reklam, sıfır SDK, sıfır analitik** | **Sıfır reklam, sıfır SDK, sıfır analitik** |
| **Veri Sahipliği** | Desteler, maskeler ve günlükler yerel Room ve DataStore'da kalır | Yerel öncelikli depolama + `.apkg`/JSON dışa aktarma ve isteğe bağlı sync |

---

## Çift Sürüm Mimarisi (`foss` ve `play`)

Dağıtıma özel bağımlılıklar [`app/build.gradle.kts`](../../app/build.gradle.kts) içindeki Gradle ürün varyantlarında kesin olarak ayrılmıştır:

- **`foss` (`app/src/foss/`)**: **F-Droid**, **IzzyOnDroid** ve **GitHub Releases** için yeniden üretilebilir Apache-2.0 derlemesi (`Tesseract4Android 4.9.0`, Firebase yok, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: `src/main/` arayüzlerinin arkasında **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** ve **Cloud Firestore** sunar; `google-services.json` yoksa otomatik Yerel Önizleme'ye geçer.

---

## Kaynaktan Derleme

**JDK 17** ve **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`) gerektirir.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
