package com.aj.campusalert


import android.os.Bundle

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aj.campusalert.ui.theme.CampusAlertTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusAlertTheme {

                Scaffold(modifier = Modifier.fillMaxSize(), ) { innerPadding ->


                var isLoggedIn by remember { mutableStateOf(false) }

                    if (isLoggedIn){
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.BottomCenter){
                        ButtonTest(modifier = Modifier.padding(bottom = 20.dp))
                        }
                    } else {
                        LoginScreen(onLoginSuccess = {isLoggedIn = true})
                    }

                }

            }
        }

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w("FCM_TOKEN", "Fetching FCM registration token failed", task.exception)
                return@addOnCompleteListener
            }
            // Get new FCM registration token
            val token = task.result
            Log.d("FCM_TOKEN", "My FCM Token: $token")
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
fun ButtonTest(modifier: Modifier = Modifier) {
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var triggerState by remember { mutableStateOf<TriggerState>(TriggerState.Idle) }
    val holdDurationMs = 1400
    val scope = rememberCoroutineScope()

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
                                            println("Hold progress $holdProgress")
                                            if (elapsed >= holdDurationMs) {
                                                println("holding button")

                                                triggerState = TriggerState.Sending
                                                val success = triggerLockdown("test123")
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
            is TriggerState.Sent -> Text("Alert sent successfully")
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

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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


suspend fun triggerLockdown(schoolID: String): Boolean{
    return withContext(Dispatchers.IO){
        try {
            val token = FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()
                ?: return@withContext false

            val idToken= token.token ?: return@withContext false

            val client = OkHttpClient()
            val json = """{"schoolID":"$schoolID"}"""
            val body = json.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("https://campus-alert-worker.campus-alert-worker.workers.dev/")
                .addHeader("Authorization", "Bearer $idToken")
                .post(body)
                .build()

            client.newCall(request).execute().use{response -> response.isSuccessful}

        } catch (e: Exception){
            println("Network error: ${e.message}")
            false
        }
    }
}
