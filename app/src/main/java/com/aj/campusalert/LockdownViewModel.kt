package com.aj.campusalert

import android.R
import android.view.View
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class LockdownViewModel(private val repository: LockdownRepository): ViewModel(){
    val isLockdownActive: StateFlow<Boolean> = repository.isLockdownActive.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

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


    suspend fun triggerStatus(schoolID: String, lockdown: Boolean) : Boolean{
        return withContext(Dispatchers.IO){
            try {
                val token = FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()
                    ?: return@withContext false

                val idToken= token.token ?: return@withContext false

                val client = OkHttpClient()

                val json = when (lockdown) {
                    true -> {
                         """{"schoolID":"$schoolID", 
                            |"type" : "LOCKDOWN"
                            |}""".trimMargin()
                    }
                    false -> {
                        """{"schoolID":"$schoolID", 
                            |"type" : "ALL_CLEAR"
                            |}""".trimMargin()
                }
            }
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
}