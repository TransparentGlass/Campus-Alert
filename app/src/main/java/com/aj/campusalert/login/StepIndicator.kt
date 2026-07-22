package com.aj.campusalert.login

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/**
 * A step indicator showing progress with animated dots.
 * - Completed steps are shown in primary color
 * - Current step is highlighted
 * - Future steps are dimmed
 */
@Composable
fun StepIndicator(
    currentStep: Int,
    totalSteps: Int = 3,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (step in 1..totalSteps) {
            val isCompleted = step < currentStep
            val isCurrent = step == currentStep

            val backgroundColor by animateColorAsState(
                targetValue =
                    when {
                        isCompleted || isCurrent -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                animationSpec = tween(durationMillis = 300),
                label = "stepDotColor",
            )

            val sizeValue = if (isCurrent) 12.dp else 8.dp

            Box(
                modifier =
                    Modifier
                        .size(sizeValue)
                        .clip(CircleShape)
                        .background(backgroundColor),
            )

            // Add connector line between dots
            if (step < totalSteps) {
                val lineColor by animateColorAsState(
                    targetValue =
                        if (step < currentStep) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    animationSpec = tween(durationMillis = 300),
                    label = "stepLineColor",
                )

                Box(
                    modifier =
                        Modifier
                            .size(width = 32.dp, height = 2.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(lineColor),
                )
            }
        }
    }
}
