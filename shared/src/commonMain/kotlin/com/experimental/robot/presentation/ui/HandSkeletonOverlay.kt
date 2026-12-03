package com.experimental.robot.presentation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.experimental.robot.domain.model.HandLandmarkIndex
import com.experimental.robot.domain.model.HandPoint

@Composable
fun HandSkeletonOverlay(
    landmarks: List<HandPoint>,
    accent: Color,
    frameAspect: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (landmarks.size < HandLandmarkIndex.TOTAL) return@Canvas

        // The preview fills this box centre-cropped, so map the frame the same way.
        val frameWidth: Float
        val frameHeight: Float
        if (frameAspect > size.width / size.height) {
            frameHeight = size.height
            frameWidth = size.height * frameAspect
        } else {
            frameWidth = size.width
            frameHeight = size.width / frameAspect
        }
        val left = (size.width - frameWidth) / 2f
        val top = (size.height - frameHeight) / 2f

        fun point(index: Int) = Offset(
            x = left + landmarks[index].x * frameWidth,
            y = top + landmarks[index].y * frameHeight,
        )

        HandLandmarkIndex.CONNECTIONS.forEach { (from, to) ->
            drawLine(
                color = accent.copy(alpha = 0.85f),
                start = point(from),
                end = point(to),
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
        }

        landmarks.indices.forEach { i ->
            val isTip = i in TIP_INDICES
            drawCircle(
                color = if (isTip) accent else Color.White.copy(alpha = 0.9f),
                radius = if (isTip) 7f else 4.5f,
                center = point(i),
            )
        }

        drawCircle(color = Color(0xFFFBBF24), radius = 9f, center = point(HandLandmarkIndex.WRIST))
    }
}

private val TIP_INDICES = setOf(
    HandLandmarkIndex.THUMB_TIP,
    HandLandmarkIndex.INDEX_TIP,
    HandLandmarkIndex.MIDDLE_TIP,
    HandLandmarkIndex.RING_TIP,
    HandLandmarkIndex.PINKY_TIP,
)
