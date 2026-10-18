package com.experimental.robot.domain.model

data class FingerState(
    val thumb: Boolean = false,
    val index: Boolean = false,
    val middle: Boolean = false,
    val ring: Boolean = false,
    val pinky: Boolean = false,
) {
    val extendedCount: Int
        get() = listOf(index, middle, ring, pinky).count { it }

    val isFist: Boolean
        get() = extendedCount == 0 && !thumb

    fun asList(): List<Pair<String, Boolean>> = listOf(
        "Jempol" to thumb,
        "Telunjuk" to index,
        "Tengah" to middle,
        "Manis" to ring,
        "Kelingking" to pinky,
    )

    companion object {
        val NONE = FingerState()
    }
}
