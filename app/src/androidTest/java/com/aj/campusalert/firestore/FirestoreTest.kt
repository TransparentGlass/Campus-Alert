package com.aj.campusalert.firestore

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aj.campusalert.data.FirestoreRepositoryImpl
import com.aj.campusalert.data.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FirestoreTest {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var repo: FirestoreRepositoryImpl

    @Before
    fun setup() {
        runTest {
            // 1. Point to Emulators
            auth = FirebaseAuth.getInstance()
            auth.useEmulator("10.0.2.2", 9099)

            firestore = FirebaseFirestore.getInstance()
            firestore.useEmulator("10.0.2.2", 8080)

            // 2. Inject configured firestore into repo
            repo = FirestoreRepositoryImpl(firestore)

            // 3. Create/Sign-in Test User
            try {
                auth.createUserWithEmailAndPassword("test@app.test", "password").await()
            } catch (e: Exception) {
                print(e.message)
            }
            auth.signInWithEmailAndPassword("test@app.test", "password").await()
        }
    }

    @After
    fun teardown() {
        runTest {
            // 1. Sign out the user so the next test starts fresh
            auth.signOut()
        }
    }

    @Test
    fun createUserInDatabase_Success() {
        runTest {
            val uid = auth.currentUser?.uid ?: throw IllegalStateException("No user!")
            val user = UserProfile.Teacher("test@app.test", "SchoolID", uid)

            val result = repo.addUserToDB(user, "09123456789", uid)

            assertTrue("Expected success, but got: ${result.exceptionOrNull()}", result.isSuccess)
        }
    }

    @Test
    fun updateFCMTokenInDatabase() {
        runTest {
            val uid = auth.currentUser?.uid ?: throw IllegalStateException("No user!")
            val user = UserProfile.Teacher("test@app.test", "SchoolID", uid)
            val fcmToken = "Test Token 123"
            val result = repo.updateFcmToken(user, uid, fcmToken)

            assertTrue("Expected success, but got: ${result.exceptionOrNull()}", result.isSuccess)
        }
    }
}
