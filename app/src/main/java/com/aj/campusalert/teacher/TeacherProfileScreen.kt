package com.aj.campusalert.teacher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Teacher profile/settings screen.
 * Per spec 4.3: shows Name, Email, Role ("Teacher"), School ID, and a logout button.
 */
@Composable
fun TeacherProfileScreen(
    onLogout: () -> Unit,
    userName: String = "",
    userEmail: String = "",
    userSchoolId: String = "",
    modifier: Modifier = Modifier,
) {
    val displayName = userName.ifBlank { userEmail.substringBefore("@").replaceFirstChar { it.uppercase() } }
    val displayEmail = userEmail.ifBlank { "teacher@campus.edu" }
    val displaySchoolId = userSchoolId.ifBlank { "SCH-001" }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Profile & Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                TeacherProfileRow(label = "Name", value = displayName)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                TeacherProfileRow(label = "Email", value = displayEmail)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                TeacherProfileRow(label = "Role", value = "Teacher")
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                TeacherProfileRow(label = "School ID", value = displaySchoolId)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onLogout,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                ),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(
                text = "Logout",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TeacherProfileRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
