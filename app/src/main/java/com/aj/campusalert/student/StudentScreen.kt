package com.aj.campusalert.student

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.aj.campusalert.ui.theme.StudentTheme

enum class StudentTab(
    val label: String,
    val icon: ImageVector,
) {
    DASHBOARD("Dashboard", Icons.Default.Home),
    STATUS("Status", Icons.Default.List),
    PROFILE("Profile", Icons.Default.Person),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentScreen(
    lockdownState: Boolean,
    innerPadding: PaddingValues,
    onLogout: () -> Unit,
    viewModel: StudentViewModel,
    userName: String = "",
    userEmail: String = "",
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(StudentTab.DASHBOARD) }
    val uiState by viewModel.uiState.collectAsState()

    val isShowingAlert = lockdownState && selectedTab == StudentTab.DASHBOARD

    StudentTheme {
        Scaffold(
            topBar = {
                if (!isShowingAlert) {
                    CenterAlignedTopAppBar(
                        title = { Text("CampusAlert") },
                        colors =
                            TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                    )
                }
            },
            bottomBar = {
                if (!isShowingAlert) {
                    NavigationBar {
                        StudentTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
            modifier = modifier.padding(innerPadding),
        ) { padding ->
            if (isShowingAlert) {
                StudentLockdownAlert(
                    reportedStatus = uiState.reportedStatus,
                    onReportStatus = { viewModel.reportStatus(it) },
                    submitState = uiState.submitState,
                )
            } else {
                when (selectedTab) {
                    StudentTab.DASHBOARD ->
                        StudentDashboardTab(
                            lockdownState = lockdownState,
                            emergencyContacts = uiState.emergencyContacts,
                            modifier = Modifier.padding(padding),
                        )
                    StudentTab.STATUS ->
                        StudentStatusTab(
                            isLockdownActive = lockdownState,
                            reportedStatus = uiState.reportedStatus,
                            onReportStatus = { viewModel.reportStatus(it) },
                            modifier = Modifier.padding(padding),
                        )
                    StudentTab.PROFILE ->
                        StudentProfileTab(
                            onLogout = onLogout,
                            userName = userName,
                            userEmail = userEmail,
                            userSchoolId = viewModel.schoolId(),
                            modifier = Modifier.padding(padding),
                        )
                }
            }
        }
    }
}
