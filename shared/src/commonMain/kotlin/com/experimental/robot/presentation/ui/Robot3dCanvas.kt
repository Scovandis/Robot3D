package com.experimental.robot.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box as UiBox
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import io.github.erkko68.filament.compose.scene.PointLight
import io.github.erkko68.filament.compose.scene.Position
import io.github.erkko68.filament.compose.scene.PostProcessing
import io.github.erkko68.filament.compose.scene.Projection
import io.github.erkko68.filament.compose.scene.Rotation
import io.github.erkko68.filament.compose.scene.Scale
import io.github.erkko68.filament.compose.scene.ShadowConfig
import io.github.erkko68.filament.compose.scene.Shadows
import io.github.erkko68.filament.compose.scene.SkyboxSource
import io.github.erkko68.filament.compose.scene.primitives.Cube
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
import theexcerimantal.shared.generated.resources.robot_3d_placeholder_title
import io.github.erkko68.filament.compose.scene.rememberTransparentColorMaterialInstance
import io.github.erkko68.filament.compose.scene.toLinearColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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
    cameraDistance: Float = 4.6f,
    onZoomIn: () -> Unit = {},
    onZoomOut: () -> Unit = {},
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
        initialEye = Position(0f, 1.50f, cameraDistance),
        initialTarget = Position(0f, 0.96f, 0f),
        initialProjection = Projection.Perspective(fovDegrees = 48.0),
    )

    var appliedDistance by remember { mutableStateOf(cameraDistance) }
    if (abs(appliedDistance - cameraDistance) > 0.001f) {
        val eye = cameraState.eye
        val target = cameraState.target
        val dx = eye.x - target.x
        val dy = eye.y - target.y
        val dz = eye.z - target.z
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        if (dist > 1e-4f) {
            // Re-aim at the robot's current spot so zooming in closes on the robot even after it walked away.
            val focus = Position(state.positionX / 55f, target.y, state.positionZ / 55f)
            val scale = cameraDistance / dist
            cameraState.target = focus
            cameraState.eye = Position(
                focus.x + dx * scale,
                focus.y + dy * scale,
                focus.z + dz * scale,
            )
        }
        appliedDistance = cameraDistance
    }

    val orbit = key(cameraDistance) { rememberOrbitCameraController(cameraState) }
    val skybox = rememberSkyboxState(
        initialSource = SkyboxSource.Color(Color(0xFF152236).toLinearColor())
    )

    UiBox(modifier = modifier) {
        FilamentSceneView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(onZoomIn, onZoomOut) {
                    awaitPointerEventScope {
                        var pinchAccum = 1f
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                val factor = event.calculateZoom()
                                if (factor != 1f && factor.isFinite()) {
                                    pinchAccum *= factor
                                    if (pinchAccum >= 1.15f) {
                                        onZoomIn()
                                        pinchAccum = 1f
                                    } else if (pinchAccum <= 0.87f) {
                                        onZoomOut()
                                        pinchAccum = 1f
                                    }
                                    pressed.forEach { it.consume() }
                                }
                            } else {
                                pinchAccum = 1f
                            }
                        }
                    }
                }
                .orbitGestures(orbit),
            cameraState = cameraState,
            skyboxState = skybox,
            shadows = Shadows.Pcf,
            postProcessing = PostProcessing(
                bloom = Bloom(strength = 0.18f),
                antiAliasing = AntiAliasing(fxaaEnabled = true),
            ),
        ) {
            // Key directional light (casts crisp floor shadow & highlights robot top/front)
            DirectionalLight(
                direction = Direction(0.35f, -0.88f, -0.45f),
                intensity = LightIntensity.LuminousPower(65_000f),
                shadow = ShadowConfig(),
            )
            // Interior ceiling PointLights (lumen scale calibrated for Filament Sunny-16 exposure)
            PointLight(
                position = Position(-1.6f, 3.05f, -0.8f),
                color = Color(0xFFEAF4FF).toLinearColor(),
                intensity = LightIntensity.LuminousPower(11_000_000f),
                falloff = 20f,
            )
            PointLight(
                position = Position(1.6f, 3.05f, 2.6f),
                color = Color(0xFFFFF7ED).toLinearColor(),
                intensity = LightIntensity.LuminousPower(11_000_000f),
                falloff = 20f,
            )

            // -- Cohesive PBR palette: satin orange armor, brushed gunmetal joints, titanium trim --
            val bodyMat = rememberColorMaterialInstance(
                color = Color(0xFFFF9B26).toLinearColor(),
                metallic = 0.16f,
                roughness = 0.34f,
            )
            val jointMat = rememberColorMaterialInstance(
                color = Color(0xFF4B5C77).toLinearColor(),
                metallic = 0.45f,
                roughness = 0.36f,
            )
            val darkArmorMat = rememberColorMaterialInstance(
                color = Color(0xFF2B394F).toLinearColor(),
                metallic = 0.32f,
                roughness = 0.42f,
            )
            val trimMat = rememberColorMaterialInstance(
                color = Color(0xFFE2E8F0).toLinearColor(),
                metallic = 0.38f,
                roughness = 0.32f,
            )
            val screenMat = rememberColorMaterialInstance(
                color = Color(0xFF060B14).toLinearColor(),
                metallic = 0.0f,
                roughness = 0.8f, // matte - avoids distracting specular streaks over the face
            )
            val faceColor = if (state.currentAction == RobotAction.CROUCH) {
                Color(0xFFFF4D4D).toLinearColor()
            } else {
                Color(0xFF00E5FF).toLinearColor()
            }
            val faceGlowMat = rememberEmissiveMaterialInstance(color = faceColor, intensity = 1.05f)
            val badgeGlowMat = rememberEmissiveMaterialInstance(
                color = accent.toLinearColor(),
                intensity = 1.1f,
            )
            val cyanAccentMat = rememberEmissiveMaterialInstance(
                color = Color(0xFF00E5FF).toLinearColor(),
                intensity = 1.05f,
            )
            val stagePadMat = rememberColorMaterialInstance(
                color = Color(0xFF13243F).toLinearColor(),
                metallic = 0.28f,
                roughness = 0.50f,
            )
            val holoRingMat = rememberTransparentColorMaterialInstance(
                color = LinearColor(0.0f, 0.85f, 1.0f),
                alpha = 0.30f,
            )

            IndoorRoomEnvironment(accentMat = cyanAccentMat)

            val worldX = state.positionX / 55f
            val worldZ = state.positionZ / 55f
            val swing = sin(state.walkPhase)
            val legScale = state.scaleY.coerceIn(0.55f, 1.05f)
            val legLen = 0.53f * legScale
            val hipY = 0.13f + legLen

            // Showcase turntable pedestal with dark metallic center and glowing cyan outer rim
            Group(position = Position(worldX, 0.0f, worldZ)) {
                Cylinder(
                    material = cyanAccentMat,
                    position = Position(0f, 0.004f, 0f),
                    radius = 1.12f,
                    height = 0.008f,
                    segments = 42,
                    castShadows = false,
                )
                Cylinder(
                    material = stagePadMat,
                    position = Position(0f, 0.010f, 0f),
                    radius = 1.07f,
                    height = 0.014f,
                    segments = 42,
                    castShadows = false,
                    receiveShadows = true,
                )
                Cylinder(
                    material = holoRingMat,
                    position = Position(0f, 0.018f, 0f),
                    radius = 0.62f,
                    height = 0.002f,
                    segments = 36,
                    castShadows = false,
                )
            }

            Group(
                position = Position(worldX, 0f, worldZ),
                rotation = Rotation.axisAngle(Direction.Up, degrees = -state.rotationY),
            ) {
                // -- Pelvis & waist collar: bridges hips and chest with zero gaps --
                RoundedBox(
                    material = darkArmorMat,
                    halfExtents = Scale(0.22f, 0.075f, 0.165f),
                    roundness = 0.45f,
                    rings = 14,
                    segments = 20,
                    position = Position(0f, hipY + 0.04f, 0f),
                )
                Cylinder(
                    material = jointMat,
                    position = Position(0f, hipY + 0.14f, 0f),
                    radius = 0.155f,
                    height = 0.09f,
                    segments = 24,
                )

                // -- Torso / Chest Armor: substantial chibi proportions --
                val torsoY = hipY + 0.34f
                RoundedBox(
                    material = bodyMat,
                    halfExtents = Scale(0.30f, 0.19f, 0.21f),
                    roundness = 0.38f,
                    rings = 18,
                    segments = 24,
                    position = Position(0f, torsoY, 0f),
                )

                // Front chest visor plate + glowing core reactor
                RoundedBox(
                    material = darkArmorMat,
                    halfExtents = Scale(0.175f, 0.10f, 0.03f),
                    roundness = 0.45f,
                    rings = 10,
                    segments = 16,
                    position = Position(0f, torsoY + 0.02f, 0.195f),
                )
                Capsule(
                    material = badgeGlowMat,
                    radius = 0.030f,
                    height = 0.14f,
                    position = Position(0f, torsoY + 0.02f, 0.222f),
                    rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
                    castShadows = false,
                )

                // Back thrusters / power pack so 360° orbit looks detailed from behind too
                RoundedBox(
                    material = darkArmorMat,
                    halfExtents = Scale(0.17f, 0.12f, 0.06f),
                    roundness = 0.40f,
                    rings = 10,
                    segments = 16,
                    position = Position(0f, torsoY + 0.01f, -0.21f),
                )
                Cylinder(
                    material = cyanAccentMat,
                    position = Position(-0.08f, torsoY - 0.04f, -0.255f),
                    rotation = Rotation.axisAngle(Direction.Right, degrees = 90f),
                    radius = 0.032f,
                    height = 0.02f,
                    segments = 16,
                    castShadows = false,
                )
                Cylinder(
                    material = cyanAccentMat,
                    position = Position(0.08f, torsoY - 0.04f, -0.255f),
                    rotation = Rotation.axisAngle(Direction.Right, degrees = 90f),
                    radius = 0.032f,
                    height = 0.02f,
                    segments = 16,
                    castShadows = false,
                )

                // -- Neck collar: connects chest top (hipY + 0.53) into head bottom (hipY + 0.58) --
                Cylinder(
                    material = jointMat,
                    position = Position(0f, hipY + 0.555f, 0f),
                    radius = 0.125f,
                    height = 0.11f,
                    segments = 24,
                )

                // -- Head & Helmet --
                val headY = hipY + 0.87f
                Group(position = Position(0f, headY, 0f)) {
                    RoundedBox(
                        material = bodyMat,
                        halfExtents = Scale(0.36f, 0.29f, 0.28f),
                        roundness = 0.36f,
                        rings = 22,
                        segments = 30,
                    )

                    // Top helmet crest & glowing sensor antenna
                    RoundedBox(
                        material = trimMat,
                        halfExtents = Scale(0.14f, 0.045f, 0.18f),
                        roundness = 0.45f,
                        rings = 10,
                        segments = 16,
                        position = Position(0f, 0.285f, -0.02f),
                    )
                    Cylinder(
                        material = jointMat,
                        position = Position(0f, 0.355f, -0.04f),
                        radius = 0.022f,
                        height = 0.10f,
                        segments = 14,
                    )
                    Sphere(
                        material = badgeGlowMat,
                        radius = 0.042f,
                        position = Position(0f, 0.415f, -0.04f),
                        segments = 16,
                        castShadows = false,
                    )

                    // Armored ear pods with metallic bezel + glowing cyan ring
                    FilamentEarPod(isLeft = true, jointMat = darkArmorMat, trimMat = trimMat, accentMat = cyanAccentMat)
                    FilamentEarPod(isLeft = false, jointMat = darkArmorMat, trimMat = trimMat, accentMat = cyanAccentMat)

                    // Recessed visor frame + matte dark screen
                    RoundedBox(
                        material = darkArmorMat,
                        halfExtents = Scale(0.295f, 0.22f, 0.03f),
                        roundness = 0.50f,
                        rings = 10,
                        segments = 16,
                        position = Position(0f, 0f, 0.255f),
                    )
                    RoundedBox(
                        material = screenMat,
                        halfExtents = Scale(0.265f, 0.19f, 0.022f),
                        roundness = 0.55f,
                        rings = 10,
                        segments = 16,
                        position = Position(0f, 0f, 0.275f),
                    )

                    // Expressive glowing eyes + separated smile so eyes & mouth read distinctly
                    Capsule(
                        material = faceGlowMat,
                        radius = 0.028f,
                        height = 0.055f,
                        position = Position(-0.105f, 0.058f, 0.296f),
                        castShadows = false,
                    )
                    Capsule(
                        material = faceGlowMat,
                        radius = 0.028f,
                        height = 0.055f,
                        position = Position(0.105f, 0.058f, 0.296f),
                        castShadows = false,
                    )
                    ArcTube(
                        material = faceGlowMat,
                        arcRadius = 0.115f,
                        tubeRadius = 0.016f,
                        arcDegrees = 95f,
                        position = Position(0f, -0.092f, 0.298f),
                        rotation = Rotation.axisAngle(Direction.Right, degrees = 180f),
                        castShadows = false,
                    )
                }

                // -- Connected Arms (seated into torso shoulder sockets at y = hipY + 0.42f) --
                val shoulderY = hipY + 0.42f
                FilamentRobotArm(
                    isLeft = true,
                    shoulderY = shoulderY,
                    swing = swing,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                    armorMat = darkArmorMat,
                    trimMat = trimMat,
                    accentMat = cyanAccentMat,
                )
                FilamentRobotArm(
                    isLeft = false,
                    shoulderY = shoulderY,
                    swing = -swing,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                    armorMat = darkArmorMat,
                    trimMat = trimMat,
                    accentMat = cyanAccentMat,
                )

                // -- Connected Legs & Boots (single kinematic chain per leg) --
                FilamentRobotLeg(
                    isLeft = true,
                    hipY = hipY,
                    legLen = legLen,
                    swing = swing,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                    armorMat = darkArmorMat,
                    trimMat = trimMat,
                    accentMat = cyanAccentMat,
                )
                FilamentRobotLeg(
                    isLeft = false,
                    hipY = hipY,
                    legLen = legLen,
                    swing = -swing,
                    bodyMat = bodyMat,
                    jointMat = jointMat,
                    armorMat = darkArmorMat,
                    trimMat = trimMat,
                    accentMat = cyanAccentMat,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xE60D172A))
                .border(1.dp, Color(0xFF1E3A5F), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = "🤖", fontSize = 12.sp)
            Text(
                text = stringResource(Res.string.robot_3d_placeholder_title),
                color = RobotColors.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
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
    trimMat: MaterialInstance,
    accentMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    Cylinder(
        material = trimMat,
        position = Position(sign * 0.355f, 0f, 0f),
        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
        radius = 0.125f,
        height = 0.04f,
        segments = 22,
    )
    Cylinder(
        material = jointMat,
        position = Position(sign * 0.405f, 0f, 0f),
        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
        radius = 0.115f,
        height = 0.08f,
        segments = 22,
    )
    Cylinder(
        material = accentMat,
        position = Position(sign * 0.448f, 0f, 0f),
        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
        radius = 0.055f,
        height = 0.012f,
        segments = 20,
        castShadows = false,
    )
}

@Composable
private fun FilamentSceneScope.FilamentRobotArm(
    isLeft: Boolean,
    shoulderY: Float,
    swing: Float,
    bodyMat: MaterialInstance,
    jointMat: MaterialInstance,
    armorMat: MaterialInstance,
    trimMat: MaterialInstance,
    accentMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    val shoulderX = sign * 0.34f
    val armSwingAngle = swing * 24f

    // Shoulder socket embedded into the torso flank
    Cylinder(
        material = jointMat,
        position = Position(sign * 0.29f, shoulderY, 0f),
        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
        radius = 0.075f,
        height = 0.09f,
        segments = 18,
    )

    Group(
        position = Position(shoulderX, shoulderY, 0f),
        rotation = Rotation.axisAngle(Direction.Right, degrees = armSwingAngle),
    ) {
        // Shoulder pauldron & ball joint
        Sphere(material = jointMat, radius = 0.088f, position = Position(0f, 0f, 0f))
        RoundedBox(
            material = trimMat,
            halfExtents = Scale(0.085f, 0.055f, 0.085f),
            roundness = 0.55f,
            rings = 10,
            segments = 16,
            position = Position(sign * 0.015f, 0.03f, 0f),
        )

        // Upper arm
        Capsule(
            material = bodyMat,
            radius = 0.070f,
            height = 0.15f,
            position = Position(0f, -0.105f, 0f),
        )

        // Elbow joint
        Sphere(material = jointMat, radius = 0.068f, position = Position(0f, -0.20f, 0f))

        // Forearm armor gauntlet + wrist ring
        Capsule(
            material = armorMat,
            radius = 0.072f,
            height = 0.13f,
            position = Position(0f, -0.29f, 0f),
        )
        Cylinder(
            material = accentMat,
            position = Position(0f, -0.355f, 0f),
            radius = 0.058f,
            height = 0.016f,
            segments = 16,
            castShadows = false,
        )

        // Rounded hand
        RoundedBox(
            material = jointMat,
            halfExtents = Scale(0.070f, 0.062f, 0.068f),
            roundness = 0.55f,
            rings = 12,
            segments = 16,
            position = Position(0f, -0.415f, 0f),
        )
    }
}

@Composable
private fun FilamentSceneScope.FilamentRobotLeg(
    isLeft: Boolean,
    hipY: Float,
    legLen: Float,
    swing: Float,
    bodyMat: MaterialInstance,
    jointMat: MaterialInstance,
    armorMat: MaterialInstance,
    trimMat: MaterialInstance,
    accentMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    val hipX = sign * 0.165f
    val legSwingAngle = -swing * 20f

    Group(
        position = Position(hipX, hipY, 0f),
        rotation = Rotation.axisAngle(Direction.Right, degrees = legSwingAngle),
    ) {
        // Hip ball joint seated into pelvis
        Sphere(material = jointMat, radius = 0.082f, position = Position(0f, 0f, 0f))

        // Upper thigh
        Capsule(
            material = bodyMat,
            radius = 0.072f,
            height = legLen * 0.34f,
            position = Position(0f, -legLen * 0.24f, 0f),
        )

        // Knee joint
        Sphere(material = jointMat, radius = 0.068f, position = Position(0f, -legLen * 0.48f, 0f))

        // Lower shin armor
        Capsule(
            material = armorMat,
            radius = 0.076f,
            height = legLen * 0.34f,
            position = Position(0f, -legLen * 0.72f, 0f),
        )

        // Ankle joint
        Sphere(material = jointMat, radius = 0.060f, position = Position(0f, -legLen, 0f))

        // Foot boot attached cleanly to ankle (counter-tilts slightly while staying locked to shin)
        Group(
            position = Position(0f, -legLen - 0.052f, 0.025f),
            rotation = Rotation.axisAngle(Direction.Right, degrees = -legSwingAngle * 0.7f),
        ) {
            RoundedBox(
                material = armorMat,
                halfExtents = Scale(0.115f, 0.055f, 0.15f),
                roundness = 0.42f,
                rings = 12,
                segments = 18,
                receiveShadows = true,
            )
            RoundedBox(
                material = trimMat,
                halfExtents = Scale(0.105f, 0.018f, 0.14f),
                roundness = 0.45f,
                rings = 8,
                segments = 14,
                position = Position(0f, -0.042f, 0f),
            )
            Capsule(
                material = accentMat,
                radius = 0.016f,
                height = 0.11f,
                position = Position(0f, 0.005f, 0.148f),
                rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
                castShadows = false,
            )
        }
    }
}

/**
 * Enclosed 4-wall indoor robotics lab room built from inward-facing single-sided [Plane]s for the
 * outer shell (back, front, left, right, ceiling) plus interior floor, window, door, columns,
 * workbench and storage rack. Single-sided inward walls stay solid from inside and automatically
 * back-face cull whenever the camera zooms or orbits outside a wall, so all 4 sides remain
 * visible without ever obstructing the robot.
 */
@Composable
private fun FilamentSceneScope.IndoorRoomEnvironment(
    accentMat: MaterialInstance,
) {
    val floorMat = rememberColorMaterialInstance(
        color = Color(0xFF263854).toLinearColor(),
        metallic = 0.08f,
        roughness = 0.72f,
    )
    val floorGridMat = rememberColorMaterialInstance(
        color = Color(0xFF385278).toLinearColor(),
        metallic = 0.16f,
        roughness = 0.58f,
    )
    val wallMat = rememberColorMaterialInstance(
        color = Color(0xFF3B5478).toLinearColor(),
        metallic = 0.04f,
        roughness = 0.84f,
    )
    val wallPanelMat = rememberColorMaterialInstance(
        color = Color(0xFF4B6B96).toLinearColor(),
        metallic = 0.08f,
        roughness = 0.74f,
    )
    val trimDarkMat = rememberColorMaterialInstance(
        color = Color(0xFF152236).toLinearColor(),
        metallic = 0.25f,
        roughness = 0.52f,
    )
    val ceilingMat = rememberColorMaterialInstance(
        color = Color(0xFF283C59).toLinearColor(),
        roughness = 0.88f,
    )
    val windowGlowMat = rememberEmissiveMaterialInstance(
        color = Color(0xFF67D4FF).toLinearColor(),
        intensity = 0.75f,
    )
    val ceilingLightMat = rememberEmissiveMaterialInstance(
        color = Color(0xFFF1F5F9).toLinearColor(),
        intensity = 1.15f,
    )
    val doorPanelMat = rememberColorMaterialInstance(
        color = Color(0xFF2F476A).toLinearColor(),
        metallic = 0.20f,
        roughness = 0.55f,
    )
    val woodMat = rememberColorMaterialInstance(
        color = Color(0xFF8B5E3C).toLinearColor(),
        metallic = 0.04f,
        roughness = 0.65f,
    )
    val metalMat = rememberColorMaterialInstance(
        color = Color(0xFF334155).toLinearColor(),
        metallic = 0.55f,
        roughness = 0.40f,
    )
    val crateMat = rememberColorMaterialInstance(
        color = Color(0xFFD97706).toLinearColor(),
        metallic = 0.14f,
        roughness = 0.45f,
    )

    val roomScale = 3f
    val roomHalfW = 3.5f * roomScale
    val roomW = roomHalfW * 2f
    val backZ = -3.8f * roomScale
    val frontZ = 5.2f * roomScale
    val roomDepth = frontZ - backZ
    val centerZ = (backZ + frontZ) * 0.5f
    val wallH = 3.8f * roomScale
    val gridStep = 1.2f

    // Ceiling light grid so walls and corners far from the robot stay lit in the enlarged room
    for (lx in listOf(-roomHalfW * 0.6f, roomHalfW * 0.6f)) {
        for (lz in listOf(backZ + roomDepth * 0.2f, centerZ, frontZ - roomDepth * 0.2f)) {
            PointLight(
                position = Position(lx, wallH - 1.5f, lz),
                color = Color(0xFFEAF4FF).toLinearColor(),
                intensity = LightIntensity.LuminousPower(60_000_000f),
                falloff = 18f,
            )
        }
    }

    val rotCeiling = Rotation.axisAngle(Direction(1f, 0f, 0f), degrees = 180f)
    val rotBackWall = Rotation.axisAngle(Direction(1f, 0f, 0f), degrees = 90f)
    val rotFrontWall = Rotation.axisAngle(Direction(1f, 0f, 0f), degrees = -90f)
    val rotLeftWall = Rotation.axisAngle(Direction(0f, 0f, 1f), degrees = -90f)
    val rotRightWall = Rotation.axisAngle(Direction(0f, 0f, 1f), degrees = 90f)

    // Floor + architectural grid lines
    Plane(
        material = floorMat,
        width = roomW,
        depth = roomDepth,
        doubleSided = false,
        position = Position(0f, -0.01f, centerZ),
        castShadows = false,
        receiveShadows = true,
    )
    val gridHalfCount = ((roomHalfW - 1f) / gridStep).toInt()
    for (gx in (-gridHalfCount..gridHalfCount).map { it * gridStep }) {
        Plane(
            material = floorGridMat,
            width = 0.025f,
            depth = roomDepth,
            doubleSided = false,
            position = Position(gx, -0.008f, centerZ),
            castShadows = false,
            receiveShadows = true,
        )
    }
    val gridZStart = ((backZ + 0.8f - gridStep * 0.5f) / gridStep).toInt()
    val gridZEnd = ((frontZ - 1f - gridStep * 0.5f) / gridStep).toInt()
    for (gz in (gridZStart..gridZEnd).map { it * gridStep + gridStep * 0.5f }) {
        Plane(
            material = floorGridMat,
            width = roomW,
            depth = 0.025f,
            doubleSided = false,
            position = Position(0f, -0.008f, gz),
            castShadows = false,
            receiveShadows = true,
        )
    }

    // 4 single-sided inward-facing outer walls + ceiling (automatically culled when viewed from outside)
    Plane(
        material = wallMat,
        width = roomW,
        depth = wallH,
        doubleSided = false,
        position = Position(0f, wallH * 0.5f, backZ),
        rotation = rotBackWall,
        castShadows = false,
        receiveShadows = true,
    )
    Plane(
        material = wallMat,
        width = roomW,
        depth = wallH,
        doubleSided = false,
        position = Position(0f, wallH * 0.5f, frontZ),
        rotation = rotFrontWall,
        castShadows = false,
        receiveShadows = true,
    )
    Plane(
        material = wallMat,
        width = wallH,
        depth = roomDepth,
        doubleSided = false,
        position = Position(-roomHalfW, wallH * 0.5f, centerZ),
        rotation = rotLeftWall,
        castShadows = false,
        receiveShadows = true,
    )
    Plane(
        material = wallMat,
        width = wallH,
        depth = roomDepth,
        doubleSided = false,
        position = Position(roomHalfW, wallH * 0.5f, centerZ),
        rotation = rotRightWall,
        castShadows = false,
        receiveShadows = true,
    )
    Plane(
        material = ceilingMat,
        width = roomW,
        depth = roomDepth,
        doubleSided = false,
        position = Position(0f, wallH, centerZ),
        rotation = rotCeiling,
        castShadows = false,
        receiveShadows = false,
    )

    // Overhead studio LED ceiling panels (inward-facing so culled when viewed from above)
    for (lx in listOf(-1.45f * roomScale, 1.45f * roomScale)) {
        Plane(
            material = trimDarkMat,
            width = 1.35f * roomScale,
            depth = 0.65f * roomScale,
            doubleSided = false,
            position = Position(lx, wallH - 0.01f, -0.6f * roomScale),
            rotation = rotCeiling,
            castShadows = false,
        )
        Plane(
            material = ceilingLightMat,
            width = 1.20f * roomScale,
            depth = 0.50f * roomScale,
            doubleSided = false,
            position = Position(lx, wallH - 0.015f, -0.6f * roomScale),
            rotation = rotCeiling,
            castShadows = false,
        )
    }

    // Baseboards along all 4 walls (inward-facing Planes so they cull cleanly from outside)
    Plane(material = trimDarkMat, width = roomW, depth = 0.18f, doubleSided = false, position = Position(0f, 0.08f, backZ + 0.01f), rotation = rotBackWall, castShadows = false)
    Plane(material = trimDarkMat, width = roomW, depth = 0.18f, doubleSided = false, position = Position(0f, 0.08f, frontZ - 0.01f), rotation = rotFrontWall, castShadows = false)
    Plane(material = trimDarkMat, width = 0.18f, depth = roomDepth, doubleSided = false, position = Position(-roomHalfW + 0.01f, 0.08f, centerZ), rotation = rotLeftWall, castShadows = false)
    Plane(material = trimDarkMat, width = 0.18f, depth = roomDepth, doubleSided = false, position = Position(roomHalfW - 0.01f, 0.08f, centerZ), rotation = rotRightWall, castShadows = false)

    // Back wall studio window + mullions + cyan vertical columns
    Plane(material = trimDarkMat, width = 2.8f, depth = 1.45f, doubleSided = false, position = Position(0f, 1.95f, backZ + 0.015f), rotation = rotBackWall, castShadows = false)
    Plane(material = windowGlowMat, width = 2.6f, depth = 1.26f, doubleSided = false, position = Position(0f, 1.95f, backZ + 0.022f), rotation = rotBackWall, castShadows = false)
    Plane(material = trimDarkMat, width = 0.06f, depth = 1.28f, doubleSided = false, position = Position(0f, 1.95f, backZ + 0.03f), rotation = rotBackWall, castShadows = false)
    Plane(material = trimDarkMat, width = 2.62f, depth = 0.06f, doubleSided = false, position = Position(0f, 1.95f, backZ + 0.03f), rotation = rotBackWall, castShadows = false)
    for (px in listOf(-1.85f * roomScale, 1.85f * roomScale)) {
        Plane(material = wallPanelMat, width = 0.24f, depth = wallH, doubleSided = false, position = Position(px, wallH * 0.5f, backZ + 0.018f), rotation = rotBackWall, castShadows = false)
        Plane(material = accentMat, width = 0.03f, depth = 2.6f, doubleSided = false, position = Position(px, 1.75f, backZ + 0.025f), rotation = rotBackWall, castShadows = false)
    }

    // Left & right side-wall panels + wall screens + vertical cyan strips (visible in default perspective)
    for ((sideX, rot) in listOf(
        (-roomHalfW + 0.015f) to rotLeftWall,
        (roomHalfW - 0.015f) to rotRightWall,
    )) {
        val innerX = if (sideX < 0f) sideX + 0.01f else sideX - 0.01f
        val trimX = if (sideX < 0f) sideX + 0.018f else sideX - 0.018f
        Plane(material = wallPanelMat, width = 1.05f, depth = roomDepth, doubleSided = false, position = Position(sideX, 0.62f, centerZ), rotation = rot, castShadows = false)
        Plane(material = trimDarkMat, width = 1.15f, depth = 1.8f, doubleSided = false, position = Position(innerX, 1.95f, -0.8f * roomScale), rotation = rot, castShadows = false)
        Plane(material = windowGlowMat, width = 1.0f, depth = 1.62f, doubleSided = false, position = Position(trimX, 1.95f, -0.8f * roomScale), rotation = rot, castShadows = false)
        for (cz in listOf(-2.4f * roomScale, 0.9f * roomScale, 3.0f * roomScale)) {
            Plane(material = wallPanelMat, width = wallH, depth = 0.24f, doubleSided = false, position = Position(sideX, wallH * 0.5f, cz), rotation = rot, castShadows = false)
            Plane(material = accentMat, width = 2.6f, depth = 0.03f, doubleSided = false, position = Position(innerX, 1.75f, cz), rotation = rot, castShadows = false)
        }
    }

    // Front wall studio double-door & accent panels (visible when orbiting around to face +Z)
    Plane(material = trimDarkMat, width = 1.95f, depth = 2.45f, doubleSided = false, position = Position(0f, 1.225f, frontZ - 0.015f), rotation = rotFrontWall, castShadows = false)
    Plane(material = doorPanelMat, width = 1.78f, depth = 2.34f, doubleSided = false, position = Position(0f, 1.17f, frontZ - 0.022f), rotation = rotFrontWall, castShadows = false)
    Plane(material = windowGlowMat, width = 0.45f, depth = 0.85f, doubleSided = false, position = Position(-0.46f, 1.45f, frontZ - 0.028f), rotation = rotFrontWall, castShadows = false)
    Plane(material = windowGlowMat, width = 0.45f, depth = 0.85f, doubleSided = false, position = Position(0.46f, 1.45f, frontZ - 0.028f), rotation = rotFrontWall, castShadows = false)
    Plane(material = trimDarkMat, width = 0.04f, depth = 2.34f, doubleSided = false, position = Position(0f, 1.17f, frontZ - 0.028f), rotation = rotFrontWall, castShadows = false)
    for (fx in listOf(-1.65f * roomScale, 1.65f * roomScale)) {
        Plane(material = wallPanelMat, width = 0.24f, depth = wallH, doubleSided = false, position = Position(fx, wallH * 0.5f, frontZ - 0.018f), rotation = rotFrontWall, castShadows = false)
        Plane(material = accentMat, width = 0.03f, depth = 2.6f, doubleSided = false, position = Position(fx, 1.75f, frontZ - 0.025f), rotation = rotFrontWall, castShadows = false)
    }

    // Back-left workbench with tabletop & monitor (positioned inside the default camera view)
    val deskX = -roomHalfW + 1.05f
    val deskZ = backZ + 0.75f
    Cube(
        material = woodMat,
        position = Position(deskX, 0.78f, deskZ),
        scale = Scale(1.35f, 0.07f, 0.70f),
        receiveShadows = true,
    )
    for (lx in listOf(deskX - 0.58f, deskX + 0.58f)) {
        for (lz in listOf(deskZ - 0.26f, deskZ + 0.26f)) {
            Cube(
                material = metalMat,
                position = Position(lx, 0.38f, lz),
                scale = Scale(0.06f, 0.76f, 0.06f),
            )
        }
    }
    Cube(material = metalMat, position = Position(deskX, 0.88f, deskZ - 0.10f), scale = Scale(0.12f, 0.14f, 0.07f))
    Cube(material = trimDarkMat, position = Position(deskX, 1.10f, deskZ - 0.12f), scale = Scale(0.58f, 0.35f, 0.05f))
    Cube(material = accentMat, position = Position(deskX, 1.10f, deskZ - 0.09f), scale = Scale(0.50f, 0.27f, 0.01f), castShadows = false)

    // Back-right storage rack & lab crates (positioned inside the default camera view)
    val rackX = roomHalfW - 0.95f
    val rackZ = backZ + 0.75f
    for (sx in listOf(rackX - 0.52f, rackX + 0.52f)) {
        for (sz in listOf(rackZ - 0.26f, rackZ + 0.26f)) {
            Cube(
                material = metalMat,
                position = Position(sx, 0.98f, sz),
                scale = Scale(0.055f, 1.96f, 0.055f),
            )
        }
    }
    for (sy in listOf(0.42f, 1.08f, 1.74f)) {
        Cube(
            material = wallPanelMat,
            position = Position(rackX, sy, rackZ),
            scale = Scale(1.10f, 0.05f, 0.58f),
            receiveShadows = true,
        )
    }
    Cube(material = crateMat, position = Position(rackX - 0.20f, 0.61f, rackZ), scale = Scale(0.32f, 0.32f, 0.32f))
    Cube(material = wallPanelMat, position = Position(rackX + 0.22f, 1.24f, rackZ), scale = Scale(0.30f, 0.26f, 0.30f))
}
