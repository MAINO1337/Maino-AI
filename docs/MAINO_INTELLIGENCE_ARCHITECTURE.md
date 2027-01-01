# Maino AI — Independent Intelligence Architecture

## Product objective

Maino AI is to evolve into an independently developed AI platform and, eventually, a proprietary foundation model with its own tokenizer, model architecture, training pipeline, model weights, evaluation suite and inference runtime.

External AI providers are optional specialist engines and teacher systems. They are not the owner of Maino's identity, memory, tools, task history, policies or long-term learning state.

The Android application remains the native client and local execution environment. Cloud infrastructure may provide storage and training compute, but must remain replaceable and use free services or user-owned resources unless the owner explicitly changes the cost policy.

## Non-negotiable learning provenance

An answer from ChatGPT, Gemini, Claude, Grok, Meta AI or another model is a **candidate claim**, never a trusted fact by itself.

Before information learned from an external model can enter Maino's verified knowledge base or a training dataset:

1. Preserve the original model/provider identity, model identifier where available, prompt/task context and acquisition timestamp.
2. Extract each factual claim separately; do not treat a fluent response as one indivisible truth.
3. Attach direct source references for every claim. A teacher model's answer, another AI's citation summary, or an uncited conversation is not an independent source.
4. Retrieve or inspect the original source independently. Preserve canonical URL, publisher, title, retrieval time, relevant excerpt/locator and a SHA-256 fingerprint of the retrieved content.
5. Check that the source belongs to an explicitly trusted source registry and that the cited passage actually supports the claim.
6. Record disagreement, source age, uncertainty and review history. High-impact or conflicting claims require stronger corroboration or human review.
7. Keep unverified material quarantined as a candidate. It must not be silently promoted into verified memory, fine-tuning data or model weights.
8. Retain provenance links from any training example back to the accepted claim and original evidence. Support correction, withdrawal and dataset/model-version traceability.

A trusted domain alone is not proof that a particular page supports a claim. Source authenticity, exact content and claim-to-evidence relevance must be checked. No automatic source verification is claimed until a real retrieval and verification adapter exists.

## Knowledge states

- CANDIDATE: collected from a user, model, document or tool; not trusted.
- UNDER_REVIEW: source retrieval, comparison or human review is in progress.
- VERIFIED: evidence and source policy checks passed; provenance is retained.
- REJECTED: evidence is missing, unreliable, contradictory or does not support the claim.
- SUPERSEDED: a later verified revision replaces an earlier claim without erasing its history.

Corrections must be append-only/versioned where practical. Never overwrite the source history that explains why a fact was accepted.

## Intelligence layers

1. **Maino Core** — model-independent orchestration, identity, policy enforcement and task state.
2. **Provider Fabric** — interchangeable adapters for remote and local models, with capability, cost, latency, privacy and availability metadata.
3. **Learning Pipeline** — claim extraction, source retrieval, evidence comparison, review, admission and evaluation.
4. **Knowledge Memory** — structured facts, provenance graph, user memory, episodic task memory, skills and retrieval indexes.
5. **Model Lab** — dataset curation, contamination checks, fine-tuning, distillation where licensing permits, evaluation and eventual pretraining from initial weights.
6. **Tool Fabric** — app connectors, official provider tools, MCP clients and an independent permission/approval registry.
7. **Cloud and Local Storage** — local-first Room state plus optional Dropbox/OneDrive adapters, encrypted backups, content hashes, versioning and conflict resolution.
8. **Agent Runtime** — durable task execution, checkpoints, bounded retries, sandboxing and approval gates.

## Learning is not one operation

- Persistent memory stores what happened or what the user prefers.
- Retrieval augments inference with external, source-backed knowledge.
- Skill learning stores tested procedures and tool workflows.
- Fine-tuning changes model behaviour using curated examples.
- Continued pretraining changes model representations using licensed, quality-controlled corpora.
- Training from scratch creates Maino's own foundation model from initial weights.

Writing documents to Dropbox or OneDrive is backup/synchronisation, not model training. Training requires suitable compute, datasets, evaluation and model infrastructure.

## Model independence

The provider router must be replaceable without losing:
- verified knowledge and its evidence graph;
- candidate/rejected knowledge and review history;
- user preferences and policy configuration;
- skills, tools and connector permissions;
- durable jobs, checkpoints and execution history;
- dataset lineage and model evaluation history.

A model must never be allowed to silently edit its own safety policy, grant itself tool permissions, approve irreversible actions or promote its own output to verified knowledge.

## Provider and tool interoperability

Maino should expose one internal capability interface and implement separate adapters for each official provider API, connected app and MCP server. Provider plugins, account connections, OAuth grants, API access and tool execution are not transferable merely because another AI product offers them. Each connector must respect its actual authorization scopes, service terms, licensing, rate limits and user approvals.

## Initial implementation boundary

The first implementation slice is a fail-closed knowledge admission policy. It rejects unsupported AI-only answers, untrusted hosts, non-HTTPS URLs, unverifiable or AI-generated citations, missing excerpts and invalid content fingerprints. This policy is a gate, not yet a complete source crawler, persistent knowledge graph, training pipeline or proprietary model.
