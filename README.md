# Maino AI

Native Android AI assistant for the HONOR X5b, built around a **hybrid, swappable model architecture**:

- **Remote:** Select the strongest suitable authorized model/provider based on task quality, content permissions, privacy, cost and availability.
- **Optional:** Official Sign in with ChatGPT (SIWC), when the account and integration are eligible; it is not the exclusive provider.
- **Offline:** Local quantized GGUF inference using llama.cpp.

Maino AI aims for broad lawful subject coverage and fewer unnecessary refusals, while respecting applicable law and each provider's published terms. It does not claim literal unrestricted operation. Every response must identify its provider/model, and provider switching must be visible and user-controlled.

The application is designed for low-memory Android devices and uses GitHub Actions for repeatable builds and APK artifacts.

## Current implementation status

| Area | Status |
|---|---|
| Locked architecture specification | Committed |
| Android project scaffold | Committed · build unverified |
| GitHub Actions build | Workflow committed · no run observed yet |
| SIWC Android authorization | Blocked at documented callback-contract verification |
| Local llama.cpp runtime | Planned |
| Persistent autonomous job engine | Planned |

## Repository layout

- `app/` — Android application
- `docs/IMPLEMENTATION_SPEC.md` — locked hybrid architecture and requirements
- `docs/SIWC_ANDROID_COMPATIBILITY.md` — official OAuth compatibility gate
- `.github/workflows/` — CI and APK artifacts

## Build

The project uses Gradle and JDK 17. CI builds the debug APK on GitHub-hosted runners; no Android Studio installation is required on the target phone.

## Security

Never commit OAuth tokens, signing keys, model credentials or personal data. SIWC authentication must use the system browser and a verified official OAuth/OIDC flow. Local inference must remain usable without network access.
