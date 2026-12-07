package com.experimental.robot.domain.calibration

import com.experimental.robot.domain.command.ControlSpaceConfig
import com.experimental.robot.domain.model.HandFrame
import com.experimental.robot.domain.model.HandLandmarkIndex as L
import com.experimental.robot.domain.model.HandPoint
import kotlin.math.sqrt

object HandScaleNormalizer {

    fun handSpan(hand: HandFrame): Float =
        if (!hand.isValid) 0f else distance(hand[L.INDEX_MCP], hand[L.PINKY_MCP])

    fun ratio(hand: HandFrame, from: Int, to: Int): Float {
        val span = handSpan(hand)
        if (span <= 0f) return 0f
        return distance(hand[from], hand[to]) / span
    }

    fun distance(a: HandPoint, b: HandPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }
}

data class CalibrationProfile(
    val handSpan: Float = 0.18f,
    val neutralX: Float = 0.5f,
    val neutralY: Float = 0.5f,
    /** Average wrist travel from center to the up/down/left/right poses; null until those steps are recorded. */
    val reach: Float? = null,
) {
    fun applyTo(base: ControlSpaceConfig): ControlSpaceConfig = base.copy(
        neutralX = neutralX,
        neutralY = neutralY,
        fullSpeedRadius = reach
            ?.let { (it * REACH_TO_FULL_SPEED).coerceIn(base.deadRadius + MIN_SPEED_BAND, MAX_FULL_SPEED_RADIUS) }
            ?: base.fullSpeedRadius,
    )

    companion object {
        val DEFAULT = CalibrationProfile()

        // Full speed a little before the user's comfortable extreme, so it is reachable without straining.
        const val REACH_TO_FULL_SPEED = 0.9f
        // Keep a usable band between the dead zone and full speed even for a very short reach.
        const val MIN_SPEED_BAND = 0.10f
        const val MAX_FULL_SPEED_RADIUS = 0.5f
    }
}

enum class CalibrationStep {
    CENTER,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    FIST;

    val next: CalibrationStep? get() = entries.getOrNull(ordinal + 1)
}

class CalibrationRecorder(private val minSamplesPerStep: Int = 12) {

    private class Accumulator {
        var sumX = 0f
        var sumY = 0f
        var sumSpan = 0f
        var count = 0

        fun add(wrist: HandPoint, span: Float) {
            sumX += wrist.x
            sumY += wrist.y
            sumSpan += span
            count++
        }

        val meanX: Float get() = if (count == 0) 0f else sumX / count
        val meanY: Float get() = if (count == 0) 0f else sumY / count
        val meanSpan: Float get() = if (count == 0) 0f else sumSpan / count
    }

    private val samples = mutableMapOf<CalibrationStep, Accumulator>()

    fun record(step: CalibrationStep, hand: HandFrame?): Boolean {
        if (hand == null || !hand.isValid) return isComplete(step)
        val accumulator = samples.getOrPut(step) { Accumulator() }
        accumulator.add(hand[L.WRIST], HandScaleNormalizer.handSpan(hand))
        return isComplete(step)
    }

    fun isComplete(step: CalibrationStep): Boolean =
        (samples[step]?.count ?: 0) >= minSamplesPerStep

    fun progress(step: CalibrationStep): Float =
        ((samples[step]?.count ?: 0).toFloat() / minSamplesPerStep).coerceIn(0f, 1f)

    fun build(fallback: CalibrationProfile = CalibrationProfile.DEFAULT): CalibrationProfile {
        val center = samples[CalibrationStep.CENTER]

        val neutralX = center?.takeIf { it.count > 0 }?.meanX ?: fallback.neutralX
        val neutralY = center?.takeIf { it.count > 0 }?.meanY ?: fallback.neutralY

        val spans = samples.values.filter { it.count > 0 }.map { it.meanSpan }
        val handSpan = if (spans.isEmpty()) fallback.handSpan else spans.average().toFloat()

        val reaches = DIRECTION_STEPS
            .mapNotNull { step -> samples[step]?.takeIf { it.count > 0 } }
            .map { HandScaleNormalizer.distance(HandPoint(it.meanX, it.meanY), HandPoint(neutralX, neutralY)) }
        val reach = if (reaches.isEmpty()) fallback.reach else reaches.average().toFloat()

        return CalibrationProfile(
            handSpan = handSpan,
            neutralX = neutralX,
            neutralY = neutralY,
            reach = reach,
        )
    }

    fun reset() {
        samples.clear()
    }

    private companion object {
        val DIRECTION_STEPS = listOf(
            CalibrationStep.UP,
            CalibrationStep.DOWN,
            CalibrationStep.LEFT,
            CalibrationStep.RIGHT,
        )
    }
}
