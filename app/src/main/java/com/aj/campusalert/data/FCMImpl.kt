package com.aj.campusalert.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlin.coroutines.resume

// TODO: To be developed. On hiatus
class FCMImpl {
    suspend fun sendToken() {
        val token = getFcmToken() ?: return

        withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient()
                val json = """{"token":"$token"}"""
                val body = json.toRequestBody("application/json".toMediaType())
                val request =
                    Request
                        .Builder()
                        .url("https://campus-alert-worker.workers.dev/register-token")
                        .post(body)
                        .build()
                client.newCall(request).execute().use { }
            } catch (e: Exception) {
                Log.w("FCM_TOKEN", "Token registration failed: ${e.message}")
            }
        }
    }

    private suspend fun getFcmToken(): String? =
        suspendCancellableCoroutine { continuation ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.w("FCM_TOKEN", "Fetching FCM registration token failed", task.exception)
                    continuation.resume(null)
                } else {
                    continuation.resume(task.result)
                }
            }
        }

    fun getAuth(
        email: String,
        password: String,
        onLoginSuccess: () -> Unit,
    ) {
        var isLoggingIn = false
        var errorMessage = ""
        FirebaseAuth
            .getInstance()
            .signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                isLoggingIn = false
                if (task.isSuccessful) {
                    Log.d("Auth", "Login successful: ${task.result.user?.uid}")
                    onLoginSuccess()
                } else {
                    errorMessage =
                        when (task.exception) {
                            is FirebaseAuthInvalidCredentialsException -> "Invalid email or password format"
                            is FirebaseAuthInvalidUserException -> "No account found with that email"
                            else -> "Login failed — check your connection and try again"
                        }
                    Log.w("Auth", "Login failed", task.exception)
                }
            }
    }
}
