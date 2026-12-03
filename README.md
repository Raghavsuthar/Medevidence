# EvidenceIndia (Android)

Free-to-use, zero-login, retrieval-first clinical question-answering Android application for doctors, residents, and medical students in India.

> **Disclaimer:** For healthcare professionals. Informational only; not a substitute for clinical judgement. Verify before acting.

## Architecture Overview

```text
[ Jetpack Compose UI (Inter + JetBrains Mono, Light/Dark, Adaptive Rail/Bar) ]
        │
        ▼
[ EvidenceViewModel (MVVM + StateFlow) ]
        │
        ├── Deterministic Calculators (21 offline clinical formulas — zero LLM, incl. PHQ-9, GAD-7, AUDIT-C, CIWA-Ar, C-SSRS)
        ├── Local Room SQLite Cache (7-day offline cache, History, Saved Library)
        │   & DataStore Preferences (Theme, Deep Mode, Default Specialty, CME Quiz Progress)
        └── ClinicalEvidenceRepository (Unified Single-Search RAG Pipeline)
                ├── 0. Local SafetyGuardrails (Tele-MANAS 14416 / Harmful refusal)
                ├── 1. Gemini Query Understanding (Firebase AI Logic, JSON Schema)
                ├── 2. Parallel Retrieval (8s timeout/source, partial results ok):
                │       • PubMed (NCBI E-utilities esearch + efetch XML)
                │       • Europe PMC REST API (abstracts + preprint flags)
                │       • ClinicalTrials.gov API v2 (+ CTRI India link-out)
                │       • openFDA Drug Labels & DailyMed SPL API (auto-triggered for detected drugs)
                │       • WHO/ICMR/MoHFW/NCDC/IPS Guidelines (Google Search Grounding)
                ├── 3. SourceReranker (DOI/PMID/NCT dedupe, evidence hierarchy, source diversity)
                ├── 4. Unified Grounded Synthesis (Drug Card, Comparison, Interactions, Pearls, CME Quiz)
                └── 5. CitationValidator (strips uncited claims, audits integrity %, 1× retry)
```

## Configuration & Environment

- **Brand Name**: Change `AppConfig.APP_NAME` in `app/src/main/java/com/example/config/AppConfig.kt` and `app_name` in `app/src/main/res/values/strings.xml`.
- **Gemini AI**: Powered by **Firebase AI Logic** (`Firebase.ai`) with **Firebase App Check** — no client-side `GEMINI_API_KEY` is needed.
- **Optional NCBI Key**: PubMed works keyless (up to 3 req/sec). You can optionally supply `NCBI_API_KEY` in `AppConfig.kt` or via Secrets for higher throughput (10 req/sec).
- **Models**: Default uses `gemini-3.8-flash` for speed; optional **Deep Mode** uses `gemini-4-argon` (auto-falls back to `gemini-3.8-flash` if unavailable).

## Adding a New Clinical Data Source

1. Add the base URL constant to `com.example.config.AppConfig`.
2. Add an entry to `SourceType` in `com.example.domain.model.ClinicalModels.kt`.
3. Create a client in `com.example.data.remote/` returning `List<RetrievedSource>` with authentic metadata and URLs.
4. Register an `async { timedSource(...) }` block inside `ClinicalEvidenceRepository.fetchAllSourcesInParallel(...)`.

## Verification & Unit Tests

Run local JVM unit tests for the programmatic citation validator, citation formatter, source reranker, PubMed XML parser, drug label client, safety guardrails, and all 21 clinical calculators:

```bash
gradle :app:testDebugUnitTest
```
