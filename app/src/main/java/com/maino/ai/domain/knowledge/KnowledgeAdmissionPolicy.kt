package com.maino.ai.domain.knowledge

import java.net.URI
import java.util.Locale

enum class KnowledgeSourceKind {
    OFFICIAL_DOCUMENTATION,
    GOVERNMENT_PUBLICATION,
    TECHNICAL_STANDARD,
    PEER_REVIEWED_RESEARCH,
    ACADEMIC_PUBLICATION,
    REPUTABLE_SECONDARY,
    AI_GENERATED,
    UNKNOWN,
}

enum class EvidenceVerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
}

data class KnowledgeEvidence(
    val sourceUrl: String,
    val canonicalUrl: String,
    val title: String,
    val publisher: String,
    val sourceKind: KnowledgeSourceKind,
    val excerpt: String,
    val contentSha256: String,
    val retrievedAtEpochMs: Long,
    val verificationStatus: EvidenceVerificationStatus,
    val verifiedAtEpochMs: Long?,
)

data class KnowledgeCandidate(
    val statement: String,
    val originProvider: String,
    val evidence: List<KnowledgeEvidence>,
)

data class KnowledgeAdmissionDecision(
    val accepted: Boolean,
    val reasons: List<String>,
    val verifiedSourceCount: Int,
)

/**
 * A fail-closed admission gate for knowledge proposed by an external AI.
 *
 * A model response is never treated as evidence. Every cited supporting source
 * must be independently verified, HTTPS-addressed, allowlisted by exact host,
 * and represented by a content hash plus a supporting excerpt.
 */
class KnowledgeAdmissionPolicy(
    trustedHosts: Set<String>,
) {
    private val trustedHosts = trustedHosts.map { it.lowercase(Locale.ROOT) }.toSet()

    init {
        require(this.trustedHosts.none { it.isBlank() || it.startsWith("*.") }) {
            "Trusted hosts must be explicit hostnames; wildcard trust is not supported."
        }
    }

    fun evaluate(
        candidate: KnowledgeCandidate,
        nowEpochMs: Long,
    ): KnowledgeAdmissionDecision {
        val reasons = mutableListOf<String>()
        if (candidate.statement.isBlank()) {
            reasons += "Knowledge statement is blank."
        }
        if (candidate.statement.length > MAX_STATEMENT_LENGTH) {
            reasons += "Knowledge statement exceeds the supported size limit."
        }
        if (candidate.originProvider.isBlank()) {
            reasons += "Origin provider is missing."
        }
        if (candidate.evidence.isEmpty()) {
            reasons += "No independent source evidence was supplied."
        }

        candidate.evidence.forEachIndexed { index, evidence ->
            validateEvidence(evidence, index, nowEpochMs, reasons)
        }

        val accepted = reasons.isEmpty() && candidate.evidence.isNotEmpty()
        return KnowledgeAdmissionDecision(
            accepted = accepted,
            reasons = reasons.distinct(),
            verifiedSourceCount = if (accepted) candidate.evidence.size else 0,
        )
    }

    private fun validateEvidence(
        evidence: KnowledgeEvidence,
        index: Int,
        nowEpochMs: Long,
        reasons: MutableList<String>,
    ) {
        val prefix = "Evidence " + (index + 1)
        val sourceUri = parseHttpsUri(evidence.sourceUrl)
        val canonicalUri = parseHttpsUri(evidence.canonicalUrl)

        if (sourceUri == null || canonicalUri == null) {
            reasons += "$prefix must use a valid HTTPS URL without embedded credentials."
            return
        }

        validateHost(sourceUri, canonicalUri, prefix, reasons)
        validateSourceKind(evidence.sourceKind, prefix, reasons)
        validateEvidenceMetadata(evidence, prefix, reasons)
        validateEvidenceTimestamps(evidence, nowEpochMs, prefix, reasons)
    }

    private fun validateHost(
        sourceUri: URI,
        canonicalUri: URI,
        prefix: String,
        reasons: MutableList<String>,
    ) {
        val sourceHost = sourceUri.host.lowercase(Locale.ROOT)
        val canonicalHost = canonicalUri.host.lowercase(Locale.ROOT)
        if (sourceHost != canonicalHost) {
            reasons += "$prefix source and canonical URL hosts do not match."
        }
        if (sourceHost !in trustedHosts) {
            reasons += "$prefix host is not in the explicitly trusted-source registry."
        }
    }

    private fun validateSourceKind(
        sourceKind: KnowledgeSourceKind,
        prefix: String,
        reasons: MutableList<String>,
    ) {
        if (sourceKind == KnowledgeSourceKind.AI_GENERATED ||
            sourceKind == KnowledgeSourceKind.UNKNOWN
        ) {
            reasons += "$prefix is not an acceptable independent source type."
        }
    }

    private fun validateEvidenceMetadata(
        evidence: KnowledgeEvidence,
        prefix: String,
        reasons: MutableList<String>,
    ) {
        if (evidence.title.isBlank() || evidence.publisher.isBlank()) {
            reasons += "$prefix is missing its title or publisher."
        }
        if (evidence.excerpt.isBlank()) {
            reasons += "$prefix has no supporting excerpt."
        }
        if (!SHA256_PATTERN.matches(evidence.contentSha256)) {
            reasons += "$prefix does not contain a valid SHA-256 content fingerprint."
        }
    }

    private fun validateEvidenceTimestamps(
        evidence: KnowledgeEvidence,
        nowEpochMs: Long,
        prefix: String,
        reasons: MutableList<String>,
    ) {
        if (evidence.retrievedAtEpochMs <= 0 || evidence.retrievedAtEpochMs > nowEpochMs) {
            reasons += "$prefix has an invalid retrieval timestamp."
        }
        if (evidence.verificationStatus != EvidenceVerificationStatus.VERIFIED) {
            reasons += "$prefix has not been independently verified."
        }
        val verifiedAt = evidence.verifiedAtEpochMs
        if (verifiedAt == null || verifiedAt <= 0 || verifiedAt > nowEpochMs) {
            reasons += "$prefix has no valid verification timestamp."
        }
    }

    private fun parseHttpsUri(value: String): URI? =
        runCatching { URI(value) }.getOrNull()?.takeIf { uri ->
            uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.rawUserInfo == null
        }

    private companion object {
        const val MAX_STATEMENT_LENGTH = 20_000
        val SHA256_PATTERN = Regex("^[a-fA-F0-9]{64}$")
    }
}
