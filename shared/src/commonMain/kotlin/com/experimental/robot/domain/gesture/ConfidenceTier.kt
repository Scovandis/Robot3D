package com.experimental.robot.domain.gesture

data class ConfidenceConfig(
    val unknownCeiling: Float = 0.50f,
    val candidateFloor: Float = 0.75f,
    val lockFloor: Float = 0.85f,
    val extensionSpan: Float = 0.08f,
    val thumbSpan: Float = 0.06f,
    val thumbSpreadSpan: Float = 0.12f,
    val neutralPresence: Float = 0.90f,
)

enum class ConfidenceTier {
    UNKNOWN,

    DETECTING,

    CANDIDATE,

    LOCKED;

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
