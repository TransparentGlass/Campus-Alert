package com.aj.campusalert

import android.R
import android.view.View
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aj.campusalert.data.LockdownRepository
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

class LockdownViewModel(private val repository: LockdownRepository): ViewModel() {
    val isLockdownActive: StateFlow<Boolean> = repository.isLockdownActive.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )


    suspend fun triggerStatus(schoolID: String, lockdown: Boolean): Boolean {
        return repository.triggerStatus(schoolID, lockdown)
    }
}

class LockdownViewModelFactory(
    private val repository: LockdownRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return LockdownViewModel(repository) as T
    }
}