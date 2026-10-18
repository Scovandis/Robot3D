package com.experimental.robot.domain.model

enum class Handedness { LEFT, RIGHT, UNKNOWN }

data class HandFrame(
    val landmarks: List<HandPoint>,
    val handedness: Handedness = Handedness.UNKNOWN,
    val confidence: Float = 0f,
    val timestampMs: Long = 0L,
) {
    val isValid: Boolean get() = landmarks.size >= HandLandmarkIndex.TOTAL

    val wrist: HandPoint? get() = landmarks.getOrNull(HandLandmarkIndex.WRIST)

    operator fun get(index: Int): HandPoint = landmarks[index]

    companion object {
        val EMPTY = HandFrame(landmarks = emptyList())
    }
}
