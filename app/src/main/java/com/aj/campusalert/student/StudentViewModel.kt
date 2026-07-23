package com.aj.campusalert.student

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

data class StudentUiState(
    val isLockdownActive: Boolean = false,
    val reportedStatus: String? = null,
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val isLoading: Boolean = false,
)

class StudentViewModel(
    private val lockdownRepository: LockdownRepository,
    private val firestoreRepository: FirestoreRepository,
    private val uid: String = "",
    private val schoolId: String = "",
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
                    _uiState.value = _uiState.value.copy(
                        emergencyContacts = result.getOrDefault(emptyList()),
                    )
                }
            }
        }
    }

    fun reportStatus(status: String?) {
        _uiState.value = _uiState.value.copy(reportedStatus = status)
        if (status != null && uid.isNotBlank() && schoolId.isNotBlank()) {
            viewModelScope.launch {
                firestoreRepository.updateStudentStatus(schoolId, uid, status)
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
