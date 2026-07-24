package com.aj.campusalert.teacher

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aj.campusalert.LockdownViewModel
import com.aj.campusalert.ui.components.HoldToActivateButton
import com.aj.campusalert.ui.components.HoldToActivateButtonConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val TAG = "PanicButton"

/**
 * Teacher home screen.
 *
 * Normal (no lockdown):
 * - Panic button (HoldToActivateButton) centered on screen
 * - Settings gear icon in top-right for profile access
 *
 * Lockdown active:
 * - TeacherLockdownBanner shown prominently at top
 * - Panic button hidden
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherScreen(
    lockdownState: Boolean,
    innerPadding: PaddingValues,
    lockdownVM: LockdownViewModel,
    coroutineScope: CoroutineScope,
    onLogout: () -> Unit,
    schoolId: String,
    userName: String = "",
    userEmail: String = "",
    modifier: Modifier = Modifier,
) {
    var showProfile by remember { mutableStateOf(false) }
    var isDeactivating by remember { mutableStateOf(false) }

    if (showProfile) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Profile") },
                    navigationIcon = {
                        IconButton(onClick = { showProfile = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to main screen",
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                )
            },
            modifier = modifier.padding(innerPadding),
        ) { padding ->
            TeacherProfileScreen(
                onLogout = onLogout,
                userName = userName,
                userEmail = userEmail,
                userSchoolId = schoolId,
                modifier = Modifier.padding(padding),
            )
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("CampusAlert") },
                    actions = {
                        IconButton(onClick = { showProfile = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Profile & Settings",
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                )
            },
            modifier = modifier.padding(innerPadding),
        ) { padding ->
            if (lockdownState) {
                // Lockdown active — show banner instead of panic button
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                ) {
                    TeacherLockdownBanner(
                        onDeactivate = {
                            coroutineScope.launch {
                                isDeactivating = true
                                lockdownVM.triggerStatus(schoolId, false)
                                isDeactivating = false
                            }
                        },
                        isDeactivating = isDeactivating,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Status info
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Lockdown is currently active.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Emergency services have been notified.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        )
                    }
                }
            } else {
                // Normal — show panic button
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    HoldToActivateButton(
                        config =
                            HoldToActivateButtonConfig(
                                title = "Emergency Alert",
                                description = "Hold to notify campus security",
                                color = MaterialTheme.colorScheme.primary,
                                centerText = "HOLD",
                                durationMs = 3000L,
                                size = 200.dp,
                            ),
                        onHoldStart = {
                            Log.d(TAG, "Hold started")
                        },
                        onHoldCancel = {
                            Log.d(TAG, "Hold cancelled")
                        },
                        onComplete = {
                            coroutineScope.launch {
                                val success = lockdownVM.triggerStatus(schoolId, true)
                                Log.d(TAG, if (success) "Alert sent" else "Failed")
                            }
                        },
                        modifier = Modifier.padding(bottom = 20.dp),
                    )
                }
            }
        }
    }
}
