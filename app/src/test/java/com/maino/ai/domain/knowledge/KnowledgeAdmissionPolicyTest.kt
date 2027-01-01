package com.maino.ai.domain.knowledge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeAdmissionPolicyTest {
    private val policy = KnowledgeAdmissionPolicy(setOf("developer.android.com", "samsung.com"))

    @Test
    fun admitsVerifiedEvidenceFromAnExactTrustedHost() {
        val decision = policy.evaluate(candidate(evidence = listOf(verifiedEvidence())), NOW)

        assertTrue(decision.accepted)
        assertEquals(1, decision.verifiedSourceCount)
        assertTrue(decision.reasons.isEmpty())
    }

    @Test
    fun rejectsAnAiAnswerWithoutIndependentSources() {
        val decision = policy.evaluate(candidate(evidence = emptyList()), NOW)

        assertFalse(decision.accepted)
        assertTrue(decision.reasons.any { it.contains("No independent source") })
    }

    @Test
    fun rejectsEvidenceFromAnUntrustedHost() {
        val decision =
            policy.evaluate(
                candidate(evidence = listOf(verifiedEvidence(host = "example.org"))),
                NOW,
            )

        assertFalse(decision.accepted)
        assertTrue(decision.reasons.any { it.contains("not in the explicitly trusted") })
    }

    @Test
    fun rejectsPendingEvidenceEvenWhenItsHostIsTrusted() {
        val evidence =
            verifiedEvidence().copy(
                verificationStatus = EvidenceVerificationStatus.PENDING,
                verifiedAtEpochMs = null,
            )
        val decision = policy.evaluate(candidate(evidence = listOf(evidence)), NOW)

        assertFalse(decision.accepted)
        assertTrue(decision.reasons.any { it.contains("not been independently verified") })
    }

    @Test
    fun rejectsAnAiGeneratedCitationAsItsOwnEvidence() {
        val evidence = verifiedEvidence().copy(sourceKind = KnowledgeSourceKind.AI_GENERATED)
        val decision = policy.evaluate(candidate(evidence = listOf(evidence)), NOW)

        assertFalse(decision.accepted)
        assertTrue(decision.reasons.any { it.contains("not an acceptable independent source") })
    }

    @Test
    fun rejectsCredentialBearingAndNonHttpsUrls() {
        val credentialUrl = verifiedEvidence().copy(sourceUrl = "https://user:pass@developer.android.com/guide")
        val cleartextUrl = verifiedEvidence().copy(sourceUrl = "http://developer.android.com/guide")

        assertFalse(policy.evaluate(candidate(evidence = listOf(credentialUrl)), NOW).accepted)
        assertFalse(policy.evaluate(candidate(evidence = listOf(cleartextUrl)), NOW).accepted)
    }

    @Test
    fun rejectsMissingExcerptOrInvalidContentFingerprint() {
        val evidence =
            verifiedEvidence().copy(
                excerpt = " ",
                contentSha256 = "not-a-hash",
            )
        val decision = policy.evaluate(candidate(evidence = listOf(evidence)), NOW)

        assertFalse(decision.accepted)
        assertTrue(decision.reasons.any { it.contains("supporting excerpt") })
        assertTrue(decision.reasons.any { it.contains("SHA-256") })
    }

    @Test
    fun rejectsMismatchedCanonicalHostAndFutureVerificationTime() {
        val evidence =
            verifiedEvidence().copy(
                canonicalUrl = "https://samsung.com/support",
                verifiedAtEpochMs = NOW + 1,
            )
        val decision = policy.evaluate(candidate(evidence = listOf(evidence)), NOW)

        assertFalse(decision.accepted)
        assertTrue(decision.reasons.any { it.contains("hosts do not match") })
        assertTrue(decision.reasons.any { it.contains("verification timestamp") })
    }

    @Test
    fun rejectsWildcardTrustedHosts() {
        val failure =
            runCatching {
                KnowledgeAdmissionPolicy(setOf("*.example.com"))
            }

        assertTrue(failure.isFailure)
    }

    private fun candidate(evidence: List<KnowledgeEvidence>) =
        KnowledgeCandidate(
            statement = "WorkManager persists deferrable work across process restarts.",
            originProvider = "external-provider:model-x",
            evidence = evidence,
        )

    private fun verifiedEvidence(host: String = "developer.android.com") =
        KnowledgeEvidence(
            sourceUrl = "https://$host/guide/background/persistent/getting-started",
            canonicalUrl = "https://$host/guide/background/persistent/getting-started",
            title = "Persistent work with WorkManager",
            publisher = "Android Developers",
            sourceKind = KnowledgeSourceKind.OFFICIAL_DOCUMENTATION,
            excerpt = "WorkManager is intended for persistent, deferrable work.",
            contentSha256 = "a".repeat(64),
            retrievedAtEpochMs = NOW - 10,
            verificationStatus = EvidenceVerificationStatus.VERIFIED,
            verifiedAtEpochMs = NOW - 5,
        )

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
