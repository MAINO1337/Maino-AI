# Maino AI — Locked Implementation Specification

**Status:** Architecture approved · implementation pending  
**Target:** HONOR X5b · Android 14 · 4 GB physical RAM  
**Architecture:** Hybrid multi-provider AI  
**Remote AI:** Best suitable model/provider selected by capability, quality, availability, cost, privacy and content policy  
**Optional provider:** OpenAI Sign in with ChatGPT (SIWC)  
**Offline AI:** Full local GGUF fallback

## 1. Non-negotiable architecture

- Native Android application using Kotlin, Jetpack Compose, MVVM and modular architecture.
- Hybrid routing is mandatory: use the strongest suitable authorized remote model when available, with open-weight hosted models and local inference as alternatives.
- ChatGPT SIWC is an optional provider, never the exclusive provider or a hard dependency.
- Local GGUF inference is the complete offline fallback, not a demo-only feature.
- Provider/model adapters must be swappable; no provider-specific assumptions may leak into the agent core.
- Support user-selectable provider priorities, task-specific model selection and local-only mode.
- No embedded API keys, scraped ChatGPT sessions, password collection, unofficial endpoints or reverse-engineered authentication.
- No mandatory paid API subscription or cloud backend for ordinary app operation.

## 2. Hybrid model strategy and content policy

- Prefer capable models with broad lawful subject coverage and low unnecessary refusal rates; evaluate actual behaviour rather than relying on labels such as “uncensored”.
- Support remote model providers and self-hosted/open-weight model endpoints through explicit provider adapters. Keep local GGUF inference as the offline path.
- Evaluate coding/reasoning quality, context capacity, latency, uptime, pricing, data retention, privacy terms, regional availability and content restrictions before enabling a provider.
- Support consensual adult fictional content only where the selected model and hosting provider explicitly permit it. Never assume a provider permits explicit sexual content merely because its model weights are open.
- Answer legitimate educational, journalistic, historical, scientific and technical questions about sensitive or restricted topics directly where lawful. Distinguish discussion and analysis from requests for actionable assistance that would facilitate real-world harm.
- Respect applicable law, age restrictions, consent, privacy, intellectual property and each provider's published terms. Do not bypass provider safeguards, access controls or legal restrictions.
- Never promise “no safety rails” or literal unrestricted operation. Show the actual model/provider limitations and explain refusals or capability gaps without disguising them.
- Provide per-provider capability metadata and a user-visible comparison of content categories, context limits, tool support, privacy and cost. Revalidate metadata when provider terms or model versions change.

## 3. Optional OpenAI SIWC integration

Implement the official open-source ChatGPT plan-usage authorization when the user chooses to connect it:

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

## 4. Full offline AI

- Integrate `llama.cpp` through Android-compatible native libraries.
- Load quantized GGUF models from app-managed storage.
- Start with a small coder/instruct model appropriate for 4 GB physical RAM; benchmark before selecting the default.
- Provide model download, integrity verification, storage management, loading indicators and memory-aware inference settings.
- Support offline chat, local file analysis, code explanation, planning and code generation within the selected model's capabilities.
- Clearly distinguish local inference from ChatGPT responses.
- Never claim that a small local model matches ChatGPT's reasoning or coding performance.
- If RAM is insufficient, reduce context/batch settings or unload gracefully instead of crashing.

## 5. Provider routing

1. Apply the user's configured provider priority and task profile; default to the strongest suitable authorized remote model, not a hardcoded vendor.
2. Compare available providers against task capability, quality, content permissions, privacy, cost, latency and availability.
3. Use ChatGPT only when connected, authorized and selected by the routing policy or user.
4. If a provider is unavailable, unauthorized, rate-limited or unable to handle the requested content, explain the limitation and offer a suitable alternative provider when one exists.
5. Preserve the original task, conversation context and pending work during provider switching.
6. Never silently switch providers or misrepresent which model generated a response. Display provider, model/version and local/remote status for every response.
7. Let the user pin a provider, choose per-task routing, configure fallback order, disable individual providers and enable local-only mode.
8. Local-only mode must not transmit project content to cloud services.

## 6. Autonomous development agent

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

## 7. Job execution and recovery

- Persist every task, step, result and checkpoint.
- Execute only one conflicting repository/build operation at a time.
- Never kill or overwrite an active job merely because a newer request arrives.
- Finish the active operation safely, then schedule pending jobs newest-first, subject to dependency order.
- Resume interrupted work after process death or device restart where Android permits.
- Use bounded retries, idempotency checks, operation locks and clear failure states.
- Never force-push, delete repositories or perform irreversible actions without explicit authorization.

## 8. Android security and storage

- Store SIWC credentials locally under user control, protected with Android Keystore-backed encryption.
- Keep tokens out of logs, crash reports, Git commits and ordinary UI state.
- Use least-privilege Android permissions.
- Keep project files, model files, credentials and task history in clearly separated storage.
- Provide account disconnect, token deletion and local-data controls.

## 9. Build and verification gates

1. Confirm and initialize the `Maino-AI` GitHub repository.
2. Commit this specification as the baseline.
3. Establish the Android project and CI workflow.
4. Implement provider adapters and verify transparent model identity and user-controlled routing.
5. Benchmark candidate remote models/providers for quality, content policy, cost, privacy and availability.
6. Prove local GGUF inference with networking disabled.
7. Verify provider fallback without losing task state or silently changing model identity.
8. Prove SIWC authorization and plan-usage permission only if the user enables that optional provider.
9. Prove serialized job execution and recovery.
10. Run unit tests, instrumentation tests and release build.
11. Publish an APK artifact only after successful verification.

## Definition of done

A tested Android app with swappable hybrid model providers, transparent and user-controlled routing, lawful broad-content support, local inference without internet, persistent autonomous development jobs, and verifiable GitHub build artifacts.

---

## Implementation rules

- Inspect the live repository before every implementation batch.
- Preserve working code and existing user changes.
- Make small, dependency-ordered commits; never overwrite newer work with stale snapshots.
- Do not claim a test, build, integration or runtime behavior passed unless it was actually executed and its result inspected.
- Keep a visible distinction between implemented, tested, blocked and planned work.
