package com.experimental.robot.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box as UiBox
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.experimental.robot.domain.model.RobotAction
import com.experimental.robot.domain.model.RobotState
import io.github.erkko68.filament.Box as FilamentBox
import io.github.erkko68.filament.MaterialInstance
import io.github.erkko68.filament.compose.FilamentSceneScope
import io.github.erkko68.filament.compose.FilamentSceneView
import io.github.erkko68.filament.compose.orbitGestures
import io.github.erkko68.filament.compose.rememberOrbitCameraController
import io.github.erkko68.filament.compose.scene.AntiAliasing
import io.github.erkko68.filament.compose.scene.Bloom
import io.github.erkko68.filament.compose.scene.Direction
import io.github.erkko68.filament.compose.scene.DirectionalLight
import io.github.erkko68.filament.compose.scene.Group
import io.github.erkko68.filament.compose.scene.LightIntensity
import io.github.erkko68.filament.compose.scene.LinearColor
import io.github.erkko68.filament.compose.scene.Position
import io.github.erkko68.filament.compose.scene.PostProcessing
import io.github.erkko68.filament.compose.scene.Projection
import io.github.erkko68.filament.compose.scene.Rotation
import io.github.erkko68.filament.compose.scene.Scale
import io.github.erkko68.filament.compose.scene.ShadowConfig
import io.github.erkko68.filament.compose.scene.Shadows
import io.github.erkko68.filament.compose.scene.SkyboxSource
import io.github.erkko68.filament.compose.scene.primitives.Cylinder
import io.github.erkko68.filament.compose.scene.primitives.Mesh
import io.github.erkko68.filament.compose.scene.primitives.Plane
import io.github.erkko68.filament.compose.scene.primitives.Sphere
import io.github.erkko68.filament.compose.scene.rememberCameraState
import io.github.erkko68.filament.compose.scene.rememberColorMaterialInstance
import io.github.erkko68.filament.compose.scene.rememberEmissiveMaterialInstance
import io.github.erkko68.filament.compose.scene.rememberSkyboxState
import org.jetbrains.compose.resources.stringResource
import theexcerimantal.shared.generated.resources.Res
import theexcerimantal.shared.generated.resources.robot_3d_placeholder_subtitle
import theexcerimantal.shared.generated.resources.robot_3d_placeholder_title
import io.github.erkko68.filament.compose.scene.rememberTransparentColorMaterialInstance
import io.github.erkko68.filament.compose.scene.toLinearColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Matches the "Robot 3D - Gesture Control" character sheet: a friendly, modern, rounded-box
 * chibi mascot - body #FF9F2E, joints #1F2937, accent #00E5FF, on a #0B1F3B stage.
 *
 * The Filament primitive set only ships [Cylinder]/[Sphere]/[io.github.erkko68.filament.compose.scene.primitives.Cube]/[Plane]
 * - no rounded box - so the head, torso, hands and feet are a custom [RoundedBox] mesh (a
 * superellipsoid: halfway between a box and an ellipsoid, picked via [roundedBoxGeometry]'s
 * `roundness`), built with the library's public raw-geometry [Mesh] escape hatch. Limb segments
 * use [Capsule] (a cylinder capped with a same-radius sphere at each end - the standard trick for
 * a seamless pill shape with only a cylinder and a sphere).
 */
@Composable
fun Robot3dCanvas(
    state: RobotState,
    accent: Color = Color(0xFFFF9500),
    cameraDistance: Float = 5.2f,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        UiBox(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF070D19)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "3D Rendering Disabled in Preview",
                color = accent.copy(alpha = 0.6f),
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        }
        return
    }

    val cameraState = rememberCameraState(
        initialEye = Position(0f, 1.6f, cameraDistance),
        initialTarget = Position(0f, 0.9f, 0f),
        initialProjection = Projection.Perspective(fovDegrees = 40.0),
    )

    val orbit = rememberOrbitCameraController(cameraState)
    val skybox = rememberSkyboxState(
        initialSource = SkyboxSource.Color(Color(0xFF0B1F3B).toLinearColor())
    )

    UiBox(modifier = modifier) {
        FilamentSceneView(
            modifier = Modifier
                .fillMaxSize()
                .orbitGestures(orbit),
            cameraState = cameraState,
            skyboxState = skybox,
            shadows = Shadows.Pcf,
            postProcessing = PostProcessing(
                bloom = Bloom(strength = 0.14f),
                antiAliasing = AntiAliasing(fxaaEnabled = true),
            ),
        ) {
            DirectionalLight(
                direction = Direction(0.45f, -1.0f, -0.6f),
                intensity = LightIntensity.LuminousPower(95_000f),
                shadow = ShadowConfig(),
            )
            DirectionalLight(
                direction = Direction(-0.6f, 0.35f, 0.7f),
                intensity = LightIntensity.LuminousPower(28_000f),
            )

            // -- Materials, matched to the reference sheet's exact hex swatches --------------
            val bodyMat = rememberColorMaterialInstance(
                color = Color(0xFFFF9F2E).toLinearColor(),
                metallic = 0.05f,
                roughness = 0.42f,
            )
            val jointMat = rememberColorMaterialInstance(
                color = Color(0xFF1F2937).toLinearColor(),
                metallic = 0.1f,
                roughness = 0.65f,
            )
            val screenMat = rememberColorMaterialInstance(
                color = Color(0xFF060B14).toLinearColor(),
                metallic = 0.0f,
                roughness = 0.8f, // matte - a glossier panel throws distracting specular streaks
            )
            val faceColor = if (state.currentAction == RobotAction.CROUCH) {
                Color(0xFFFF4D4D).toLinearColor()
            } else {
                Color(0xFF00E5FF).toLinearColor()
            }
            val faceGlowMat = rememberEmissiveMaterialInstance(color = faceColor, intensity = 1.3f)
            val badgeGlowMat = rememberEmissiveMaterialInstance(
                color = accent.toLinearColor(),
                intensity = 1.3f,
            )
            val cyanAccentMat = rememberEmissiveMaterialInstance(
                color = Color(0xFF00E5FF).toLinearColor(), // fixed palette cyan - ear sensors & foot lights
                intensity = 1.1f,
            )
            val holoRingMat = rememberTransparentColorMaterialInstance(
                color = LinearColor(0.0f, 0.85f, 1.0f),
                alpha = 0.45f,
            )
            val groundMat = rememberColorMaterialInstance(
                color = Color(0xFF0B1F3B).toLinearColor(),
                roughness = 0.85f,
            )

            Plane(
                material = groundMat,
                position = Position(0f, -0.01f, 0f),
                width = 14f,
                depth = 14f,
                receiveShadows = true,
            )

            val worldX = state.positionX / 55f
            val worldZ = state.positionZ / 55f
            val swing = sin(state.walkPhase)
            val hipDrop = 0.68f * (1f - state.scaleY)
            val hipY = 0.68f - hipDrop

            Group(position = Position(worldX, 0.005f, worldZ)) {
                Cylinder(
                    material = holoRingMat,
                    position = Position(0f, 0f, 0f),
                    radius = 1.35f,
                    height = 0.004f,
                    segments = 36,
                    castShadows = false,
                )
                Cylinder(
                    material = holoRingMat,
                    position = Position(0f, 0.002f, 0f),
                    radius = 0.95f,
                    height = 0.004f,
                    segments = 32,
                    castShadows = false,
                )
                Cylinder(
                    material = holoRingMat,
                    position = Position(0f, 0.004f, 0f),
                    radius = 0.55f,
                    height = 0.004f,
                    segments = 28,
                    castShadows = false,
                )
            }

            Group(
                position = Position(worldX, 0f, worldZ),
                rotation = Rotation.axisAngle(Direction.Up, degrees = -state.rotationY),
            ) {
                // -- Torso: a rounded box, not a flat-sided cylinder --------------------------
                val torsoY = hipY + 0.26f * state.scaleY
                RoundedBox(
                    material = bodyMat,
                    halfExtents = Scale(0.25f, 0.145f * state.scaleY, 0.19f),
                    roundness = 0.42f,
                    rings = 16,
                    segments = 22,
                    position = Position(0f, torsoY, 0f),
                )

                // Chest light - a small horizontal pill, tinted by the current gesture action.
                Capsule(
                    material = badgeGlowMat,
                    radius = 0.032f,
                    height = 0.13f,
                    position = Position(0f, hipY + 0.32f * state.scaleY, 0.185f),
                    rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
                    castShadows = false,
                )

                // -- Head: a rounded box sitting almost flush on the torso (no visible neck,
                // matching the reference's compact chibi proportions) -------------------------
                val headY = hipY + 0.40f * state.scaleY + 0.58f
                Group(position = Position(0f, headY, 0f)) {
                    RoundedBox(
                        material = bodyMat,
                        halfExtents = Scale(0.37f, 0.31f, 0.29f),
                        roundness = 0.38f,
                        rings = 22,
                        segments = 30,
                    )

                    // Ear pods with a small cyan sensor ring, left & right.
                    FilamentEarPod(isLeft = true, jointMat = jointMat, accentMat = cyanAccentMat)
                    FilamentEarPod(isLeft = false, jointMat = jointMat, accentMat = cyanAccentMat)

                    // Face screen panel - sized to the head's flat front (roundness < 1 keeps
                    // that front face nearly flat, unlike a sphere), so it sits flush instead of
                    // poking through the silhouette at an angle.
                    RoundedBox(
                        material = screenMat,
                        halfExtents = Scale(0.27f, 0.205f, 0.025f),
                        roundness = 0.55f,
                        rings = 10,
                        segments = 16,
                        position = Position(0f, 0.0f, 0.27f),
                    )

                    // Happy closed eyes - a small upward-bowed arc each ("⌒"), matching the
                    // reference's curved expression instead of plain dots.
                    ArcTube(
                        material = faceGlowMat,
                        arcRadius = 0.085f,
                        tubeRadius = 0.016f,
                        arcDegrees = 110f,
                        position = Position(-0.105f, 0.045f, 0.30f),
                        castShadows = false,
                    )
                    ArcTube(
                        material = faceGlowMat,
                        arcRadius = 0.085f,
                        tubeRadius = 0.016f,
                        arcDegrees = 110f,
                        position = Position(0.105f, 0.045f, 0.30f),
                        castShadows = false,
                    )

                    // Smile - a wider arc, flipped into a "⌣" curve.
                    ArcTube(
                        material = faceGlowMat,
                        arcRadius = 0.16f,
                        tubeRadius = 0.02f,
                        arcDegrees = 110f,
                        position = Position(0f, -0.06f, 0.30f),
                        rotation = Rotation.axisAngle(Direction.Right, degrees = 180f),
                        castShadows = false,
                    )
                }

                val shoulderY = hipY + 0.40f * state.scaleY + 0.16f
                FilamentRobotArm(
                    isLeft = true,
                    shoulderY = shoulderY,
                    swing = swing,
                    scaleY = state.scaleY,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                )
                FilamentRobotArm(
                    isLeft = false,
                    shoulderY = shoulderY,
                    swing = -swing,
                    scaleY = state.scaleY,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                )

                FilamentRobotLeg(
                    isLeft = true,
                    hipY = hipY,
                    swing = swing,
                    scaleY = state.scaleY,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                    accentMat = cyanAccentMat,
                )
                FilamentRobotLeg(
                    isLeft = false,
                    hipY = hipY,
                    swing = -swing,
                    scaleY = state.scaleY,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                    accentMat = cyanAccentMat,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xE60D172A))
                .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = "🤖", fontSize = 13.sp)
                Text(
                    text = stringResource(Res.string.robot_3d_placeholder_title),
                    color = RobotColors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
            }

            UiBox(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x2010B981))
                    .border(1.dp, Color(0x6010B981), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    UiBox(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981)),
                    )
                    Text(
                        text = stringResource(Res.string.robot_3d_placeholder_subtitle),
                        color = Color(0xFF10B981),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

// ── Custom geometry ─────────────────────────────────────────────────────────────────────────

/** Raw CPU-side geometry for [Mesh]'s public raw-array overload. */
private class RoundedGeometry(
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val indices: IntArray,
    val boundingBox: FilamentBox,
)

private fun signedPow(v: Float, exponent: Float): Float {
    if (v == 0f) return 0f
    val sign = if (v < 0f) -1f else 1f
    return sign * abs(v).pow(exponent)
}

/**
 * A superellipsoid: the implicit surface `|x/a|^(2/p) + |y/b|^(2/p) + |z/c|^(2/p) = 1`, built
 * with the exact same UV-sphere parametrization/winding as the library's own `Sphere` (so it is
 * a drop-in replacement), except each `sin`/`cos` term is raised to the power [roundness] before
 * scaling by the half-extent. `roundness = 1` reproduces a plain ellipsoid; smaller values pull
 * the "cheeks" flat and round only the edges/corners - a rounded box/squircle, which is what the
 * reference character's head and torso actually look like (there is no rounded-box primitive in
 * this Filament binding, only Cube/Sphere/Cylinder/Plane).
 *
 * Normals come from the gradient of that implicit function - not simply the (normalized)
 * position, which is only correct for a true ellipsoid (`roundness = 1`).
 */
private fun roundedBoxGeometry(
    halfX: Float,
    halfY: Float,
    halfZ: Float,
    roundness: Float,
    rings: Int,
    segments: Int,
): RoundedGeometry {
    require(rings >= 2) { "rings must be >= 2 (got $rings)" }
    require(segments >= 3) { "segments must be >= 3 (got $segments)" }
    require(roundness > 0f && roundness <= 1f) { "roundness must be in (0, 1] (got $roundness)" }

    val vertexCount = (rings + 1) * (segments + 1)
    val positions = FloatArray(vertexCount * 3)
    val normals = FloatArray(vertexCount * 3)
    val uvs = FloatArray(vertexCount * 2)

    val normalExponent = 2f / roundness - 1f

    var p = 0
    var n = 0
    var u = 0
    for (r in 0..rings) {
        val v = r.toFloat() / rings
        val phi = v * PI.toFloat()
        val sinPhi = sin(phi); val cosPhi = cos(phi)
        for (s in 0..segments) {
            val uu = s.toFloat() / segments
            val theta = uu * 2f * PI.toFloat()
            val sinTheta = sin(theta); val cosTheta = cos(theta)

            val cx = signedPow(sinPhi, roundness) * signedPow(cosTheta, roundness)
            val cy = signedPow(cosPhi, roundness)
            val cz = signedPow(sinPhi, roundness) * signedPow(sinTheta, roundness)

            positions[p++] = cx * halfX
            positions[p++] = cy * halfY
            positions[p++] = cz * halfZ

            val nx = signedPow(cx, normalExponent) / halfX
            val ny = signedPow(cy, normalExponent) / halfY
            val nz = signedPow(cz, normalExponent) / halfZ
            val len = sqrt(nx * nx + ny * ny + nz * nz).let { if (it > 1e-8f) it else 1f }
            normals[n++] = nx / len
            normals[n++] = ny / len
            normals[n++] = nz / len

            uvs[u++] = uu
            uvs[u++] = 1f - v
        }
    }

    val indices = IntArray(rings * segments * 6)
    var i = 0
    val stride = segments + 1
    for (r in 0 until rings) {
        for (s in 0 until segments) {
            val a = r * stride + s
            val b = a + 1
            val c = a + stride
            val d = c + 1
            indices[i++] = a; indices[i++] = b; indices[i++] = c
            indices[i++] = b; indices[i++] = d; indices[i++] = c
        }
    }

    return RoundedGeometry(
        positions = positions,
        normals = normals,
        uvs = uvs,
        indices = indices,
        boundingBox = FilamentBox(0f, 0f, 0f, halfX, halfY, halfZ),
    )
}

/**
 * A rounded box (see [roundedBoxGeometry]) - the head/torso/hands/feet building block that makes
 * this robot read as the reference's "rounded box" mascot instead of a plain ellipsoid.
 */
@Composable
private fun FilamentSceneScope.RoundedBox(
    material: MaterialInstance?,
    halfExtents: Scale,
    roundness: Float = 0.35f,
    rings: Int = 18,
    segments: Int = 24,
    position: Position = Position(0f),
    rotation: Rotation = Rotation.Identity,
    castShadows: Boolean = true,
    receiveShadows: Boolean = true,
) {
    val geometry = remember(halfExtents, roundness, rings, segments) {
        roundedBoxGeometry(halfExtents.x, halfExtents.y, halfExtents.z, roundness, rings, segments)
    }
    Mesh(
        material = material,
        positions = geometry.positions,
        normals = geometry.normals,
        uvs = geometry.uvs,
        indices = geometry.indices,
        boundingBox = geometry.boundingBox,
        position = position,
        rotation = rotation,
        castShadows = castShadows,
        receiveShadows = receiveShadows,
    )
}

/**
 * A short tube swept along a circular arc, bowed toward local +Y and centered so the arc's apex
 * sits at the mesh origin (0, 0, 0) - a "⌒" shape, for the reference's curved closed-eyes and
 * smile. Rotate 180° around [Direction.Right] to flip it into a "⌣" smile.
 *
 * Same construction as [roundedBoxGeometry]: a 2-D parametrization (here, position-along-arc ×
 * angle-around-the-tube) walked with the identical row/column index pattern, so the winding
 * matches every other mesh in this file.
 */
private fun arcTubeGeometry(
    arcRadius: Float,
    tubeRadius: Float,
    arcDegrees: Float,
    arcSegments: Int,
    tubeSegments: Int,
): RoundedGeometry {
    require(arcSegments >= 1) { "arcSegments must be >= 1 (got $arcSegments)" }
    require(tubeSegments >= 3) { "tubeSegments must be >= 3 (got $tubeSegments)" }

    val vertexCount = (arcSegments + 1) * (tubeSegments + 1)
    val positions = FloatArray(vertexCount * 3)
    val normals = FloatArray(vertexCount * 3)
    val uvs = FloatArray(vertexCount * 2)

    val halfSweep = (arcDegrees * 0.5f) * (PI.toFloat() / 180f)

    var p = 0
    var n = 0
    var u = 0
    for (a in 0..arcSegments) {
        val t = a.toFloat() / arcSegments
        val phi = -halfSweep + t * (2f * halfSweep)
        // Radial unit vector (arc centre -> this point on the arc's centreline); the arc's apex
        // (phi = 0) is shifted to the mesh origin so Position(...) can place it directly.
        val rx = sin(phi)
        val ry = cos(phi)
        val cx = rx * arcRadius
        val cy = (ry - 1f) * arcRadius

        for (s in 0..tubeSegments) {
            val uu = s.toFloat() / tubeSegments
            val theta = uu * 2f * PI.toFloat()
            val cosT = cos(theta); val sinT = sin(theta)

            // Cross-section basis: the radial vector (rx, ry) and world Z, both perpendicular
            // to the arc's tangent at this point - an orthonormal frame to sweep the tube in.
            val ox = cosT * rx
            val oy = cosT * ry
            val oz = sinT

            positions[p++] = cx + tubeRadius * ox
            positions[p++] = cy + tubeRadius * oy
            positions[p++] = tubeRadius * oz

            normals[n++] = ox
            normals[n++] = oy
            normals[n++] = oz

            uvs[u++] = t
            uvs[u++] = uu
        }
    }

    val indices = IntArray(arcSegments * tubeSegments * 6)
    var i = 0
    val stride = tubeSegments + 1
    for (a in 0 until arcSegments) {
        for (s in 0 until tubeSegments) {
            val base = a * stride + s
            val b = base + 1
            val c = base + stride
            val d = c + 1
            indices[i++] = base; indices[i++] = b; indices[i++] = c
            indices[i++] = b; indices[i++] = d; indices[i++] = c
        }
    }

    var minX = 0f; var maxX = 0f; var minY = -2f * arcRadius; var maxY = tubeRadius
    var minZ = -tubeRadius; var maxZ = tubeRadius
    for (idx in 0 until vertexCount) {
        val x = positions[idx * 3]; val y = positions[idx * 3 + 1]
        if (x < minX) minX = x else if (x > maxX) maxX = x
        if (y < minY) minY = y else if (y > maxY) maxY = y
    }
    val boundingBox = FilamentBox(
        (minX + maxX) * 0.5f, (minY + maxY) * 0.5f, 0f,
        (maxX - minX) * 0.5f + tubeRadius, (maxY - minY) * 0.5f + tubeRadius, tubeRadius,
    )

    return RoundedGeometry(positions, normals, uvs, indices, boundingBox)
}

@Composable
private fun FilamentSceneScope.ArcTube(
    material: MaterialInstance?,
    arcRadius: Float,
    tubeRadius: Float,
    arcDegrees: Float,
    position: Position = Position(0f),
    rotation: Rotation = Rotation.Identity,
    arcSegments: Int = 14,
    tubeSegments: Int = 10,
    castShadows: Boolean = true,
) {
    val geometry = remember(arcRadius, tubeRadius, arcDegrees, arcSegments, tubeSegments) {
        arcTubeGeometry(arcRadius, tubeRadius, arcDegrees, arcSegments, tubeSegments)
    }
    Mesh(
        material = material,
        positions = geometry.positions,
        normals = geometry.normals,
        uvs = geometry.uvs,
        indices = geometry.indices,
        boundingBox = geometry.boundingBox,
        position = position,
        rotation = rotation,
        castShadows = castShadows,
    )
}

/**
 * A cylinder capped with a sphere of the same radius at each end - the standard trick to get a
 * seamless pill/capsule shape out of [Cylinder] + [Sphere], used for every limb segment.
 */
@Composable
private fun FilamentSceneScope.Capsule(
    material: MaterialInstance?,
    radius: Float,
    height: Float,
    position: Position,
    rotation: Rotation = Rotation.Identity,
    segments: Int = 16,
    castShadows: Boolean = true,
) {
    val half = height * 0.5f
    Group(position = position, rotation = rotation) {
        Cylinder(material = material, radius = radius, height = height, segments = segments, castShadows = castShadows)
        Sphere(material = material, radius = radius, segments = segments, position = Position(0f, half, 0f), castShadows = castShadows)
        Sphere(material = material, radius = radius, segments = segments, position = Position(0f, -half, 0f), castShadows = castShadows)
    }
}

@Composable
private fun FilamentSceneScope.FilamentEarPod(
    isLeft: Boolean,
    jointMat: MaterialInstance,
    accentMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    Cylinder(
        material = jointMat,
        position = Position(sign * 0.42f, 0f, 0f),
        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
        radius = 0.12f,
        height = 0.11f,
        segments = 20,
    )
    Cylinder(
        material = accentMat,
        position = Position(sign * 0.475f, 0f, 0f),
        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
        radius = 0.05f,
        height = 0.01f,
        segments = 20,
        castShadows = false,
    )
}

@Composable
private fun FilamentSceneScope.FilamentRobotArm(
    isLeft: Boolean,
    shoulderY: Float,
    swing: Float,
    scaleY: Float,
    bodyMat: MaterialInstance,
    jointMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    val shoulderX = sign * 0.35f
    val armSwingAngle = swing * 24f

    Group(
        position = Position(shoulderX, shoulderY, 0f),
        rotation = Rotation.axisAngle(Direction.Right, degrees = armSwingAngle),
    ) {
        // Shoulder ball joint.
        Sphere(material = jointMat, radius = 0.095f, position = Position(0f, 0f, 0f))

        // Upper arm - rounded orange pill.
        Capsule(
            material = bodyMat,
            radius = 0.075f,
            height = 0.17f * scaleY,
            position = Position(0f, -0.105f * scaleY, 0f),
        )

        // Elbow joint.
        Sphere(material = jointMat, radius = 0.065f, position = Position(0f, -0.195f * scaleY, 0f))

        // Forearm - dark pill, matching the reference's darker lower arm.
        Capsule(
            material = jointMat,
            radius = 0.062f,
            height = 0.14f * scaleY,
            position = Position(0f, -0.27f * scaleY, 0f),
        )

        // Smooth mitten hand - a small rounded box, not fingers, matching the reference's grip.
        RoundedBox(
            material = jointMat,
            halfExtents = Scale(0.075f, 0.065f, 0.065f),
            roundness = 0.55f,
            rings = 12,
            segments = 16,
            position = Position(0f, -0.365f * scaleY, 0f),
        )
    }
}

@Composable
private fun FilamentSceneScope.FilamentRobotLeg(
    isLeft: Boolean,
    hipY: Float,
    swing: Float,
    scaleY: Float,
    bodyMat: MaterialInstance,
    jointMat: MaterialInstance,
    accentMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    val hipX = sign * 0.18f
    val lift = max(0f, swing) * 0.1f
    val legSwingAngle = -swing * 18f
    val footZ = swing * 0.16f

    Group(position = Position(hipX, 0f, 0f)) {
        Group(
            position = Position(0f, hipY, 0f),
            rotation = Rotation.axisAngle(Direction.Right, degrees = legSwingAngle),
        ) {
            // Hip ball joint.
            Sphere(material = jointMat, radius = 0.08f, position = Position(0f, 0f, 0f))

            // Short, stubby orange leg - the reference's robot is squat, not long-legged.
            Capsule(
                material = bodyMat,
                radius = 0.075f,
                height = hipY * 0.5f,
                position = Position(0f, -hipY * 0.3f, 0f),
            )
        }

        // Dark rounded foot block with a cyan light strip on the front, as in the reference.
        val footY = 0.095f + lift
        RoundedBox(
            material = jointMat,
            halfExtents = Scale(0.12f, 0.055f, 0.145f),
            roundness = 0.45f,
            rings = 12,
            segments = 18,
            position = Position(0f, footY, footZ),
            receiveShadows = true,
        )
        Capsule(
            material = accentMat,
            radius = 0.016f,
            height = 0.1f,
            position = Position(0f, footY, footZ + 0.15f),
            rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
            castShadows = false,
        )
    }
}
