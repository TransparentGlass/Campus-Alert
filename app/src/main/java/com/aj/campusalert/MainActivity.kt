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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aj.campusalert.ui.theme.CampusAlertTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        checkAndRequestNotificationPerms()

        setContent {
            CampusAlertTheme {
                Scaffold(modifier = Modifier.fillMaxSize(), ) { innerPadding ->
                    val viewModel: LockdownViewModel = viewModel(factory = LockdownViewModelFactory(
                        LockdownRepositoryImpl(LocalContext.current)))
                    var isLoggedIn by remember { mutableStateOf(false) }
                    val lockdownState by viewModel.isLockdownActive.collectAsState()

                    if (isLoggedIn) {

                        if (lockdownState) {
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.BottomCenter) {
                                LockdownScreen(modifier = Modifier.padding(20.dp))
                            }
                        } else {

                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.BottomCenter) {
                                PanicButtonScreen(modifier = Modifier.padding(bottom = 20.dp))
                            }
                        }
                    } else {
                        LoginScreen(onLoginSuccess = { isLoggedIn = true })
                    }
                }
            }
        }

    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        isGranted: Boolean ->
        if (!isGranted){
            Log.w("Permissions", "Notification permission denied")
        }
    }

    private fun checkAndRequestNotificationPerms(){
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        when{
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED -> {}

            ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) -> {
                //TODO: Show rationale UI
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            !ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS).let {
                it == PackageManager.PERMISSION_GRANTED
            } -> {
                // Ambiguous case: could be "never asked" OR "permanently denied" —
                // Android gives you no direct boolean for "permanently denied" specifically.
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                // If .launch() returns false instantly with no dialog shown, that's your
                // signal it was permanently denied — show a UI prompting openAppNotificationSettings()
            }
        }
    }
}



sealed class TriggerState {
    object Idle : TriggerState()
    object Sending : TriggerState()
    object Sent : TriggerState()
    object Failed : TriggerState()
}

@Composable
fun PanicButtonScreen(modifier: Modifier = Modifier) {
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var triggerState by remember { mutableStateOf<TriggerState>(TriggerState.Idle) }
    val holdDurationMs = 1400
    val viewModel: LockdownViewModel = viewModel(factory = LockdownViewModelFactory(
        LockdownRepositoryImpl(LocalContext.current)))


    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { holdProgress }, modifier = Modifier.size(190.dp), trackColor = Color.Black)
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(Color.Red)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                val startTime = System.currentTimeMillis()
                                coroutineScope {
                                    val progressJob = launch {
                                        while (true) {
                                            val elapsed = System.currentTimeMillis() - startTime

                                            holdProgress = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)

                                            if (elapsed >= holdDurationMs) {
                                                val success = viewModel.triggerStatus("School 123", true)
                                                triggerState = if (success) {
                                                    println("Sent")
                                                    TriggerState.Sent

                                                } else {
                                                    TriggerState.Failed
                                                }
                                                break
                                            }
                                            delay(16L)
                                        }
                                    }
                                    tryAwaitRelease()
                                    progressJob.cancel()
                                    if (holdProgress < 1f) {
                                        holdProgress = 0f
                                    }
                                }
                            }
                        )
                    }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (triggerState) {
            is TriggerState.Sending -> Text("Sending alert...")
            is TriggerState.Sent -> {Text("Alert sent successfully")}
            is TriggerState.Failed -> Text("Failed to send — check connection")
            is TriggerState.Idle -> Text("")
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoggingIn by remember { mutableStateOf(false) }
    var fcmToken by remember { mutableStateOf("Loading...") }

    LaunchedEffect(Unit) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                fcmToken = task.result
            } else {
                fcmToken = "Failed to get token"
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Copy and Send the token to me $fcmToken",
            modifier = Modifier.padding(16.dp),
            fontSize = 10.sp
        )

        TextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") }
        )
        TextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") }
        )

        errorMessage?.let {
            Text(it, color = Color.Red)
        }

        Button(
            onClick = {
                if (email.isEmpty() || password.isEmpty()) {
                    errorMessage = "Please enter both email and password"
                    return@Button
                }

                errorMessage = null
                isLoggingIn = true

                FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        isLoggingIn = false
                        if (task.isSuccessful) {
                            Log.d("Auth", "Login successful: ${task.result.user?.uid}")
                            onLoginSuccess()
                        } else {
                            errorMessage = when (task.exception) {
                                is FirebaseAuthInvalidCredentialsException -> "Invalid email or password format"
                                is FirebaseAuthInvalidUserException -> "No account found with that email"
                                else -> "Login failed — check your connection and try again"
                            }
                            Log.w("Auth", "Login failed", task.exception)
                        }
                    }


            }
        ) {
            Text(if (isLoggingIn) "Logging in..." else "Log In")
        }
    }
}

//TODO: refactor this code to the standard architecture (with viewmodel and loginRepository)
//TODO: Refactor this screen to fit composable's navigation

@Composable
fun LockdownScreen(modifier: Modifier = Modifier){
    val viewModel: LockdownViewModel = viewModel(factory = LockdownViewModelFactory(
        LockdownRepositoryImpl(LocalContext.current)))
    val isLockdown by viewModel.isLockdownActive.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.CenterVertically)) {
        if (isLockdown) {
            Text("⚠️ SYSTEM IS UNDER LOCKDOWN")
        } else {
            Text("✅ System clear")
        }
        DeactivateLockdown(viewModel, "School 123")
    }
}
//TODO: School Id is initialized in login
//TODO: Admin dashboard

@Composable
fun DeactivateLockdown(viewModel: LockdownViewModel, schoolID: String){
    val scope = rememberCoroutineScope()
    var isSending by remember {mutableStateOf(false)}

    Button(onClick = {
        scope.launch {
            isSending = true
            viewModel.triggerStatus(schoolID, false)
            isSending = false

        }
    }, enabled = !isSending) {

        Text(if (isSending) "Sending" else "Deactivate Lockdown")
    }
}

