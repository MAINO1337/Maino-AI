# Maino AI

Native Android AI assistant for the HONOR GFY-LX2, built around a **hybrid, swappable model architecture**:

- **Remote:** interchangeable provider adapters, user-controlled priorities and capability-aware routing (target architecture; not yet fully wired).
- **Optional:** official Sign in with ChatGPT (SIWC), only when account and integration eligibility are verified; it is not the exclusive provider.
- **Offline:** local quantized GGUF inference using llama.cpp (planned; runtime not yet implemented).

Maino AI targets broad lawful subject coverage while respecting applicable law and provider terms. It does not claim unrestricted operation. Provider/model attribution and user-controlled provider selection are required.

## Current implementation status

| Area | Status |
|---|---|
| Native Android / Jetpack Compose scaffold | Implemented |
| Provider-selection policy | Implemented · four unit tests |
| Compose instrumentation | CI-verified · 3 tests freshly executed on each API 26/34/36 emulator |
| CI static/build | KtLint, Detekt, Android Lint, debug and release assembly |
| CI unit tests | Debug and release variants; XML counts enforced |
| CI integration tests | 13 MockWebServer provider-transport tests; fresh XML counts enforced |
| CI emulator matrix | API 26, 34 and 36; XML counts and logcat artifacts |
| CI APK artifacts | Debug APK + unsigned release APK; package IDs checked, debug signature verified |
| OpenAI-compatible HTTP transport | Implemented and CI-verified; non-streaming only |
| App-level provider routing/fallback | Not implemented |
| Remote streaming/SSE | Not implemented |
| Keystore-backed credential storage/UI | Not implemented; transport accepts a request-scoped key |
| Room / durable task queue / WorkManager | Not implemented |
| Local llama.cpp / GGUF runtime | Not implemented |
| Autonomous agent / GitHub / MCP in-app tools | Not implemented |
| HONOR GFY-LX2 physical-device validation | Not tested |
| Production signing | Not configured |

## Build and verification

The repository uses JDK 17, a Gradle version catalog, and the committed Gradle Wrapper pinned to Gradle 8.13. The Wrapper verifies the official Gradle distribution SHA-256 before use.

Run the available build, static and test checks:

```sh
./gradlew --no-daemon ktlintCheck detekt lintDebug assembleDebug assembleRelease
./gradlew --no-daemon testDebugUnitTest testReleaseUnitTest
./gradlew --no-daemon --no-build-cache --rerun-tasks testDebugUnitTest --tests "*IntegrationTest*"
./gradlew --no-daemon connectedDebugAndroidTest
```

GitHub Actions enforces nonzero XML test counts. The latest verified main SHA is `d55e00f1b9bc26cc1eb3f0d43cf2fa283156bcb8`; post-merge run `52981910056` passed all seven CI jobs:

- Debug unit: 17/17; release unit: 17/17.
- Integration: 13/13.
- Instrumentation: API 26 3/3, API 34 3/3, API 36 3/3 (fresh emulator execution on each API).
- Static analysis and build: KtLint, Detekt, Android Lint, debug/release assembly passed.
- APK job: both package IDs verified; debug signature verified; release APK unsigned.

The current instrumentation suite covers application launch and the existing Compose workspace/status cards. It does not yet cover Room, WorkManager, provider switching, local models or agent execution. The integration suite covers the implemented provider HTTP transport; it does not claim streaming, GitHub/MCP or tool-permission coverage.

The CI APK job uploads a debug APK and an unsigned release APK. These artifacts are not production releases.

The target phone is the HONOR GFY-LX2 running Android 14. CI success does not establish physical-device compatibility.

## Security

Never commit OAuth tokens, signing keys, model credentials or personal data. The current provider transport receives its API key per request and does not persist it. Before user-facing provider integration, credentials must be protected using Android Keystore-backed storage. Remote endpoints require HTTPS; the current transport permits cleartext only for loopback test/development endpoints and disables redirects to prevent credential forwarding. SIWC authentication must use a verified official OAuth/OIDC flow. Local inference must remain usable without network access.

See [PROGRESS.md](PROGRESS.md) for the evidence-based score, run IDs, test counts, artifacts and release status.
