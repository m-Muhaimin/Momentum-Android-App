package com.momentum.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momentum.app.R
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val isPill: Boolean,
    val rotationSpeedDeg: Float,
    val colorSlot: Int
)

private val CELEBRATION_PARTICLES: List<ConfettiParticle> = List(22) { index ->
    val goldenAngleDeg = (index * 137.508f) % 360f
    val jitterDeg = ((index % 5) - 2) * 4.5f
    val angleRad = ((goldenAngleDeg + jitterDeg) * (PI / 180.0)).toFloat()
    ConfettiParticle(
        angleRad = angleRad,
        distanceFactor = 1.18f + (index % 4) * 0.16f,
        radiusDp = 2.6f + (index % 3) * 1.0f,
        isPill = index % 3 == 0,
        rotationSpeedDeg = if (index % 2 == 0) 140f else -110f,
        colorSlot = index % 4
    )
}

@Composable
fun TodayProgressHeroCard(
    completedCount: Int,
    totalCount: Int,
    progressPct: Int,
    modifier: Modifier = Modifier
) {
    val isAllCompleted = totalCount > 0 && completedCount == totalCount
    val haptic = LocalHapticFeedback.current

    var initializedWithHabits by remember { mutableStateOf(false) }
    var previousAllCompleted by remember { mutableStateOf(false) }

    val confettiProgress = remember { Animatable(0f) }
    val haloProgress = remember { Animatable(0f) }
    val ringScale = remember { Animatable(1f) }

    LaunchedEffect(completedCount, totalCount) {
        if (totalCount <= 0) {
            return@LaunchedEffect
        }
        if (!initializedWithHabits) {
            initializedWithHabits = true
            previousAllCompleted = isAllCompleted
            return@LaunchedEffect
        }
        if (!previousAllCompleted && isAllCompleted) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            launch {
                ringScale.snapTo(1f)
                ringScale.animateTo(
                    targetValue = 1.06f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                ringScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                haloProgress.snapTo(0f)
                haloProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                )
            }
            launch {
                confettiProgress.snapTo(0f)
                confettiProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 1150,
                        easing = CubicBezierEasing(0.18f, 0.88f, 0.32f, 1f)
                    )
                )
            }
        }
        previousAllCompleted = isAllCompleted
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (progressPct / 100f).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "today_ring_progress"
    )

    val badgeContainerColor by animateColorAsState(
        targetValue = if (isAllCompleted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(durationMillis = 300),
        label = "today_badge_bg"
    )

    val badgeContentColor by animateColorAsState(
        targetValue = if (isAllCompleted) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(durationMillis = 300),
        label = "today_badge_fg"
    )

    val ringAccessibilityDescription = stringResource(R.string.today_progress_ring_cd, progressPct)

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("today_progress_hero_card"),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .semantics { contentDescription = ringAccessibilityDescription }
                    .testTag("today_progress_ring"),
                contentAlignment = Alignment.Center
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val tertiaryColor = MaterialTheme.colorScheme.tertiary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val accentSoftColor = MaterialTheme.colorScheme.onPrimaryContainer
                val outlineColor = MaterialTheme.colorScheme.outline

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = ringScale.value
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    val ringDiameter = 140.dp.toPx()
                    val strokeWidth = 12.dp.toPx()
                    val ringRadius = ringDiameter / 2f - strokeWidth / 2f
                    val topLeft = Offset(
                        x = (size.width - (ringRadius * 2f)) / 2f,
                        y = (size.height - (ringRadius * 2f)) / 2f
                    )
                    val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

                    // Subtle steady aura when all habits are completed
                    if (isAllCompleted) {
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.14f),
                            radius = ringRadius,
                            style = Stroke(width = strokeWidth + 8.dp.toPx())
                        )
                    }

                    // Expanding gentle ring pulse
                    val halo = haloProgress.value
                    if (halo > 0f && halo < 1f) {
                        val haloAlpha = (1f - halo) * 0.42f
                        val expandedRadius = ringRadius * (1f + 0.26f * halo)
                        val haloStroke = (10.dp.toPx() * (1f - halo * 0.65f)).coerceAtLeast(2.dp.toPx())
                        drawCircle(
                            color = primaryColor.copy(alpha = haloAlpha),
                            radius = expandedRadius,
                            style = Stroke(width = haloStroke)
                        )
                    }

                    // Background track
                    drawCircle(
                        color = outlineColor,
                        radius = ringRadius,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Active progress arc
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Subtle radial confetti particles
                    val burst = confettiProgress.value
                    if (burst > 0f && burst < 1f) {
                        val particleAlpha = when {
                            burst < 0.15f -> burst / 0.15f
                            burst > 0.62f -> ((1f - burst) / 0.38f).coerceIn(0f, 1f)
                            else -> 1f
                        } * 0.92f

                        val palette = listOf(
                            primaryColor,
                            tertiaryColor,
                            secondaryColor,
                            accentSoftColor
                        )
                        val maxTravel = ringRadius * 0.42f

                        CELEBRATION_PARTICLES.forEach { particle ->
                            val travel = ringRadius * 0.88f + maxTravel * particle.distanceFactor * burst
                            val gravityDrift = 10.dp.toPx() * burst * burst
                            val px = center.x + cos(particle.angleRad) * travel
                            val py = center.y + sin(particle.angleRad) * travel + gravityDrift
                            val pColor = palette[particle.colorSlot].copy(alpha = particleAlpha)
                            val pRadius = particle.radiusDp.dp.toPx() * (1f - 0.25f * burst)

                            if (particle.isPill) {
                                val angleDeg = (particle.angleRad * (180f / PI.toFloat())) +
                                    particle.rotationSpeedDeg * burst
                                rotate(degrees = angleDeg, pivot = Offset(px, py)) {
                                    drawRoundRect(
                                        color = pColor,
                                        topLeft = Offset(px - pRadius * 1.4f, py - pRadius * 0.65f),
                                        size = Size(pRadius * 2.8f, pRadius * 1.3f),
                                        cornerRadius = CornerRadius(pRadius, pRadius)
                                    )
                                }
                            } else {
                                drawCircle(
                                    color = pColor,
                                    radius = pRadius,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$progressPct%",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 34.sp
                    )
                    Text(
                        text = stringResource(R.string.today_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = badgeContainerColor,
                border = if (isAllCompleted) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                } else {
                    null
                },
                modifier = Modifier.testTag("today_completion_badge")
            ) {
                AnimatedContent(
                    targetState = isAllCompleted,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
                            fadeOut(tween(160))
                    },
                    label = "completion_badge_content"
                ) { allDone ->
                    if (allDone) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = badgeContentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.today_all_habits_completed, totalCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeContentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.today_habits_completed_count, completedCount, totalCount),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeContentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
