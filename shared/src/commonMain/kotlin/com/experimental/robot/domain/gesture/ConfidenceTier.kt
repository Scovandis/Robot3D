package com.experimental.robot.domain.gesture

data class ConfidenceConfig(
    val unknownCeiling: Float = 0.50f,
    val candidateFloor: Float = 0.75f,
    val lockFloor: Float = 0.85f,
    val extensionSpan: Float = 0.055f,
    val thumbSpan: Float = 0.05f,
    val neutralPresence: Float = 0.90f,
)

enum class ConfidenceTier(val label: String) {
    UNKNOWN(label = "UNKNOWN"),

    DETECTING(label = "DETECTING"),

    CANDIDATE(label = "CANDIDATE"),

    LOCKED(label = "LOCKED");

    val isActionable: Boolean get() = this == CANDIDATE || this == LOCKED

    companion object {
        fun of(confidence: Float, config: ConfidenceConfig = ConfidenceConfig()): ConfidenceTier = when {
            confidence < config.unknownCeiling -> UNKNOWN
            confidence < config.candidateFloor -> DETECTING
            confidence < config.lockFloor -> CANDIDATE
            else -> LOCKED
        }
    }
}
