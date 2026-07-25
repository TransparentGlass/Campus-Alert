package com.aj.campusalert.student

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun StudentProfileTab(
    onLogout: () -> Unit,
    userName: String = "",
    userEmail: String = "",
    userSchoolId: String = "",
    modifier: Modifier = Modifier,
) {
    val displayName = userName.ifBlank { userEmail.substringBefore("@").replaceFirstChar { it.uppercase() } }
    val displayEmail = userEmail.ifBlank { "student@campus.edu" }
    val displaySchoolId = userSchoolId.ifBlank { "SCH-001" }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Profile",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                ProfileRow(label = "Name", value = displayName)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                ProfileRow(label = "Email", value = displayEmail)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                ProfileRow(label = "Role", value = "Student")
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                ProfileRow(label = "School ID", value = displaySchoolId)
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
private fun ProfileRow(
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
