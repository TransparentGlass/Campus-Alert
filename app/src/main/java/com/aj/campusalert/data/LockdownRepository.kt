// LockdownRepository.kt
package com.aj.campusalert

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

//Name of the actual file in the disk stored in the phone's private storage
private val Context.lockdownDataStore by preferencesDataStore(name = "lockdown_prefs")

class LockdownRepository(private val context: Context) {

//This line contains the variable that will persist the data to disk
    private val isLockdownActiveKey = booleanPreferencesKey("is_lockdown_active")

    val isLockdownActive: Flow<Boolean> = context.lockdownDataStore.data
        .map { prefs -> prefs[isLockdownActiveKey] ?: false }

    suspend fun setLockdownActive(active: Boolean) {
        context.lockdownDataStore.edit { prefs ->
            prefs[isLockdownActiveKey] = active
        }
    }
}