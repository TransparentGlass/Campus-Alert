package com.aj.campusalert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aj.campusalert.data.LockdownRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class LockdownViewModel(
    private val repository: LockdownRepository,
) : ViewModel() {
    val isLockdownActive: StateFlow<Boolean> =
        repository.isLockdownActive.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    suspend fun triggerStatus(
        schoolID: String,
        lockdown: Boolean,
    ): Boolean = repository.triggerStatus(schoolID, lockdown)
}

class LockdownViewModelFactory(
    private val repository: LockdownRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return LockdownViewModel(repository) as T
    }
}
