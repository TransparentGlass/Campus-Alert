// LockdownRepositoryImpl.kt
package com.aj.campusalert

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.aj.campusalert.data.LockdownRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

// Name of the actual file in the disk stored in the phone's private storage
private val Context.lockdownDataStore by preferencesDataStore(name = "lockdown_prefs")

class LockdownRepositoryImpl(
    private val context: Context,
) : LockdownRepository {
    // This line contains the variable that will persist the data to disk
    private val isLockdownActiveKey = booleanPreferencesKey("is_lockdown_active")

    override val isLockdownActive: Flow<Boolean> =
        context.lockdownDataStore.data
            .map { prefs -> prefs[isLockdownActiveKey] ?: false }

    suspend fun setLockdownActive(active: Boolean) {
        context.lockdownDataStore.edit { prefs ->
            prefs[isLockdownActiveKey] = active
        }
    }

    override suspend fun triggerStatus(
        schoolID: String,
        lockdown: Boolean,
    ): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val token =
                    FirebaseAuth
                        .getInstance()
                        .currentUser
                        ?.getIdToken(false)
                        ?.await()
                        ?: return@withContext false

                val idToken = token.token ?: return@withContext false

                val client = OkHttpClient()

                val json =
                    when (lockdown) {
                        true -> {
                            """{"schoolId":"$schoolID", 
                            |"type" : "LOCKDOWN"
                            |}
                            """.trimMargin()
                        }

                        false -> {
                            """{"schoolId":"$schoolID", 
                            |"type" : "ALL_CLEAR"
                            |}
                            """.trimMargin()
                        }
                    }
                val body = json.toRequestBody("application/json".toMediaType())

                val request =
                    Request
                        .Builder()
                        .url("https://campus-alert-worker.campus-alert-worker.workers.dev/")
                        .addHeader("Authorization", "Bearer $idToken")
                        .post(body)
                        .build()

                client.newCall(request).execute().use { response -> response.isSuccessful }
            } catch (e: Exception) {
                println("Network error: ${e.message}")
                false
            }
        }
    }
}
