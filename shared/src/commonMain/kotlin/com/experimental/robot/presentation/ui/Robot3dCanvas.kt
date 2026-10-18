package com.experimental.robot.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.erkko68.filament.compose.scene.primitives.Cube
import io.github.erkko68.filament.compose.scene.primitives.Cylinder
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
import kotlin.math.max
import kotlin.math.sin

@Composable
fun Robot3dCanvas(
    state: RobotState,
    accent: Color = Color(0xFFFF9500),
    cameraDistance: Float = 5.2f,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        Box(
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
        initialEye = Position(0f, 1.8f, cameraDistance),
        initialTarget = Position(0f, 0.75f, 0f),
        initialProjection = Projection.Perspective(fovDegrees = 40.0),
    )

    val orbit = rememberOrbitCameraController(cameraState)
    val skybox = rememberSkyboxState(
        initialSource = SkyboxSource.Color(LinearColor(0.027f, 0.051f, 0.098f))
    )

    Box(modifier = modifier) {
        FilamentSceneView(
            modifier = Modifier
                .fillMaxSize()
                .orbitGestures(orbit),
            cameraState = cameraState,
            skyboxState = skybox,
            shadows = Shadows.Pcf,
            postProcessing = PostProcessing(
                bloom = Bloom(strength = 0.35f),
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

            val orangeMat = rememberColorMaterialInstance(
                color = LinearColor(0.98f, 0.33f, 0.11f),
                metallic = 0.12f,
                roughness = 0.35f,
            )
            val darkCharcoalMat = rememberColorMaterialInstance(
                color = LinearColor(0.15f, 0.17f, 0.20f),
                metallic = 0.5f,
                roughness = 0.45f,
            )
            val silverMetalMat = rememberColorMaterialInstance(
                color = LinearColor(0.55f, 0.59f, 0.65f),
                metallic = 0.95f,
                roughness = 0.22f,
            )
            val soleMat = rememberColorMaterialInstance(
                color = LinearColor(0.28f, 0.31f, 0.35f),
                metallic = 0.3f,
                roughness = 0.6f,
            )
            val eyeSocketMat = rememberColorMaterialInstance(
                color = LinearColor(0.04f, 0.05f, 0.07f),
                metallic = 0.0f,
                roughness = 0.85f,
            )
            val eyeColor = if (state.currentAction == RobotAction.CROUCH) {
                LinearColor(1.0f, 0.2f, 0.2f)
            } else {
                LinearColor(0.40f, 0.91f, 0.98f)
            }
            val eyeGlowMat = rememberEmissiveMaterialInstance(
                color = eyeColor,
                intensity = 4.0f,
            )
            val badgeGlowMat = rememberEmissiveMaterialInstance(
                color = accent.toLinearColor(),
                intensity = 2.5f,
            )
            val holoRingMat = rememberTransparentColorMaterialInstance(
                color = LinearColor(0.0f, 0.85f, 1.0f),
                alpha = 0.45f,
            )
            val groundMat = rememberColorMaterialInstance(
                color = LinearColor(0.035f, 0.065f, 0.11f),
                roughness = 0.8f,
            )

            Plane(
                material = groundMat,
                position = Position(0f, -0.01f, 0f),
                width = 14f,
                depth = 14f,
                receiveShadows = true,
            )

            val worldZ = state.positionZ / 55f
            val swing = sin(state.walkPhase)
            val hipDrop = 0.68f * (1f - state.scaleY)
            val hipY = 0.68f - hipDrop

            Group(position = Position(0f, 0.005f, worldZ)) {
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
                position = Position(0f, 0f, worldZ),
                rotation = Rotation.axisAngle(Direction.Up, degrees = -state.rotationY),
            ) {
                Cube(
                    material = darkCharcoalMat,
                    position = Position(0f, hipY + 0.07f * state.scaleY, 0f),
                    size = 0.32f,
                    scale = Scale(1.0f, 0.45f, 0.75f),
                )

                Cylinder(
                    material = orangeMat,
                    position = Position(0f, hipY + 0.32f * state.scaleY, 0f),
                    radius = 0.28f,
                    height = 0.38f * state.scaleY,
                    segments = 24,
                )

                Cube(
                    material = badgeGlowMat,
                    position = Position(0f, hipY + 0.36f * state.scaleY, 0.28f),
                    size = 0.12f,
                    scale = Scale(1.2f, 0.35f, 0.15f),
                    castShadows = false,
                )

                val neckY = hipY + 0.53f * state.scaleY
                Cylinder(
                    material = darkCharcoalMat,
                    position = Position(0f, neckY, 0f),
                    radius = 0.11f,
                    height = 0.08f,
                    segments = 16,
                )

                val headY = neckY + 0.36f
                Group(position = Position(0f, headY, 0f)) {
                    Cube(
                        material = orangeMat,
                        position = Position(0f, 0f, 0f),
                        size = 0.56f,
                        scale = Scale(1.55f, 1.05f, 0.95f),
                    )

                    Cylinder(
                        material = darkCharcoalMat,
                        position = Position(-0.46f, 0f, 0f),
                        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
                        radius = 0.13f,
                        height = 0.10f,
                        segments = 20,
                    )
                    Cylinder(
                        material = darkCharcoalMat,
                        position = Position(0.46f, 0f, 0f),
                        rotation = Rotation.axisAngle(Direction.Forward, degrees = 90f),
                        radius = 0.13f,
                        height = 0.10f,
                        segments = 20,
                    )

                    Cube(
                        material = eyeSocketMat,
                        position = Position(0f, 0.01f, 0.27f),
                        size = 0.35f,
                        scale = Scale(1.82f, 0.92f, 0.12f),
                    )

                    Cube(
                        material = eyeGlowMat,
                        position = Position(-0.14f, 0.02f, 0.29f),
                        size = 0.13f,
                        scale = Scale(1.1f, 1.15f, 0.1f),
                        castShadows = false,
                    )
                    Cube(
                        material = eyeGlowMat,
                        position = Position(0.14f, 0.02f, 0.29f),
                        size = 0.13f,
                        scale = Scale(1.1f, 1.15f, 0.1f),
                        castShadows = false,
                    )
                }

                val shoulderY = hipY + 0.44f * state.scaleY
                FilamentRobotArm(
                    isLeft = true,
                    shoulderY = shoulderY,
                    swing = swing,
                    scaleY = state.scaleY,
                    orangeMat = orangeMat,
                    charcoalMat = darkCharcoalMat,
                    metalMat = silverMetalMat,
                )
                FilamentRobotArm(
                    isLeft = false,
                    shoulderY = shoulderY,
                    swing = -swing,
                    scaleY = state.scaleY,
                    orangeMat = orangeMat,
                    charcoalMat = darkCharcoalMat,
                    metalMat = silverMetalMat,
                )

                FilamentRobotLeg(
                    isLeft = true,
                    hipY = hipY,
                    swing = swing,
                    scaleY = state.scaleY,
                    orangeMat = orangeMat,
                    metalMat = silverMetalMat,
                    soleMat = soleMat,
                )
                FilamentRobotLeg(
                    isLeft = false,
                    hipY = hipY,
                    swing = -swing,
                    scaleY = state.scaleY,
                    orangeMat = orangeMat,
                    metalMat = silverMetalMat,
                    soleMat = soleMat,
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

            Box(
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
                    Box(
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

@Composable
private fun FilamentSceneScope.FilamentRobotArm(
    isLeft: Boolean,
    shoulderY: Float,
    swing: Float,
    scaleY: Float,
    orangeMat: MaterialInstance,
    charcoalMat: MaterialInstance,
    metalMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    val shoulderX = sign * 0.35f
    val armSwingAngle = swing * 24f

    Group(
        position = Position(shoulderX, shoulderY, 0f),
        rotation = Rotation.axisAngle(Direction.Right, degrees = armSwingAngle),
    ) {
        Sphere(material = charcoalMat, radius = 0.08f, position = Position(0f, 0f, 0f))
        Sphere(material = orangeMat, radius = 0.065f, position = Position(sign * 0.02f, 0f, 0f))

        Cylinder(
            material = metalMat,
            position = Position(0f, -0.10f * scaleY, 0f),
            radius = 0.04f,
            height = 0.16f * scaleY,
            segments = 16,
        )

        Sphere(
            material = metalMat,
            position = Position(0f, -0.20f * scaleY, 0f),
            radius = 0.055f,
        )

        Cylinder(
            material = orangeMat,
            position = Position(0f, -0.32f * scaleY, 0f),
            radius = 0.055f,
            height = 0.18f * scaleY,
            segments = 16,
        )

        Cylinder(
            material = charcoalMat,
            position = Position(0f, -0.42f * scaleY, 0f),
            radius = 0.045f,
            height = 0.04f,
            segments = 16,
        )

        Cube(
            material = metalMat,
            position = Position(-sign * 0.025f, -0.46f * scaleY, 0f),
            size = 0.06f,
            scale = Scale(0.3f, 1.2f, 0.4f),
        )
        Cube(
            material = metalMat,
            position = Position(sign * 0.025f, -0.46f * scaleY, 0.02f),
            size = 0.06f,
            scale = Scale(0.3f, 1.2f, 0.4f),
        )
        Cube(
            material = metalMat,
            position = Position(sign * 0.025f, -0.46f * scaleY, -0.02f),
            size = 0.06f,
            scale = Scale(0.3f, 1.2f, 0.4f),
        )
    }
}

@Composable
private fun FilamentSceneScope.FilamentRobotLeg(
    isLeft: Boolean,
    hipY: Float,
    swing: Float,
    scaleY: Float,
    orangeMat: MaterialInstance,
    metalMat: MaterialInstance,
    soleMat: MaterialInstance,
) {
    val sign = if (isLeft) -1f else 1f
    val hipX = sign * 0.17f
    val lift = max(0f, swing) * 0.12f
    val legSwingAngle = -swing * 22f

    val footZ = swing * 0.22f
    val kneeY = (hipY * 0.52f).coerceAtLeast(0.24f)

    Group(
        position = Position(hipX, 0f, 0f),
    ) {
        Group(
            position = Position(0f, hipY, 0f),
            rotation = Rotation.axisAngle(Direction.Right, degrees = legSwingAngle),
        ) {
            Sphere(material = orangeMat, radius = 0.075f, position = Position(0f, 0f, 0f))
            Cylinder(
                material = metalMat,
                position = Position(0f, -hipY * 0.24f, 0f),
                radius = 0.055f,
                height = hipY * 0.42f,
                segments = 16,
            )
            Cylinder(
                material = metalMat,
                position = Position(0f, -hipY * 0.46f, 0f),
                rotation = Rotation.axisAngle(Direction.Right, degrees = 90f),
                radius = 0.065f,
                height = 0.09f,
                segments = 16,
            )
        }

        val bootBottomY = 0.07f + lift
        val bootHeight = kneeY - bootBottomY
        Cylinder(
            material = orangeMat,
            position = Position(0f, bootBottomY + bootHeight * 0.5f, footZ),
            radius = 0.16f,
            height = bootHeight,
            scale = Scale(1.2f, 1.0f, 1.35f),
            segments = 24,
        )

        Cube(
            material = soleMat,
            position = Position(0f, 0.025f + lift, footZ),
            size = 0.24f,
            scale = Scale(0.95f, 0.22f, 1.35f),
            receiveShadows = true,
        )
    }
}
