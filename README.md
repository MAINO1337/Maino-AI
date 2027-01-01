# Maino AI

Native Android hybrid AI assistant for the HONOR GFY-LX2, built with Kotlin and Jetpack Compose.

## Architecture direction

Maino AI is designed around interchangeable remote providers, optional verified ChatGPT SIWC integration, and offline local GGUF inference through llama.cpp. No single provider is intended to be mandatory. Provider/model attribution, user-controlled priorities, privacy and cost awareness remain architectural requirements.

The app currently contains the Android scaffold, provider-selection policy, an isolated OpenAI-compatible HTTP transport, and a Room-backed persistent task queue. It is not yet a complete hybrid assistant or autonomous agent.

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
| WorkManager / process-death recovery | Not implemented |
| Provider routing, streaming and fallback | Not implemented |
| Keystore-backed credential persistence / provider settings UI | Not implemented |
| Local llama.cpp / GGUF inference | Not implemented |
| Autonomous agent / GitHub / MCP in-app tools | Not implemented |
| HONOR GFY-LX2 physical-device validation | Not tested |
| Production signing | Not configured |

## Latest verified checkpoint

- Main SHA: `689a89fcc56d916425d728ab4bab90cc5e2f6951`
- PR #22 merged Room persistence foundation.
- Post-merge main CI: run `53208034973`, SUCCESS on the exact main SHA.
- All seven required jobs passed.

| Test level | Executed | Passed | Failed | Skipped |
|---|---:|---:|---:|---:|
| Debug unit | 20 | 20 | 0 | 0 |
| Release unit | 20 | 20 | 0 | 0 |
| Integration | 13 | 13 | 0 | 0 |
| Instrumentation API 26 | 10 | 10 | 0 | 0 |
| Instrumentation API 34 | 10 | 10 | 0 | 0 |
| Instrumentation API 36 | 10 | 10 | 0 | 0 |

Static analysis passed: KtLint, Detekt, Android Lint, debug assembly and release assembly. APK package IDs were verified and the debug APK signature was verified. The release APK is unsigned.

The instrumentation suite currently contains `AppLaunchTest`, `ComposeUiTest`, `RoomDatabaseTest` and `RoomMigrationTest`. WorkManager, DataStore, Keystore, permissions, process-death, offline, provider-switching and local-model tests remain to be added with their actual implementations.

See [PROGRESS.md](PROGRESS.md) for the evidence-based score, test report/artifact IDs, implementation states and next tasks.

## Build and verification

Use JDK 17 and the committed Gradle Wrapper:

```sh
./gradlew --no-daemon ktlintCheck detekt lintDebug assembleDebug assembleRelease
./gradlew --no-daemon testDebugUnitTest testReleaseUnitTest
./gradlew --no-daemon --no-build-cache --rerun-tasks testDebugUnitTest --tests "*IntegrationTest*"
./gradlew --no-daemon connectedDebugAndroidTest
```

GitHub Actions enforces nonzero XML test counts. Emulator instrumentation runs freshly on API 26, 34 and 36. Workflow concurrency uses `cancel-in-progress: false`.

## Security and release limitations

- Never commit OAuth tokens, API keys, signing keys, model credentials or personal data.
- The current provider transport accepts a request-scoped API key and does not persist it.
- Remote endpoints require HTTPS; loopback cleartext is allowed only for tests/development. Redirects are disabled to prevent credential forwarding.
- SIWC remains optional and blocked until official Android callback compatibility is verified.
- Room currently uses schema version 1 with no destructive fallback. Future schema upgrades require explicit migrations and migration tests.
- The debug APK uses the standard debug signing key. The release APK is unsigned. Neither artifact is a production release.
- CI success does not prove compatibility on the physical HONOR GFY-LX2 Android 14 device.

## Next priorities

1. HIGH — WorkManager-backed queue execution, retry/constraints and process-death/reboot recovery.
2. MEDIUM — Provider interfaces, capability-aware routing, streaming/cancellation, secure credentials and fallback.
3. LOW — GGUF discovery/validation and llama.cpp local inference.
