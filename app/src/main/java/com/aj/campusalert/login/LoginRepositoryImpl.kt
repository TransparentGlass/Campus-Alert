package com.aj.campusalert.login

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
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
) : LoginRepository {
    private val rememberMeKey = booleanPreferencesKey("remember_me")

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Login failed - no UID"))
            Result.success(uid)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Invalid email or password format"))
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("No account found with that email"))
        } catch (e: Exception) {
            Result.failure(Exception("Login failed — check your connection and try again"))
        }
    }

    override suspend fun signUp(
        email: String,
        password: String,
    ): Result<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Sign up failed - no UID"))
            Result.success(uid)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("An account already exists with this email"))
        } catch (e: IllegalArgumentException) {
            Result.failure(Exception("Invalid email or weak password"))
        } catch (e: Exception) {
            Result.failure(Exception("Sign up failed — check your connection and try again"))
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
