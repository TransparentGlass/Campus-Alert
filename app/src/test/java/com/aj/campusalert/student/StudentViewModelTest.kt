package com.aj.campusalert.student

import com.aj.campusalert.firestore.FakeFirestoreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests for StudentViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeLockdownRepo: FakeLockdownRepository
    private lateinit var fakeFirestoreRepo: FakeFirestoreRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeLockdownRepo = FakeLockdownRepository()
        fakeFirestoreRepo = FakeFirestoreRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): StudentViewModel =
        StudentViewModel(
            lockdownRepository = fakeLockdownRepo,
            firestoreRepository = fakeFirestoreRepo,
            schoolId = "SCH-001",
        )

    // --- Initial State ---

    @Test
    fun `initial state shows no lockdown`() {
        val vm = createViewModel()
        val state = vm.uiState.value

        assertFalse("Initial lockdown state should be false", state.isLockdownActive)
    }

    @Test
    fun `initial state has no reported status`() {
        val vm = createViewModel()
        val state = vm.uiState.value

        assertNull("Initial reported status should be null", state.reportedStatus)
    }

    @Test
    fun `initial state is not loading`() {
        val vm = createViewModel()
        val state = vm.uiState.value

        assertFalse("Initial loading state should be false", state.isLoading)
    }

    // --- Report Status ---

    @Test
    fun `reporting safe status updates ui state`() {
        val vm = createViewModel()

        vm.reportStatus("safe")

        assertEquals("safe", vm.uiState.value.reportedStatus)
    }

    @Test
    fun `reporting need_help status updates ui state`() {
        val vm = createViewModel()

        vm.reportStatus("need_help")

        assertEquals("need_help", vm.uiState.value.reportedStatus)
    }

    @Test
    fun `reporting trapped status updates ui state`() {
        val vm = createViewModel()

        vm.reportStatus("trapped")

        assertEquals("trapped", vm.uiState.value.reportedStatus)
    }

    @Test
    fun `reporting status can be overridden`() {
        val vm = createViewModel()

        vm.reportStatus("safe")
        vm.reportStatus("need_help")

        assertEquals("need_help", vm.uiState.value.reportedStatus)
    }

    @Test
    fun `reporting null status clears reported status`() {
        val vm = createViewModel()
        vm.reportStatus("safe")

        vm.reportStatus(null)

        assertNull("Reported status should be null after clearing", vm.uiState.value.reportedStatus)
    }

    // --- Lockdown State Changes ---

    @Test
    fun `viewmodel observes lockdown state changes`() =
        runTest {
            val vm = createViewModel()

            fakeLockdownRepo.setLockdownActive(true)
            advanceUntilIdle()

            assertTrue("Lockdown state should become true", vm.uiState.value.isLockdownActive)
        }

    @Test
    fun `viewmodel observes lockdown state clearing`() =
        runTest {
            fakeLockdownRepo.setLockdownActive(true)
            val vm = createViewModel()

            fakeLockdownRepo.setLockdownActive(false)
            advanceUntilIdle()

            assertFalse("Lockdown state should become false", vm.uiState.value.isLockdownActive)
        }

    // --- Emergency Contacts Loading ---

    @Test
    fun `emergency contacts are loaded on init`() =
        runTest {
            val expected = listOf(
                com.aj.campusalert.data.EmergencyContact("Security", "911"),
                com.aj.campusalert.data.EmergencyContact("Health", "112"),
            )
            fakeFirestoreRepo.getEmergencyContactsResult = Result.success(expected)

            val vm = createViewModel()
            advanceUntilIdle()

            assertEquals(
                "Emergency contacts should be loaded from Firestore",
                2,
                vm.uiState.value.emergencyContacts.size,
            )
            assertEquals("Security", vm.uiState.value.emergencyContacts[0].label)
        }

    @Test
    fun `emergency contacts stay empty when fetch fails`() =
        runTest {
            fakeFirestoreRepo.getEmergencyContactsResult = Result.failure(Exception("Network error"))

            val vm = createViewModel()
            advanceUntilIdle()

            assertTrue(
                "Emergency contacts should remain empty on failure",
                vm.uiState.value.emergencyContacts.isEmpty(),
            )
        }

    @Test
    fun `emergency contacts pass correct schoolId to repository`() =
        runTest {
            val vm = StudentViewModel(
                lockdownRepository = fakeLockdownRepo,
                firestoreRepository = fakeFirestoreRepo,
                schoolId = "SCH-042",
            )
            advanceUntilIdle()

            assertEquals("SCH-042", fakeFirestoreRepo.lastGetEmergencyContactsSchoolId)
        }
}
