<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Icono de OccluDeck" />
</p>

# OccluDeck

> **Estudio de tarjetas FSRS-5 con auto-oclusión de diagramas en un toque y Snap-Notes — 100 % sin conexión, cero anuncios, código abierto.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**ID de paquete:** `io.appfactory.occludeck` · **Versión:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="Gráfico destacado de OccluDeck" />
</p>

---

## Identidad Visual y Superficies

OccluDeck está diseñado en torno a un sistema visual de **Escritorio Táctil de Fichas** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) que combina **Young Serif**, **IBM Plex Sans** e **IBM Plex Mono** (todas incluidas sin conexión bajo licencia SIL OFL):

| Modo Claro — Escritorio Alabastro Cálido | Modo Oscuro — Escritorio Tinta Grafito | Microinteracciones Táctiles |
| :--- | :--- | :--- |
| Fichas alabastro cálido (`#FAF7F0`) sobre un secante sutil (`#EFE9DB`), tinta de archivo (`#1E3A5F`) y líneas pautadas con margen carmesí (`#C81E3A`). | Tarjetas tinta grafito profundo (`#14161A`) sobre pizarra mate (`#0D0F12`) con tinta luminosa (`#9DB9E0`) y carmesí marcador (`#FF6B81`). | Giros 3D físicos por resorte, revelado de máscaras carmesí y respuesta háptica nítida en los botones FSRS (`Otra vez`, `Difícil`, `Bien`, `Fácil`). |

### Superpoderes Nativos de Android
- **Widget Interactivo Glance (`ReviewWidgetReceiver`)**: Consulta pendientes, voltea tarjetas y califica repasos FSRS directamente desde la pantalla de inicio.
- **Destino al Compartir de Android (`ACTION_SEND image/*`)**: Comparte cualquier foto de libro, diagrama o captura desde Galería, navegador o mensajería directo al Estudio de Oclusión.
- **Accesos Directos Estáticos (`shortcuts.xml`)**: Mantén pulsado el icono para ir directo a *Estudiar pendientes* o *Nuevo diagrama*.
- **Captura CameraX y Recuerdo por Voz sin Conexión**: Toma diagramas con corrección de perspectiva y practica recuerdo hablado con reconocimiento de voz local.

---

## Funciones Gratuitas vs. Pro

La planificación FSRS-5, la oclusión manual, Markdown/LaTeX, importación/exportación `.apkg` y el widget Glance son totalmente gratuitos. Puedes probar todas las funciones Pro localmente desde **Suscripción y Plan** o **Ajustes → Desarrollador y Vista Previa**.

| Capacidad | Gratis | Pro (100 % en Dispositivo) |
| :--- | :---: | :---: |
| Planificador FSRS-5, curvas de retención y mapas de calor de racha | Sí | Sí |
| Captura CameraX + Estudio manual de oclusión (pinch-zoom, Ocultar Todo / Uno) | Sí | Sí |
| Markdown completo + renderizado LaTeX en línea sin conexión | Sí | Sí |
| Importación/exportación bidireccional Anki `.apkg` y copia JSON local | Sí | Sí |
| Widget Glance, destino al compartir (`image/*`) y accesos directos | Sí | Sí |
| Tema Sistema / Claro / Oscuro + acento dinámico Material You opcional | Sí | Sí |
| Auto-oclusión de diagramas en un toque (detección de etiquetas de texto) | — | Sí |
| Snap-Notes a Tarjetas Atómicas (cuadernos/pizarras a Q&A y Cloze) | — | Sí |
| Creador por lotes multi-página (1–20 páginas con detección de duplicados) | — | Sí |
| Calificación por voz sin conexión manos libres (voz local y similitud) | — | Sí |

---

## Garantía de Privacidad (`foss` vs. `play`)

| Garantía | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acceso a Red** | **Cero permiso `INTERNET`** — estrictamente sin conexión por manifiesto | **Sin conexión primero** — estudio, OCR y planificación locales sin red |
| **Motor OCR y Visión** | **100 % código abierto** Apache-2.0 **Tesseract4Android** (`4.9.0`) | **Google ML Kit Text Recognition v2** integrado en el dispositivo |
| **Cuenta e Inicio** | **Cero cuenta / cero registro** (`PlatformAccountAuthRepository` local) | **Sin registro obligatorio** — Google o Correo opcional en Ajustes |
| **Aislamiento Cloud** | Ninguno — sin Firebase ni Google Play Services | Inquilino aislado (`occludeck-4ss37`) y BD Firestore (`occludeck`) con **Eliminar cuenta** |
| **Anuncios y Rastreo** | **Cero anuncios, cero SDKs, cero analíticas** | **Cero anuncios, cero SDKs, cero analíticas** |
| **Propiedad de Datos** | Mazos, máscaras y registros en Room y DataStore locales | Almacenamiento local primero con exportación `.apkg`/JSON y respaldo opcional |

---

## Arquitectura Dual (`foss` vs. `play`)

Las dependencias específicas de distribución están aisladas por variantes de Gradle (`distribution`) en [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Compilación reproducible Apache-2.0 para **F-Droid**, **IzzyOnDroid** y **GitHub Releases** (`Tesseract4Android 4.9.0`, sin Firebase/Play Services, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: Añade **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** y **Cloud Firestore** tras interfaces de `src/main/`, con modo vista previa local automático si falta `google-services.json`.

---

## Compilar desde el Código Fuente

Requiere **JDK 17** y **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
