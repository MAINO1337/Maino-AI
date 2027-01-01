# Maino AI

Native Android hybrid AI assistant for the HONOR GFY-LX2, built with Kotlin and Jetpack Compose.

## Long-term identity

Maino AI is being developed toward an independent intelligence platform and, ultimately, a proprietary foundation model with its own architecture, tokenizer, training pipeline and model weights. ChatGPT, Gemini, Claude, Grok, Meta AI and open-weight models are intended to be optional teachers or specialist providers—not Maino's permanent identity.

External model output is a research lead, never trusted knowledge by itself. Knowledge admission must require independently retrieved, trusted-source evidence, source provenance, content integrity and reproducible verification. The current knowledge admission policy is a metadata gate; independent source retrieval and semantic claim verification are not yet implemented.

## Architecture direction

The app is designed around interchangeable remote providers, optional verified ChatGPT SIWC integration, and offline local GGUF inference through llama.cpp. No single provider is intended to be mandatory. Provider/model attribution, user-controlled priorities, privacy and cost awareness remain architectural requirements.

Maino owns its memory, personality profiles, learning records, tool registry and execution history independently of the active model. Cloud storage adapters (including Dropbox and OneDrive) will provide synchronisation and backup, not substitute for the local source of truth.

## Current verified implementation

| Area | Status |
|---|---|
| Native Android / Jetpack Compose | Implemented |
| Gradle Wrapper, version catalog, KtLint, Detekt and Android Lint | CI-verified |
| Provider-selection policy | Implemented and unit-tested |
| OpenAI-compatible HTTP transport | Implemented; non-streaming only |
| Provider HTTP integration tests | 13/13 CI-verified |
| Room task entity, DAO, database and repository | Implemented and CI-verified |
| Dependency-aware queue, priority, atomic claim, retry, checkpoints, cancellation | Implemented and CI-verified |
| File-backed Room persistence / reopen | Instrumentation-tested |
| Room schema v1 / MigrationTestHelper data preservation | Instrumentation-tested; no earlier schema version exists to migrate |
| Trusted-source knowledge admission metadata gate | Implemented and unit-tested; source retrieval/content verification still missing |
| Selectable conversation personalities | Implemented in this branch; CI verification pending |
| Personality prompt composer | Implemented in this branch; not yet wired into a live chat-generation flow |
| WorkManager / process-death recovery | Not implemented |
| Provider routing, streaming and fallback | Not implemented |
| Keystore-backed credential persistence / provider settings UI | Not implemented |
| Local llama.cpp / GGUF inference | Not implemented |
| Autonomous agent / GitHub / MCP in-app tools | Not implemented |
| HONOR GFY-LX2 physical-device validation | Not tested |
| Production signing | Not configured |

## Personality system

The initial user-selectable profiles are Natural, Friendly, Direct, Professional, Analytical, Witty, Creative and Technical. The selection is persisted with Preferences DataStore. Each profile has a separate system-instruction style, while shared guidance preserves factual honesty and prevents the assistant from claiming human identity or fabricated experiences.

The personality prompt composer is a tested foundation. It must be connected to the future conversation orchestration layer before it can influence live model responses.

## Release policy

No APK will be published as a release or distributed for user testing until the complete operational test-readiness gate in PROGRESS.md reaches 100%. GitHub Actions APK outputs are CI verification artifacts only; they are not releases. The app must first provide a working end-to-end chat flow, selectable and active personalities, persistent memory, provider routing/fallback, trusted-source learning, offline capability, security controls and the required automated and physical-device validation.

## Latest verified checkpoint

- Main SHA: 7f69185ba160894f761601bb6ed63c081c9771cf
- Latest main CI: run 53211692265, SUCCESS on the exact SHA.
- All seven required jobs passed.

| Test level | Executed | Passed | Failed | Skipped |
|---|---:|---:|---:|---:|
| Debug unit | 29 | 29 | 0 | 0 |
| Release unit | 29 | 29 | 0 | 0 |
| Integration | 13 | 13 | 0 | 0 |
| Instrumentation API 26 | 10 | 10 | 0 | 0 |
| Instrumentation API 34 | 10 | 10 | 0 | 0 |
| Instrumentation API 36 | 10 | 10 | 0 | 0 |

Static analysis passed: KtLint, Detekt, Android Lint, debug assembly and release assembly. APK package IDs were verified and the debug APK signature was verified. The release APK is unsigned.

The instrumentation suite currently contains AppLaunchTest, ComposeUiTest, RoomDatabaseTest and RoomMigrationTest. WorkManager, DataStore, Keystore, permissions, process-death, offline, provider-switching and local-model tests remain to be added with their actual implementations.

See PROGRESS.md for the evidence-based score, progress dashboards, test report/artifact IDs, implementation states and next tasks.

## Build and verification

Use JDK 17 and the committed Gradle Wrapper:

- ./gradlew --no-daemon ktlintCheck detekt lintDebug assembleDebug assembleRelease
- ./gradlew --no-daemon testDebugUnitTest testReleaseUnitTest
- ./gradlew --no-daemon --no-build-cache --rerun-tasks testDebugUnitTest --tests "*IntegrationTest*"
- ./gradlew --no-daemon connectedDebugAndroidTest

GitHub Actions enforces nonzero XML test counts. Emulator instrumentation runs freshly on API 26, 34 and 36. Workflow concurrency uses cancel-in-progress: false.

## Security and release limitations

- Never commit OAuth tokens, API keys, signing keys, model credentials or personal data.
- The current provider transport accepts a request-scoped API key and does not persist it.
- Remote endpoints require HTTPS; loopback cleartext is allowed only for tests/development. Redirects are disabled to prevent credential forwarding.
- SIWC remains optional and blocked until official Android callback compatibility is verified.
- Room currently uses schema version 1 with no destructive fallback. Future schema upgrades require explicit migrations and migration tests.
- The debug APK uses the standard debug signing key. The release APK is unsigned. Neither artifact is a production release.
- CI success does not prove compatibility on the physical HONOR GFY-LX2 Android 14 device.

## Next priorities

1. HIGH — Finish and verify the selectable personality system, then wire personality instructions into a real conversation orchestration flow.
2. MEDIUM — WorkManager-backed queue execution, retry/constraints and process-death/reboot recovery.
3. LOW — Implement trusted-source retrieval and evidence verification before any external-model knowledge can enter durable knowledge or training datasets.
