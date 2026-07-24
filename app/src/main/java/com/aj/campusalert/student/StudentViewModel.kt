package com.aj.campusalert.student

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aj.campusalert.data.EmergencyContact
import com.aj.campusalert.data.FirestoreRepository
import com.aj.campusalert.data.LockdownRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SubmitState { IDLE, PENDING, SUCCESS, ERROR }

data class StudentUiState(
    val isLockdownActive: Boolean = false,
    val reportedStatus: String? = null,
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val isLoading: Boolean = false,
    val submitState: SubmitState = SubmitState.IDLE,
)

class StudentViewModel(
    private val lockdownRepository: LockdownRepository,
    private val firestoreRepository: FirestoreRepository,
    private val uid: String,
    private val schoolId: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(StudentUiState())
    val uiState: StateFlow<StudentUiState> = _uiState.asStateFlow()

    init {
        // Observe lockdown state
        viewModelScope.launch {
            lockdownRepository.isLockdownActive.collect { active ->
                _uiState.value = _uiState.value.copy(isLockdownActive = active)
            }
        }

        // Load emergency contacts
        viewModelScope.launch {
            if (schoolId.isNotBlank()) {
                val result = firestoreRepository.getEmergencyContacts(schoolId)
                if (result.isSuccess) {
                    _uiState.value =
                        _uiState.value.copy(
                            emergencyContacts = result.getOrDefault(emptyList()),
                        )
                }
            }
        }
    }

    fun reportStatus(status: String?) {
        // Add in flight guard to prevent multiple updates
        if (uiState.value.submitState == SubmitState.PENDING) return
        if (status == null || uid.isBlank() || schoolId.isBlank()) return

        val prevStatus = uiState.value.reportedStatus

        _uiState.value =
            _uiState.value.copy(reportedStatus = status, submitState = SubmitState.PENDING)

        viewModelScope.launch {
            val result = firestoreRepository.updateStudentStatus(schoolId, uid, status)

            if (result.isFailure) {
                // Revert to previous status if failed
                _uiState.value =
                    _uiState.value.copy(submitState = SubmitState.ERROR, reportedStatus = prevStatus)
                Log.e(
                    "StudentViewModel",
                    "Failed to update student status",
                    result.exceptionOrNull(),
                )
            } else {
                _uiState.value = _uiState.value.copy(submitState = SubmitState.SUCCESS)
            }
        }
    }

    fun schoolId(): String = schoolId
}

class StudentViewModelFactory(
    private val lockdownRepository: LockdownRepository,
    private val firestoreRepository: FirestoreRepository,
    private val uid: String = "",
    private val schoolId: String = "",
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        StudentViewModel(lockdownRepository, firestoreRepository, uid, schoolId) as T
}
