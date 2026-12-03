# OccluDeck — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.occludeck`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Estudio y OCR en el Dispositivo Primero
La planificación FSRS-5, la edición de máscaras de Oclusión de Imágenes, la auto-oclusión de diagramas, la extracción Snap-Notes y la calificación por voz sin conexión se ejecutan **100 % en tu dispositivo**. Tus diagramas, fotos de clase, máscaras e historial nunca salen del teléfono salvo que actives la sincronización opcional.

## 2. Cero Anuncios y Cero Rastreadores
OccluDeck no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación `foss` de código abierto (F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`** y utiliza **Tesseract4Android** OCR (Apache-2.0). Mazos, medios y registros permanecen exclusivamente en almacenamiento local Room y DataStore.

## 4. Sincronización Opcional en la Nube (Variante `play`)
El inicio de sesión es estrictamente opcional. La versión de Google Play usa **ML Kit Text Recognition v2** local integrado. Si eliges iniciar sesión con Google o Correo en **Ajustes → Cuenta y Sincronización en la Nube**, solo tus copias de mazos se sincronizan con tu espacio aislado (`occludeck-4ss37` / Firestore `occludeck`). Puedes cerrar sesión o eliminar tu cuenta y datos permanentemente desde **Ajustes**.

## 5. Propiedad y Portabilidad de Datos
Conservas el control total sobre tus materiales en todo momento:
- Exporta e importa mazos estándar **Anki `.apkg`** de forma bidireccional sin ataduras.
- Exporta o restaura copias completas en **JSON** directamente desde **Ajustes**.
- Elimina permanentemente tu cuenta local o en la nube desde la propia app.
