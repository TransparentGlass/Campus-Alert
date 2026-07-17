package com.aj.campusalert

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aj.campusalert.login.LoginRepositoryImpl
import com.aj.campusalert.login.LoginScreen
import com.aj.campusalert.login.LoginViewModelFactory
import com.aj.campusalert.ui.components.HoldToActivateButton
import com.aj.campusalert.ui.components.HoldToActivateButtonConfig
import com.aj.campusalert.ui.theme.CampusAlertTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val SCHOOL_ID = "School 123"
private const val TAG = "PanicButton"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkAndRequestNotificationPerms()
        setContent {
            CampusAlertTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(innerPadding = innerPadding)
                }
            }
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { isGranted: Boolean ->
            if (!isGranted) {
                Log.w("Permissions", "Notification permission denied")
            }
        }

    private fun checkAndRequestNotificationPerms() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED -> {}

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) -> {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            !ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS).let {
                it == PackageManager.PERMISSION_GRANTED
            } -> {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun MainScreen(innerPadding: PaddingValues) {
    val lockdownVM: LockdownViewModel =
        viewModel(
            factory =
                LockdownViewModelFactory(
                    LockdownRepositoryImpl(LocalContext.current),
                ),
        )
    val loginVM: com.aj.campusalert.login.LoginViewModel =
        viewModel(
            factory = LoginViewModelFactory(LoginRepositoryImpl(LocalContext.current)),
        )
    var isLoggedIn by remember { mutableStateOf(false) }
    val lockdownState by lockdownVM.isLockdownActive.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    if (isLoggedIn) {
        LoggedInContent(
            lockdownState = lockdownState,
            innerPadding = innerPadding,
            lockdownVM = lockdownVM,
            coroutineScope = coroutineScope,
        )
    } else {
        LoginScreen(
            viewModel = loginVM,
            onLoginSuccess = { isLoggedIn = true },
        )
    }
}

@Composable
private fun LoggedInContent(
    lockdownState: Boolean,
    innerPadding: PaddingValues,
    lockdownVM: LockdownViewModel,
    coroutineScope: CoroutineScope,
) {
    if (lockdownState) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentAlignment = Alignment.BottomCenter,
        ) {
            LockdownScreen(modifier = Modifier.padding(20.dp))
        }
    } else {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentAlignment = Alignment.BottomCenter,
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
                        val success = lockdownVM.triggerStatus(SCHOOL_ID, true)
                        Log.d(TAG, if (success) "Alert sent" else "Failed")
                    }
                },
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }
    }
}

@Composable
fun LockdownScreen(modifier: Modifier = Modifier) {
    val viewModel: LockdownViewModel =
        viewModel(
            factory =
                LockdownViewModelFactory(
                    LockdownRepositoryImpl(LocalContext.current),
                ),
        )
    val isLockdown by viewModel.isLockdownActive.collectAsState()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.CenterVertically),
    ) {
        if (isLockdown) {
            Text("⚠️ SYSTEM IS UNDER LOCKDOWN")
        } else {
            Text("✅ System clear")
        }
        DeactivateLockdown(viewModel, SCHOOL_ID)
    }
}

@Composable
fun DeactivateLockdown(
    viewModel: LockdownViewModel,
    schoolID: String,
) {
    val scope = rememberCoroutineScope()
    var isSending by remember { mutableStateOf(false) }

    Button(
        onClick = {
            scope.launch {
                isSending = true
                viewModel.triggerStatus(schoolID, false)
                isSending = false
            }
        },
        enabled = !isSending,
    ) {
        Text(if (isSending) "Sending" else "Deactivate Lockdown")
    }
}
