package com.aj.campusalert.login

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
    private val uidKey = stringPreferencesKey("session_uid")
    private val roleKey = stringPreferencesKey("session_role")
    private val schoolIdKey = stringPreferencesKey("session_school_id")
    private val nameKey = stringPreferencesKey("session_name")
    private val emailKey = stringPreferencesKey("session_email")

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<UserSession> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Login failed - no UID"))

            // Look up user mapping (schoolId + role) stored at users/{uid} during sign-up
            val mapping = firestore.getUserMapping(uid)
            var schoolId = mapping.getOrNull()?.schoolId ?: ""
            var role = mapping.getOrNull()?.role

            if (schoolId.isBlank() || role == null) {
                // Mapping failed — fallback: try getUserSchoolId and getUserRole
                schoolId = firestore.getUserSchoolId(uid).getOrElse { "" }
                val fallbackRole =
                    if (schoolId.isNotBlank()) {
                        firestore.getUserRole(uid, schoolId).getOrNull()
                    } else {
                        null
                    }
                role = fallbackRole
            }

            if (schoolId.isBlank() || role == null) {
                // Final fallback: search across all schools
                val findResult = firestore.findUserAcrossAllSchools(uid)
                if (findResult.isSuccess) {
                    val (foundSchoolId, foundRole) = findResult.getOrThrow()
                    schoolId = foundSchoolId
                    role = foundRole
                }
            }

            // Final defaults if everything fails
            if (schoolId.isBlank()) schoolId = "School 123"
            if (role == null) role = UserRole.STUDENT

            // Fetch real display name from Firestore
            val displayName =
                firestore
                    .getUserDisplayName(uid, schoolId, role)
                    .getOrElse { email.substringBefore("@").replaceFirstChar { it.uppercase() } }

            val fcmToken = firestore.getFcmToken().getOrNull()
            val user: UserProfile =
                when (role) {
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

    override suspend fun saveSession(session: UserSession) {
        context.loginDataStore.edit { prefs ->
            prefs[uidKey] = session.uid
            prefs[roleKey] = session.role.name
            prefs[schoolIdKey] = session.schoolId
            prefs[nameKey] = session.name
            prefs[emailKey] = session.email
        }
    }

    override suspend fun restoreSession(): UserSession? {
        val prefs = context.loginDataStore.data.first()
        val uid = prefs[uidKey] ?: return null
        val roleStr = prefs[roleKey] ?: return null
        val schoolId = prefs[schoolIdKey] ?: return null
        val role =
            try {
                UserRole.valueOf(roleStr)
            } catch (e: IllegalArgumentException) {
                return null
            }
        return UserSession(
            uid = uid,
            role = role,
            schoolId = schoolId,
            email = prefs[emailKey] ?: "",
            name = prefs[nameKey] ?: "",
        )
    }

    override suspend fun clearSession() {
        context.loginDataStore.edit { prefs ->
            prefs.remove(uidKey)
            prefs.remove(roleKey)
            prefs.remove(schoolIdKey)
            prefs.remove(nameKey)
            prefs.remove(emailKey)
        }
    }
}
