package com.aj.campusalert.data

import kotlinx.coroutines.flow.Flow

interface LockdownRepository {
    val isLockdownActive: Flow<Boolean>

    suspend fun triggerStatus(
        schoolID: String,
        lockdown: Boolean,
    ): Boolean
}
