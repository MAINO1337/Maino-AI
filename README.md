# Maino AI

Native Android AI assistant for the HONOR GFY-LX2, built around a **hybrid, swappable model architecture**:

- **Remote:** interchangeable provider adapters, with user-controlled priorities and capability-aware routing.
- **Optional:** official Sign in with ChatGPT (SIWC), only when account and integration eligibility are verified; it is not the exclusive provider.
- **Offline:** local quantized GGUF inference using llama.cpp.

Maino AI targets broad lawful subject coverage while respecting applicable law and provider terms. It does not claim unrestricted operation. Provider/model attribution and user-controlled provider selection are required.

## Current implementation status

| Area | Status |
|---|---|
| Native Android / Jetpack Compose scaffold | Implemented |
| Provider-selection policy | Implemented · four unit tests |
| Compose instrumentation | CI-verified · 9 tests across API 26/34/36 |
| CI static/build | KtLint, Android Lint, debug and release assembly |
| CI unit tests | Debug and release variants; XML counts enforced |
| CI emulator matrix | API 26, 34 and 36; XML counts and logcat artifacts |
| CI APK artifacts | Debug APK + unsigned release APK; package IDs checked, debug signature verified |
| Remote provider transport | In progress on [PR #8](https://github.com/MAINO1337/Maino-AI/pull/8); not merged or verified |
| Remote streaming/SSE | Not implemented |
| Provider credential storage/UI | Not implemented |
| Integration-tests CI job | Not yet configured |
| Detekt | Not configured; toolchain compatibility decision pending |
| Room / durable task queue / WorkManager | Not implemented |
| Local llama.cpp / GGUF runtime | Not implemented |
| Autonomous agent / GitHub / MCP in-app tools | Not implemented |
| HONOR GFY-LX2 physical-device validation | Not tested |
| Production signing | Not configured |

## Build and verification

The repository uses JDK 17, a Gradle version catalog, and the committed Gradle Wrapper pinned to Gradle 8.13. The Wrapper verifies the official Gradle distribution SHA-256 before use.

Run the available build and static checks:

```sh
./gradlew --no-daemon ktlintCheck lintDebug assembleDebug assembleRelease
./gradlew --no-daemon testDebugUnitTest testReleaseUnitTest
./gradlew --no-daemon connectedDebugAndroidTest
```

The GitHub Actions emulator matrix executes fresh instrumentation tests on API 26, 34 and 36. The current suite verifies application launch and the existing Compose workspace/status cards; it does not yet cover Room, WorkManager, providers, local models or agent execution.

The CI APK job uploads a debug APK and an unsigned release APK. The debug signature and both package IDs are checked. These artifacts are not production releases.

The target phone is the HONOR GFY-LX2 running Android 14. CI success does not establish physical-device compatibility.

## Security

Never commit OAuth tokens, signing keys, model credentials or personal data. Remote provider credentials must be stored using Android Keystore-backed protection before UI integration. Remote endpoints require HTTPS; the current transport permits cleartext only for loopback test/development endpoints. SIWC authentication must use a verified official OAuth/OIDC flow. Local inference must remain usable without network access.

See [PROGRESS.md](PROGRESS.md) for the evidence-based score, run IDs, test counts, open PRs and release status.
