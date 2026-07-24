package com.aj.campusalert.student

import com.aj.campusalert.firestore.FakeFirestoreRepository
import io.mockk.every
import io.mockk.mockkStatic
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

        mockkStatic(android.util.Log::class)
        every { android.util.Log.e(any(), any(), any()) } returns 0
        every { android.util.Log.d(any(), any()) } returns 0
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        uid: String = "test-uid",
        schoolId: String = "SCH-001",
    ): StudentViewModel =
        StudentViewModel(
            lockdownRepository = fakeLockdownRepo,
            firestoreRepository = fakeFirestoreRepo,
            uid = uid,
            schoolId = schoolId,
        )

    // --- Report Status ---

    @Test
    fun `reportStatus success updates state to SUCCESS and sets status`() =
        runTest {
            val vm = createViewModel()
            fakeFirestoreRepo.updateStudentStatusResult = Result.success(Unit)

            vm.reportStatus("safe")

            // Verify PENDING state immediately (before advanceUntilIdle)
            assertEquals(SubmitState.PENDING, vm.uiState.value.submitState)
            assertEquals("safe", vm.uiState.value.reportedStatus)

            advanceUntilIdle()

            // Verify SUCCESS state and repository call
            assertEquals(SubmitState.SUCCESS, vm.uiState.value.submitState)
            assertEquals("safe", vm.uiState.value.reportedStatus)
            assertEquals("test-uid", fakeFirestoreRepo.lastUpdateStudentStatusUid)
            assertEquals("safe", fakeFirestoreRepo.lastUpdateStudentStatusValue)
        }

    @Test
    fun `reportStatus failure reverts status and sets ERROR state`() =
        runTest {
            val vm = createViewModel()
            // 1. Set an initial successful status
            fakeFirestoreRepo.updateStudentStatusResult = Result.success(Unit)
            vm.reportStatus("safe")
            advanceUntilIdle()
            assertEquals("safe", vm.uiState.value.reportedStatus)

            // 2. Fail a subsequent status update
            fakeFirestoreRepo.updateStudentStatusResult = Result.failure(Exception("Network error"))
            vm.reportStatus("need_help")

            assertEquals(SubmitState.PENDING, vm.uiState.value.submitState)

            advanceUntilIdle()

            // 3. Verify state reverted to "safe" and state is ERROR
            assertEquals(SubmitState.ERROR, vm.uiState.value.submitState)
            assertEquals("safe", vm.uiState.value.reportedStatus)
        }

    @Test
    fun `reportStatus ignores call when already PENDING`() =
        runTest {
            val vm = createViewModel()
            fakeFirestoreRepo.updateStudentStatusResult = Result.success(Unit)

            // Trigger first report
            vm.reportStatus("safe")
            assertEquals(SubmitState.PENDING, vm.uiState.value.submitState)

            // Try to trigger second report while first is still in-flight
            vm.reportStatus("need_help")

            advanceUntilIdle()

            // Should have finished with the first status ("safe") and ignored the second
            assertEquals("safe", vm.uiState.value.reportedStatus)
        }

    @Test
    fun `reportStatus ignores null status or blank IDs`() =
        runTest {
            // Test with blank IDs
            val vm = createViewModel(uid = "", schoolId = "")
            vm.reportStatus("safe")
            assertEquals(SubmitState.IDLE, vm.uiState.value.submitState)

            // Test with null status
            val vm2 = createViewModel()
            vm2.reportStatus(null)
            assertEquals(SubmitState.IDLE, vm2.uiState.value.submitState)
        }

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
        runTest {
            val vm = createViewModel()

            vm.reportStatus("safe")
            advanceUntilIdle()

            vm.reportStatus("need_help")

            assertEquals("need_help", vm.uiState.value.reportedStatus)
        }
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
            val expected =
                listOf(
                    com.aj.campusalert.data
                        .EmergencyContact("Security", "911"),
                    com.aj.campusalert.data
                        .EmergencyContact("Health", "112"),
                )
            fakeFirestoreRepo.getEmergencyContactsResult = Result.success(expected)

            val vm = createViewModel()
            advanceUntilIdle()

            assertEquals(
                "Emergency contacts should be loaded from Firestore",
                2,
                vm.uiState.value.emergencyContacts.size,
            )
            assertEquals(
                "Security",
                vm.uiState.value.emergencyContacts[0]
                    .label,
            )
        }

    @Test
    fun `emergency contacts stay empty when fetch fails`() =
        runTest {
            fakeFirestoreRepo.getEmergencyContactsResult = Result.failure(Exception("Network error"))

            val vm = createViewModel()
            advanceUntilIdle()

            assertTrue(
                "Emergency contacts should remain empty on failure",
                vm.uiState.value.emergencyContacts
                    .isEmpty(),
            )
        }

    @Test
    fun `emergency contacts pass correct schoolId to repository`() =
        runTest {
            val vm =
                StudentViewModel(
                    lockdownRepository = fakeLockdownRepo,
                    firestoreRepository = fakeFirestoreRepo,
                    schoolId = "SCH-042",
                    uid = "test-uid",
                )
            advanceUntilIdle()

            assertEquals("SCH-042", fakeFirestoreRepo.lastGetEmergencyContactsSchoolId)
        }
}
