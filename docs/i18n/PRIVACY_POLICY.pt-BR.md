# OccluDeck — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.occludeck`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Estudo e OCR no Dispositivo Primeiro
O agendamento FSRS-5, a edição de máscaras de Oclusão de Imagem, a auto-oclusão de diagramas, o Snap-Notes e a avaliação por voz offline rodam **100% no seu dispositivo**. Seus diagramas, fotos, máscaras e histórico nunca saem do aparelho a menos que você ative a sincronização opcional.

## 2. Zero Anúncios e Zero Rastreadores
OccluDeck não contém **nenhum SDK de anúncios**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação `foss` de código aberto (F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`** e usa OCR **Tesseract4Android** (Apache-2.0). Baralhos, mídias e registros permanecem apenas no Room e DataStore locais.

## 4. Sincronização Opcional na Nuvem (Variante `play`)
O login é estritamente opcional. A versão da Google Play usa **ML Kit Text Recognition v2** integrado no dispositivo. Se optar por entrar com Google ou E-mail em **Ajustes → Conta e Sincronização na Nuvem**, apenas seus backups de baralhos serão sincronizados com seu espaço isolado (`occludeck-4ss37` / Firestore `occludeck`). Você pode sair ou excluir sua conta e dados em **Ajustes**.

## 5. Propriedade e Portabilidade de Dados
Você mantém controle total dos seus dados a qualquer momento:
- Exporte e importe baralhos padrão **Anki `.apkg`** de forma bidirecional sem aprisionamento.
- Exporte ou restaure backups completos em **JSON** diretamente em **Ajustes**.
- Exclua permanentemente sua conta local ou na nuvem dentro do aplicativo.
