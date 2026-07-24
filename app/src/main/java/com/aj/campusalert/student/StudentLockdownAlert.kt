package com.aj.campusalert.student

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview
@Composable
fun StudentLockdownAlertPreview() {
    StudentLockdownAlert(null, {}, Modifier, submitState = SubmitState.ERROR)
}

@Composable
fun StudentLockdownAlert(
    reportedStatus: String?,
    onReportStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
    submitState: SubmitState,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.95f),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "⚠️",
                style = MaterialTheme.typography.displayLarge,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "LOCKDOWN ACTIVE",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onError,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Stay in place. Lock doors. Remain silent. Wait for all-clear.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onError.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(32.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.onError.copy(alpha = 0.3f))

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Report your status:",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onError,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(modifier = Modifier.height(16.dp))

            AlertStatusButton(
                text = "I'm Safe",
                color = Color(0xFF16A34A),
                isSelected = reportedStatus == "safe",
                onClick = { onReportStatus("safe") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            AlertStatusButton(
                text = "Need Help",
                color = Color(0xFFCA8A04),
                isSelected = reportedStatus == "need_help",
                onClick = { onReportStatus("need_help") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            AlertStatusButton(
                text = "Trapped / In Danger",
                color = Color(0xFFDC2626),
                isSelected = reportedStatus == "trapped",
                onClick = { onReportStatus("trapped") },
            )

            if (reportedStatus != null) {
                val text =
                    when (submitState) {
                        SubmitState.PENDING -> "Submitting..."
                        SubmitState.ERROR -> "Failed to submit, please try again."
                        SubmitState.SUCCESS -> "✓ Status reported. Status can be updated at any time."
                        else -> "Are you safe?"
                    }

                Spacer(modifier = Modifier.height(24.dp))
                Surface(
                    color = MaterialTheme.colorScheme.onError.copy(alpha = 0.15f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = text,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onError,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertStatusButton(
    text: String,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = if (isSelected) color else color.copy(alpha = 0.3f),
                contentColor = MaterialTheme.colorScheme.onError,
            ),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
