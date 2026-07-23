package com.aj.campusalert.student

import com.aj.campusalert.data.LockdownRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Fake LockdownRepository for testing StudentViewModel.
 * Follows the same pattern as FakeLoginRepository and FakeFirestoreRepository.
 */
class FakeLockdownRepository : LockdownRepository {
    private val _isLockdownActive = MutableStateFlow(false)
    override val isLockdownActive: Flow<Boolean> = _isLockdownActive

    var triggerStatusResult: Boolean = true
    var lastTriggerSchoolID: String? = null
    var lastTriggerLockdown: Boolean? = null

    override suspend fun triggerStatus(
        schoolID: String,
        lockdown: Boolean,
    ): Boolean {
        lastTriggerSchoolID = schoolID
        lastTriggerLockdown = lockdown
        _isLockdownActive.value = lockdown
        return triggerStatusResult
    }

    fun setLockdownActive(active: Boolean) {
        _isLockdownActive.value = active
    }
}
