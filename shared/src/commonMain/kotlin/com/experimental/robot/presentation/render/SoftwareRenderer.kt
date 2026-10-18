package com.experimental.robot.presentation.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class Camera(
    val target: Vec3 = Vec3(0f, 1.3f, 0f),
    val distance: Float = DEFAULT_DISTANCE,
    val azimuthDegrees: Float = -24f,
    val pitchDegrees: Float = 12f,
    val focalLength: Float = 1.3f,
) {
    val position: Vec3
        get() {
            val az = azimuthDegrees.toRadians()
            val pitch = pitchDegrees.toRadians()
            return Vec3(
                x = target.x + distance * sin(az) * cos(pitch),
                y = target.y + distance * sin(pitch),
                z = target.z + distance * cos(az) * cos(pitch),
            )
        }

    fun viewMatrix(): Mat4 {
        val pos = position
        return Mat4.rotationX(pitchDegrees) *
            Mat4.rotationY(-azimuthDegrees) *
            Mat4.translation(-pos.x, -pos.y, -pos.z)
    }

    private fun Float.toRadians(): Float = this * PI.toFloat() / 180f

    companion object {
        const val DEFAULT_DISTANCE = 5.2f

        const val MIN_DISTANCE = 2.4f

        const val MAX_DISTANCE = 12f

        const val ZOOM_STEP = 0.8f
    }
}

class SoftwareRenderer(
    private val lightDirection: Vec3 = Vec3(-0.45f, 0.8f, 0.6f).normalized(),
    private val ambient: Float = 0.34f,
) {

    private class Fragment(
        val path: Path,
        val color: Color,
        val depth: Float,
    )

    fun render(scope: DrawScope, mesh: Mesh, camera: Camera, canvasSize: Size) {
        val view = camera.viewMatrix()
        val viewVertices = mesh.vertices.map(view::transform)
        val fragments = ArrayList<Fragment>(mesh.faces.size)

        mesh.faces.forEach { face ->
            val corners = face.indices.map { viewVertices[it] }

            if (corners.any { it.z > -NEAR_PLANE }) return@forEach

            val normal = faceNormal(corners)
            val centroid = corners.centroid()

            if (normal dot -centroid <= 0f) return@forEach

            val shade = if (face.emissive) {
                1f
            } else {
                val lambert = normal.normalized() dot lightDirection
                (ambient + (1f - ambient) * lambert.coerceAtLeast(0f)).coerceIn(0f, 1f)
            }

            val path = Path()
            corners.forEachIndexed { index, corner ->
                val screen = project(corner, camera, canvasSize)
                if (index == 0) path.moveTo(screen.x, screen.y) else path.lineTo(screen.x, screen.y)
            }
            path.close()

            fragments += Fragment(
                path = path,
                color = face.color.shaded(shade),
                depth = centroid.z,
            )
        }

        fragments.sortBy { it.depth }
        fragments.forEach { scope.drawPath(it.path, it.color) }
    }

    fun renderLine(
        scope: DrawScope,
        from: Vec3,
        to: Vec3,
        color: Color,
        camera: Camera,
        canvasSize: Size,
        strokeWidth: Float = 1.5f,
    ) {
        val view = camera.viewMatrix()
        val a = view.transform(from)
        val b = view.transform(to)
        if (a.z > -NEAR_PLANE || b.z > -NEAR_PLANE) return
        scope.drawLine(
            color = color,
            start = project(a, camera, canvasSize),
            end = project(b, camera, canvasSize),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }

    private fun project(point: Vec3, camera: Camera, canvasSize: Size): Offset {
        val reference = min(canvasSize.height, canvasSize.width * 1.6f)
        val scale = camera.focalLength * reference / -point.z
        return Offset(
            x = canvasSize.width / 2f + point.x * scale,
            y = canvasSize.height / 2f - point.y * scale,
        )
    }

    private fun faceNormal(corners: List<Vec3>): Vec3 =
        (corners[1] - corners[0]) cross (corners[2] - corners[1])

    private fun List<Vec3>.centroid(): Vec3 {
        var acc = Vec3.ZERO
        forEach { acc += it }
        return acc * (1f / size)
    }

    private fun Color.shaded(factor: Float): Color =
        Color(red = red * factor, green = green * factor, blue = blue * factor, alpha = alpha)

    private companion object {
        const val NEAR_PLANE = 0.15f
    }
}
