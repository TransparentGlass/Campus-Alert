package com.aj.campusalert

import com.aj.campusalert.data.LockdownRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeLockdownRepo : LockdownRepository {
    override val isLockdownActive = MutableStateFlow(false)
    var triggerStatusResult = true // control what the fake returns

    override suspend fun triggerStatus(
        schoolID: String,
        lockdown: Boolean,
    ): Boolean = triggerStatusResult
}
