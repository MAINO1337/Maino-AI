# Maino AI — Implementation Status

Last inspected: 2026-12-30

## Repository

- Repository: https://github.com/MAINO1337/Maino-AI
- Default branch: main
- Visibility: public
- Latest verified commit before this status file: 5122466a47ffb1641f8736bf286f57f6b1b73b81

## Current architecture decision

- [x] Hybrid multi-provider AI approved and written into `docs/IMPLEMENTATION_SPEC.md`.
- [x] ChatGPT SIWC reclassified as optional, not the mandatory primary provider.
- [x] Provider selection now requires transparent model identity, user-controlled routing and lawful content-policy awareness.
- [ ] Remote provider adapters and candidate model benchmarking not yet implemented.
- [ ] Local GGUF inference remains planned and unverified.

## Completed in repository

- [x] Locked implementation specification committed at docs/IMPLEMENTATION_SPEC.md.
- [x] SIWC Android compatibility findings documented at docs/SIWC_ANDROID_COMPATIBILITY.md.
- [x] Native Android Gradle project scaffold created.
- [x] Jetpack Compose application entry screen created with honest subsystem states.
- [x] GitHub Actions Android CI workflow added.
- [x] Provider selection policy implemented.
- [x] Unit tests added for cloud permission checks, local fallback, local-only mode and unavailable state.
- [x] Android/API 36 target configured.
- [x] Git ignore rules added for generated builds, local secrets and model weights.

## Not yet verified

- [ ] GitHub Actions build/test run. The GitHub integration returned no workflow runs for the inspected push commits. The workflow file exists, but a successful run has not been observed.
- [ ] Android APK installation or runtime testing on the HONOR X5b.
- [ ] SIWC OAuth authorization and ChatGPT plan inference.
- [ ] llama.cpp native library build and GGUF inference.
- [ ] Persistent Room-backed job queue and recovery.
- [ ] GitHub repository automation inside the app.

## SIWC blocker

OpenAI's native mobile guide documents HTTPS Android App Link callbacks with a registered public OAuth client. The open-source ChatGPT plan-usage guide documents dynamic registration and a 127.0.0.1 loopback callback. The reviewed docs do not explicitly demonstrate the combined open-source plan-usage flow using Android App Links. See docs/SIWC_ANDROID_COMPATIBILITY.md.

No unofficial callback substitution or session scraping will be used. SIWC remains disabled until the supported mobile plan-usage contract is established.

## Next engineering sequence

1. Enable/verify GitHub Actions and obtain the first successful CI run.
2. Fix any build or dependency failures found by CI.
3. Implement provider interfaces, user-controlled priority settings and visible provider/model attribution.
4. Implement Room-backed task persistence and serialized execution.
5. Implement the llama.cpp Android NDK/JNI layer and benchmark a small GGUF model.
6. Evaluate lawful remote provider options and their actual content policies, privacy, cost and model quality; implement only documented, authorized APIs.
7. Resolve the official SIWC Android registration/callback contract if SIWC is selected, then implement OAuth, secure token storage, permission checks, model discovery and streaming.
8. Verify provider switching and offline fallback without losing task state or mislabeling model output.
