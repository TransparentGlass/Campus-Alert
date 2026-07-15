package com.aj.campusalert

import android.util.Log
import com.aj.campusalert.data.FCMRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class FakeFCMRepo : FCMRepository {
    override suspend fun sendToken(): Boolean {
        val token = "TestToken123"
        return withContext(Dispatchers.IO) {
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
                client.newCall(request).execute().use { response -> response.isSuccessful }
            } catch (e: Exception) {
                Log.w("FCM_TOKEN", "Token registration failed: ${e.message}")
                false
            }
        }
    }

    override suspend fun getToken() {
        return
    }
}
