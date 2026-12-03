<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Ícone do OccluDeck" />
</p>

# OccluDeck

> **Estúdio de flashcards FSRS-5 com auto-oclusão de diagramas em um toque e Snap-Notes — 100% offline, zero anúncios, código aberto.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**ID do pacote:** `io.appfactory.occludeck` · **Versão:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="Imagem de destaque do OccluDeck" />
</p>

---

## Identidade Visual e Superfícies

O OccluDeck é construído em torno do sistema visual **Mesa Tátil de Fichas** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)), combinando **Young Serif**, **IBM Plex Sans** e **IBM Plex Mono** (empacotadas offline sob licença SIL OFL):

| Modo Claro — Mesa Alabastro Quente | Modo Escuro — Mesa Grafite-Tinta | Microinterações Táteis |
| :--- | :--- | :--- |
| Fichas alabastro quente (`#FAF7F0`) sobre mata-borrão (`#EFE9DB`), tinta de arquivo (`#1E3A5F`) e pautas com margem carmesim (`#C81E3A`). | Cartões grafite-tinta profundo (`#14161A`) sobre lousa fosca (`#0D0F12`) com tinta luminosa (`#9DB9E0`) e carmesim marcador (`#FF6B81`). | Viradas 3D com física de mola, revelação de máscaras carmesim e retorno tátil preciso nos botões FSRS (`De novo`, `Difícil`, `Bom`, `Fácil`). |

### Superpoderes Nativos do Android
- **Widget Interativo Glance (`ReviewWidgetReceiver`)**: Confira pendências, vire cartões e avalie revisões FSRS direto da tela inicial.
- **Alvo de Compartilhamento Android (`ACTION_SEND image/*`)**: Compartilhe qualquer foto de livro, diagrama ou captura para o Estúdio de Oclusão.
- **Atalhos Estáticos (`shortcuts.xml`)**: Pressione e segure o ícone para ir direto a *Estudar pendentes* ou *Novo diagrama*.
- **Captura CameraX e Voz Offline**: Fotografe diagramas com correção de perspectiva e pratique recordação por voz local.

---

## Recursos Gratuitos vs. Pro

Agendamento FSRS-5, oclusão manual, Markdown/LaTeX, importação/exportação `.apkg` e o widget Glance são totalmente gratuitos. Avalie todos os recursos Pro localmente em **Assinatura e Plano** ou **Ajustes → Desenvolvedor e Prévia**.

| Capacidade | Grátis | Pro (100% no Dispositivo) |
| :--- | :---: | :---: |
| Agendador FSRS-5, curvas de retenção e mapas de calor de sequência | Sim | Sim |
| Captura CameraX + Estúdio manual de oclusão (pinça-zoom, Ocultar Tudo / Um) | Sim | Sim |
| Markdown completo + renderização LaTeX offline | Sim | Sim |
| Importação/exportação bidirecional Anki `.apkg` e backup JSON local | Sim | Sim |
| Widget Glance, alvo de compartilhamento (`image/*`) e atalhos | Sim | Sim |
| Tema Sistema / Claro / Escuro + destaque dinâmico Material You opcional | Sim | Sim |
| Auto-oclusão de diagramas em um toque (detecção de rótulos de texto) | — | Sim |
| Snap-Notes para Cartões Atômicos (cadernos e quadros para P&R e Lacunas) | — | Sim |
| Construtor em lote multi-páginas (1–20 páginas com detecção de duplicatas) | — | Sim |
| Avaliação por voz offline mãos-livres (voz local e similaridade) | — | Sim |

---

## Garantia de Privacidade (`foss` vs. `play`)

| Garantia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acesso à Rede** | **Zero permissão `INTERNET`** — estritamente offline pelo manifesto | **Offline primeiro** — estudo, OCR e agendamento locais sem rede |
| **Motor OCR e Visão** | **100% código aberto** Apache-2.0 **Tesseract4Android** (`4.9.0`) | **Google ML Kit Text Recognition v2** integrado no dispositivo |
| **Conta e Login** | **Zero conta / zero cadastro** (`PlatformAccountAuthRepository` local) | **Sem cadastro obrigatório** — Google ou E-mail opcional em Ajustes |
| **Isolamento em Nuvem** | Nenhum — sem Firebase nem Google Play Services | Locatário isolado (`occludeck-4ss37`) e BD Firestore (`occludeck`) com **Excluir conta** |
| **Anúncios e Rastreadores** | **Zero anúncios, zero SDKs, zero analítica** | **Zero anúncios, zero SDKs, zero analítica** |
| **Propriedade dos Dados** | Baralhos, máscaras e logs ficam no Room e DataStore locais | Armazenamento local primeiro com exportação `.apkg`/JSON e sync opcional |

---

## Arquitetura Dual (`foss` vs. `play`)

As dependências específicas de distribuição ficam isoladas nos product flavors do Gradle em [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Build reproduzível Apache-2.0 para **F-Droid**, **IzzyOnDroid** e **GitHub Releases** (`Tesseract4Android 4.9.0`, sem Firebase/Play Services, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: Adiciona **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** e **Cloud Firestore** atrás de interfaces `src/main/`, com fallback automático em Prévia Local se faltar `google-services.json`.

---

## Compilar a partir do Código-Fonte

Requer **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
