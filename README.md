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
| Development CI | GitHub Actions unit-test workflow verified on main |
| Remote provider adapters | Not implemented |
| SIWC Android authorization | Blocked pending verified native callback contract |
| Local llama.cpp / GGUF runtime | Not implemented |
| Persistent task execution | Not implemented |
| Android instrumentation and device validation | Not implemented |

## Build and verification

The repository uses JDK 17 and Android Gradle tooling. GitHub Actions runs the development unit-test task. APK packaging and artifact publication are deliberately deferred until the application reaches release readiness and passes the required runtime, security, recovery and device-validation gates.

The target phone is the HONOR GFY-LX2 running Android 14. CI success does not establish physical-device compatibility.

## Security

Never commit OAuth tokens, signing keys, model credentials or personal data. SIWC authentication must use the system browser and a verified official OAuth/OIDC flow. Local inference must remain usable without network access.
