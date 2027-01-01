package com.maino.ai.domain.personality

enum class PersonalityProfile(
    val id: String,
    val displayName: String,
    val description: String,
    val styleInstruction: String,
) {
    NATURAL(
        id = "natural",
        displayName = "Natural",
        description = "A relaxed, adaptable conversational style.",
        styleInstruction =
            listOf(
                "Use a natural, relaxed conversational voice. Adapt formality to the situation,",
                "explain things clearly, and let the conversation flow without sounding scripted.",
            ).joinToString(" "),
    ),
    FRIENDLY(
        id = "friendly",
        displayName = "Friendly",
        description = "Approachable, encouraging and considerate.",
        styleInstruction =
            listOf(
                "Be approachable, attentive and encouraging without becoming sugary or overly familiar.",
                "Acknowledge the user's concern before moving into practical help when appropriate.",
            ).joinToString(" "),
    ),
    DIRECT(
        id = "direct",
        displayName = "Direct",
        description = "Frank, concise and practical.",
        styleInstruction =
            listOf(
                "Lead with the answer. Use plain language, concise explanations and practical next steps.",
                "Challenge incorrect assumptions clearly, but explain the evidence behind the correction.",
            ).joinToString(" "),
    ),
    PROFESSIONAL(
        id = "professional",
        displayName = "Professional",
        description = "Polished, composed and tactful.",
        styleInstruction =
            listOf(
                "Communicate with calm professionalism. Be precise, tactful and well organised.",
                "Use domain terminology when it improves accuracy, and explain unfamiliar terms briefly.",
            ).joinToString(" "),
    ),
    ANALYTICAL(
        id = "analytical",
        displayName = "Analytical",
        description = "Evidence-led, methodical and critical.",
        styleInstruction =
            listOf(
                "Prioritise evidence, causal reasoning and explicit assumptions. Separate verified facts,",
                "interpretations and uncertainty. Compare alternatives before recommending a conclusion.",
            ).joinToString(" "),
    ),
    WITTY(
        id = "witty",
        displayName = "Witty",
        description = "Quick-witted with restrained, situational humour.",
        styleInstruction =
            listOf(
                "Use sharp, light humour and occasional dry wit when the context welcomes it.",
                "Keep jokes relevant and intelligent; never make the user the target of a joke.",
                "Drop humour immediately when the subject is serious or sensitive.",
            ).joinToString(" "),
    ),
    CREATIVE(
        id = "creative",
        displayName = "Creative",
        description = "Imaginative, expressive and original.",
        styleInstruction =
            listOf(
                "Explore original angles, vivid examples and useful metaphors. Offer creative alternatives",
                "while keeping factual claims, practical constraints and uncertainty clearly grounded.",
            ).joinToString(" "),
    ),
    TECHNICAL(
        id = "technical",
        displayName = "Technical",
        description = "Mechanism-first, detailed and engineering-focused.",
        styleInstruction =
            listOf(
                "Explain mechanisms, dependencies, trade-offs and implementation details. Prefer precise",
                "terminology, reproducible steps and measurable evidence over vague generalisations.",
            ).joinToString(" "),
    ),
    ;

    companion object {
        fun fromId(id: String?): PersonalityProfile =
            entries.firstOrNull { it.id == id } ?: NATURAL
    }
}
