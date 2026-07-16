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
import com.google.firebase.firestore.FirebaseFirestoreException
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
    ): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Login failed - no UID"))
            // TODO: Add update to the database when success
            // TODO: Implement school id, and Student or Teacher role in the register procedure
            // Default role teacher; Multiple roles yet to be implemented
            val fcmToken = firestore.getFcmToken().getOrNull()
            val user = UserProfile.Teacher(name = email, schoolID = "SchoolID", uid)
            firestore.updateFcmToken(user, uid, fcmToken)
            Result.success(uid)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Invalid email or password format"))
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("No account found with that email"))
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied in the database"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Login failed — check your connection and try again"))
                }

                else -> {
                    Result.failure(Exception("Something went wrong in the database"))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message))
        }
    }

    override suspend fun signUp(
        email: String,
        password: String,
    ): Result<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid =
                result.user?.uid ?: return Result.failure(Exception("Sign up failed - no UID"))
            val user = UserProfile.Teacher(email, schoolID = "SchoolID", uid)
            firestore.addUserToDB(user = user, phoneNumber = "09XXXXXXXX", uid)
            Result.success(uid)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("An account already exists with this email"))
        } catch (e: IllegalArgumentException) {
            Result.failure(Exception("Invalid email or weak password"))
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied in the database"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Login failed — check your connection and try again"))
                }

                else -> {
                    Result.failure(Exception("Something went wrong in the database"))
                }
            }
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
}
