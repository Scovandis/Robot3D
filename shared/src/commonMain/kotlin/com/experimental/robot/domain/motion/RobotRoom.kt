package com.experimental.robot.domain.motion

/**
 * The simulated room the robot walks in, shared by the motion limits and the 3D scene so the robot
 * always stops exactly at the walls that are drawn. World units are meters; robot positions are in
 * motion units ([MOTION_UNITS_PER_WORLD] per meter).
 */
object RobotRoom {
    const val MOTION_UNITS_PER_WORLD = 55f

    const val HALF_WIDTH = 10.5f
    const val BACK_Z = -11.4f
    const val FRONT_Z = 15.6f
    const val HEIGHT = 11.4f

    /** Radius of the turntable that travels with the robot: its rim touches the wall when the robot stops. */
    const val WALL_CLEARANCE = 1.15f

    val roamRangeX: ClosedFloatingPointRange<Float> =
        toMotion(-HALF_WIDTH + WALL_CLEARANCE)..toMotion(HALF_WIDTH - WALL_CLEARANCE)

    val roamRangeZ: ClosedFloatingPointRange<Float> =
        toMotion(BACK_Z + WALL_CLEARANCE)..toMotion(FRONT_Z - WALL_CLEARANCE)

    fun toWorld(motionUnits: Float): Float = motionUnits / MOTION_UNITS_PER_WORLD

    private fun toMotion(world: Float): Float = world * MOTION_UNITS_PER_WORLD
}
