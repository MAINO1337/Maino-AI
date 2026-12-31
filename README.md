# Maino AI

Native Android AI assistant for the HONOR GFY-LX2, built around a **hybrid, swappable model architecture**:

- **Remote:** Select suitable authorized models/providers based on task quality, content permissions, privacy, cost and availability.
- **Optional:** Official Sign in with ChatGPT (SIWC), only when the account and integration are eligible; it is not the exclusive provider.
- **Offline:** Local quantized GGUF inference using llama.cpp.

Maino AI targets broad lawful subject coverage while respecting applicable law and provider terms. It does not claim unrestricted operation. Provider/model attribution and user-controlled provider selection are required.

## Current implementation status

| Area | Status |
|---|---|
| Architecture specification | Committed |
| Native Android scaffold | Implemented |
| Provider selection policy | Implemented · unit tested |
| Development CI | GitHub Actions: KtLint, unit tests and API 26/34/36 instrumentation matrix |
| Remote provider adapters | Not implemented |
| SIWC Android authorization | Blocked pending verified native callback contract |
| Local llama.cpp / GGUF runtime | Not implemented |
| Persistent task execution | Not implemented |
| Android instrumentation | Implemented · 9 emulator test executions passed across API 26/34/36 |\n| HONOR GFY-LX2 physical-device validation | Not tested |

## Build and verification

The repository uses JDK 17, a Gradle version catalog, and the committed Gradle Wrapper pinned to Gradle 8.13. The Wrapper verifies the official Gradle distribution SHA-256 before use.

Run Kotlin formatting checks and unit tests with:

```sh
./gradlew --no-daemon ktlintFormat
./gradlew --no-daemon ktlintCheck
```

Run unit tests with:

```sh
./gradlew --no-daemon testDebugUnitTest
```

GitHub Actions uses the same Wrapper-based command. APK packaging and artifact publication are deliberately deferred until the application reaches release readiness and passes the required runtime, security, recovery and device-validation gates.

The target phone is the HONOR GFY-LX2 running Android 14. CI success does not establish physical-device compatibility.

## Security

Never commit OAuth tokens, signing keys, model credentials or personal data. SIWC authentication must use the system browser and a verified official OAuth/OIDC flow. Local inference must remain usable without network access.
