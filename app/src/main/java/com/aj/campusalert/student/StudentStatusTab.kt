package com.aj.campusalert.student

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun StudentStatusTab(
    isLockdownActive: Boolean,
    reportedStatus: String?,
    onReportStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Status Report",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (!isLockdownActive) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "✅ No active lockdown",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No report needed at this time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    )
                }
            }
        } else {
            Text(
                text = "What's your status?",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(16.dp))

            StatusReportButton(
                text = "I'm Safe",
                emoji = "🟢",
                color = Color(0xFF16A34A),
                isSelected = reportedStatus == "safe",
                onClick = { onReportStatus("safe") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            StatusReportButton(
                text = "Need Help",
                emoji = "🟡",
                color = Color(0xFFCA8A04),
                isSelected = reportedStatus == "need_help",
                onClick = { onReportStatus("need_help") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            StatusReportButton(
                text = "Trapped / In Danger",
                emoji = "🔴",
                color = Color(0xFFDC2626),
                isSelected = reportedStatus == "trapped",
                onClick = { onReportStatus("trapped") },
            )

            if (reportedStatus != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                ) {
                    Text(
                        text = "✓ Status reported: ${
                            reportedStatus
                                .replace("_", " ")
                                .replaceFirstChar { it.uppercase() }
                        }",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusReportButton(
    text: String,
    emoji: String,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(64.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = if (isSelected) color else color.copy(alpha = 0.15f),
                contentColor = if (isSelected) Color.White else color,
            ),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(
            text = "$emoji  $text",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
