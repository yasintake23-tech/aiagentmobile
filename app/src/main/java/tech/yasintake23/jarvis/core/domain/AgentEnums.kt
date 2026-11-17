package tech.yasintake23.jarvis.core.domain

import kotlinx.serialization.Serializable

@Serializable
enum class AgentRole(val displayName: String, val defaultModelFamily: String, val description: String) {
    ANALYST(
        displayName = "Analyst Agent",
        defaultModelFamily = "Qwen",
        description = "Understands user intent, analyzes permitted local conversation data, extracts relevant context, and produces structured observations."
    ),
    PLANNER(
        displayName = "Planner Agent",
        defaultModelFamily = "Gemma",
        description = "Converts observations into executable plans, evaluates progress, handles failures, and determines the next safe action."
    ),
    OPERATOR(
        displayName = "Operator Agent",
        defaultModelFamily = "Vision",
        description = "Interprets Android screen information using accessibility nodes and screenshots. Produces structured actions for controlled execution."
    )
}

@Serializable
enum class AgentState(val isTerminal: Boolean, val allowsInteraction: Boolean) {
    IDLE(isTerminal = false, allowsInteraction = true),
    ANALYZING(isTerminal = false, allowsInteraction = false),
    PLANNING(isTerminal = false, allowsInteraction = false),
    OBSERVING(isTerminal = false, allowsInteraction = false),
    EXECUTING(isTerminal = false, allowsInteraction = false),
    VERIFYING(isTerminal = false, allowsInteraction = false),
    WAITING_FOR_APPROVAL(isTerminal = false, allowsInteraction = true),
    PAUSED(isTerminal = false, allowsInteraction = true),
    COMPLETED(isTerminal = true, allowsInteraction = true),
    FAILED(isTerminal = true, allowsInteraction = true)
}
