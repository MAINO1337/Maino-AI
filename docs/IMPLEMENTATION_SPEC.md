# Maino AI — Locked Implementation Specification

**Status:** Architecture approved · implementation pending  
**Target:** HONOR X5b · Android 14 · 4 GB physical RAM  
**Primary AI:** OpenAI Sign in with ChatGPT (SIWC)  
**Offline AI:** Full local fallback

## 1. Non-negotiable architecture

- Native Android application using Kotlin, Jetpack Compose, MVVM and modular architecture.
- ChatGPT SIWC is the primary cloud inference provider.
- Local GGUF inference is the complete offline fallback, not a demo-only feature.
- Provider abstraction prevents the app from depending directly on one AI implementation.
- No embedded API keys, scraped ChatGPT sessions, password collection, unofficial endpoints or reverse-engineered authentication.
- No mandatory paid API subscription or cloud backend for ordinary app operation.

## 2. ChatGPT SIWC integration

Implement the official open-source ChatGPT plan-usage authorization:

- Use the system browser / Chrome Custom Tabs, never an embedded WebView for authentication.
- Implement OAuth 2.0 Authorization Code with PKCE, fresh state and nonce.
- Use the official SIWC open-source authorization contract and request only required scopes, including `offline_access`, `resource.invoke` and `chatgpt.tokens.use.direct` where applicable.
- Generate and persist a unique installation identifier (`ext_agent_host_id`).
- Support account registration, connection, reconnection, token refresh, disconnection and permission revocation.
- Verify ID-token signature, issuer, audience and nonce.
- Treat identity sign-in and ChatGPT plan-usage authorization as separate permissions.
- Enable cloud inference only when the returned session confirms the required plan-usage permission.
- Discover available models through the authorized integration; do not hardcode assumed model availability.
- Stream responses and only mark a request complete after a valid completed response.
- Provide a Manage ChatGPT usage action and clear limit/permission error states.

### Native Android compatibility gate

Verify that the open-source SIWC registration and plan-usage flow supports the Android App Link callback. OpenAI's desktop example uses a local callback and JavaScript runtime; Android must use a supported mobile-compatible callback implementation. Do not ship a guessed or unofficial variation. If a supported native callback cannot be established, stop at the integration gate and report the exact blocker.

## 3. Full offline AI

- Integrate `llama.cpp` through Android-compatible native libraries.
- Load quantized GGUF models from app-managed storage.
- Start with a small coder/instruct model appropriate for 4 GB physical RAM; benchmark before selecting the default.
- Provide model download, integrity verification, storage management, loading indicators and memory-aware inference settings.
- Support offline chat, local file analysis, code explanation, planning and code generation within the selected model's capabilities.
- Clearly distinguish local inference from ChatGPT responses.
- Never claim that a small local model matches ChatGPT's reasoning or coding performance.
- If RAM is insufficient, reduce context/batch settings or unload gracefully instead of crashing.

## 4. Provider routing

1. Use ChatGPT when connected and authorized.
2. If offline, unavailable, unauthorized or rate-limited, offer or automatically switch to local inference according to the user's setting.
3. Preserve the original task, conversation context and pending work during provider switching.
4. Never silently represent a local response as a ChatGPT response.
5. Allow local-only mode, with no project content transmitted to cloud services.

## 5. Autonomous development agent

Modules: Planner, Researcher, Repository Manager, Executor, Verifier and Memory/Context Manager.

Capabilities:
- Inspect repository structure and source files.
- Search documentation and technical references.
- Plan multi-step changes.
- Edit and generate files.
- Run tests and static checks.
- Diagnose and repair failures.
- Commit changes and manage branches/PRs.
- Trigger and monitor GitHub Actions.
- Retrieve build artifacts and report verified results.

Use GitHub Actions for heavy Android compilation and testing. The phone remains the control interface; it must not be required to compile large projects locally.

## 6. Job execution and recovery

- Persist every task, step, result and checkpoint.
- Execute only one conflicting repository/build operation at a time.
- Never kill or overwrite an active job merely because a newer request arrives.
- Finish the active operation safely, then schedule pending jobs newest-first, subject to dependency order.
- Resume interrupted work after process death or device restart where Android permits.
- Use bounded retries, idempotency checks, operation locks and clear failure states.
- Never force-push, delete repositories or perform irreversible actions without explicit authorization.

## 7. Android security and storage

- Store SIWC credentials locally under user control, protected with Android Keystore-backed encryption.
- Keep tokens out of logs, crash reports, Git commits and ordinary UI state.
- Use least-privilege Android permissions.
- Keep project files, model files, credentials and task history in clearly separated storage.
- Provide account disconnect, token deletion and local-data controls.

## 8. Build and verification gates

1. Confirm and initialize the `Maino-AI` GitHub repository.
2. Commit this specification as the baseline.
3. Establish the Android project and CI workflow.
4. Prove SIWC native authorization and plan-usage permission.
5. Prove one successful authorized Responses API request.
6. Prove local GGUF inference with networking disabled.
7. Prove cloud-to-local fallback without losing task state.
8. Prove serialized job execution and recovery.
9. Run unit tests, instrumentation tests and release build.
10. Publish an APK artifact only after successful verification.

## Definition of done

A tested Android app that can connect through official SIWC when eligible, operate with a local model without internet, preserve autonomous development jobs, and produce verifiable GitHub build artifacts.

---

## Implementation rules

- Inspect the live repository before every implementation batch.
- Preserve working code and existing user changes.
- Make small, dependency-ordered commits; never overwrite newer work with stale snapshots.
- Do not claim a test, build, integration or runtime behavior passed unless it was actually executed and its result inspected.
- Keep a visible distinction between implemented, tested, blocked and planned work.
