package com.aj.campusalert.login

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.aj.campusalert.data.FirestoreRepository
import com.aj.campusalert.data.FirestoreRepositoryImpl
import com.aj.campusalert.data.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

private val Context.loginDataStore by preferencesDataStore(name = "login_prefs")

class LoginRepositoryImpl(
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirestoreRepository = FirestoreRepositoryImpl(),
) : LoginRepository {
    private val rememberMeKey = booleanPreferencesKey("remember_me")

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<UserSession> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Login failed - no UID"))

            // Look up user mapping (schoolId + role) stored at users/{uid} during sign-up
            val mapping = firestore.getUserMapping(uid)
            val schoolId = mapping.getOrNull()?.schoolId
                ?: firestore.getUserSchoolId(uid).getOrElse { "School 123" }
            val role = mapping.getOrNull()?.role
                ?: firestore.getUserRole(uid, schoolId).getOrDefault(UserRole.STUDENT)

            // Fetch real display name from Firestore
            val displayName = firestore.getUserDisplayName(uid, schoolId, role)
                .getOrElse { email.substringBefore("@").replaceFirstChar { it.uppercase() } }

            val fcmToken = firestore.getFcmToken().getOrNull()
            val user: UserProfile = when (role) {
                UserRole.TEACHER -> UserProfile.Teacher(name = displayName, schoolID = schoolId, uid = uid)
                UserRole.STUDENT -> UserProfile.Student(name = displayName, schoolID = schoolId)
            }

            firestore.updateFcmToken(user, uid, fcmToken)
            Result.success(UserSession(uid = uid, role = role, schoolId = schoolId, email = email, name = displayName))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Invalid email or password format"))
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("No account found with that email"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message))
        }
    }

    override suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        schoolId: String,
        phoneNumber: String,
        role: UserRole,
    ): Result<UserSession> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid =
                result.user?.uid ?: return Result.failure(Exception("Sign up failed - no UID"))
            val name = "$firstName $lastName"
            val user: UserProfile =
                when (role) {
                    UserRole.TEACHER -> UserProfile.Teacher(name = name, schoolID = schoolId, uid = uid)
                    UserRole.STUDENT -> UserProfile.Student(name = name, schoolID = schoolId)
                }
            val firestoreResult =
                firestore.addUserToDB(user = user, phoneNumber = phoneNumber, uid = uid)

            if (firestoreResult.isFailure) {
                auth.currentUser?.delete()?.await()
                Result.failure(firestoreResult.exceptionOrNull() ?: Exception("Sign up failed"))
            } else {
                Result.success(UserSession(uid = uid, role = role, schoolId = schoolId, email = email, name = name))
            }
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("An account already exists with this email"))
        } catch (e: IllegalArgumentException) {
            Result.failure(Exception("Invalid email or weak password"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message))
        }
    }

    override suspend fun forgotPassword(email: String): Result<Unit> =
        try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to send password reset email"))
        }

    override suspend fun setRememberMe(enabled: Boolean) {
        context.loginDataStore.edit { prefs ->
            prefs[rememberMeKey] = enabled
        }
    }

    override suspend fun getRememberMe(): Boolean = context.loginDataStore.data.first()[rememberMeKey] ?: false

    override suspend fun getAllSchools(): Result<List<School>> = firestore.getAllSchools()
}
