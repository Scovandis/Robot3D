package com.experimental.robot.domain.command

import kotlin.math.sqrt

data class ControlSpaceConfig(
    val neutralX: Float = 0.5f,
    val neutralY: Float = 0.5f,
    // Zone edges sit this far either side of the (calibrated) neutral point on each axis.
    val zoneOffset: Float = 0.15f,
    val hysteresis: Float = 0.03f,
    val deadRadius: Float = 0.15f,
    val fullSpeedRadius: Float = 0.42f,
    val minSpeed: Float = 0.15f,
)

enum class AxisZone { LOW, CENTER, HIGH }

data class ControlVector(
    val horizontal: AxisZone = AxisZone.CENTER,
    val vertical: AxisZone = AxisZone.CENTER,
    val magnitude: Float = 0f,
) {
    val inDeadZone: Boolean get() = magnitude <= 0f
}

class ControlSpace(private var config: ControlSpaceConfig = ControlSpaceConfig()) {

    private var horizontal: AxisZone = AxisZone.CENTER
    private var vertical: AxisZone = AxisZone.CENTER

    fun resolve(x: Float, y: Float): ControlVector {
        horizontal = gate(x, config.neutralX, horizontal)
        vertical = gate(y, config.neutralY, vertical)
        return ControlVector(
            horizontal = horizontal,
            vertical = vertical,
            magnitude = magnitude(x, y),
        )
    }

    fun reconfigure(transform: (ControlSpaceConfig) -> ControlSpaceConfig) {
        config = transform(config)
        reset()
    }

    fun reset() {
        horizontal = AxisZone.CENTER
        vertical = AxisZone.CENTER
    }

    private fun gate(value: Float, neutral: Float, current: AxisZone): AxisZone {
        val low = neutral - config.zoneOffset
        val high = neutral + config.zoneOffset
        return when (current) {
            AxisZone.CENTER -> fromCenter(value, low, high)
            AxisZone.LOW ->
                if (value <= low + config.hysteresis) AxisZone.LOW else fromCenter(value, low, high)
            AxisZone.HIGH ->
                if (value >= high - config.hysteresis) AxisZone.HIGH else fromCenter(value, low, high)
        }
    }

    private fun fromCenter(value: Float, low: Float, high: Float): AxisZone = when {
        value < low -> AxisZone.LOW
        value > high -> AxisZone.HIGH
        else -> AxisZone.CENTER
    }

    private fun magnitude(x: Float, y: Float): Float {
        val dx = x - config.neutralX
        val dy = y - config.neutralY
        val radius = sqrt(dx * dx + dy * dy)
        if (radius <= config.deadRadius) return 0f

        val span = config.fullSpeedRadius - config.deadRadius
        if (span <= 0f) return 1f
        val t = ((radius - config.deadRadius) / span).coerceIn(0f, 1f)
        return (config.minSpeed + (1f - config.minSpeed) * t).coerceIn(0f, 1f)
    }
}
