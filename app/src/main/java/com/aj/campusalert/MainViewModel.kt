package com.aj.campusalert

import android.R
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aj.campusalert.data.FirebaseRepo
import com.aj.campusalert.data.FirebaseRepositoryImpl
import com.aj.campusalert.data.LockdownRepository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext


class LockdownViewModel(private val repository: LockdownRepository): ViewModel() {
    val isLockdownActive: StateFlow<Boolean> = repository.isLockdownActive.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )


    suspend fun triggerStatus(schoolID: String, lockdown: Boolean): Boolean {
        return repository.triggerStatus(schoolID, lockdown)
    }
}

class LockdownViewModelFactory(
    private val repository: LockdownRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return LockdownViewModel(repository) as T
    }
}

//do the sign in using createUserWithEmailAndPassword()

class RegisterViewModel(private val repository: FirebaseRepo): ViewModel(){
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    suspend fun RegisterUser(email: String, password: String, role:String, schoolID: String, phoneNumber: String){
        return withContext(Dispatchers.IO){
            try{

                val fcmToken = ""
                val authResult = repository.createUser(email, password)
                val uid = authResult.user?.uid ?: throw IllegalStateException("User creation succeeded but UID was null")

                repository.addUserToDB(email, uid, role, schoolID, phoneNumber)
            } catch (e: Exception){
                _errorMessage.value = when (e){
                    is FirebaseAuthUserCollisionException -> "Email already exists"
                    is FirebaseAuthWeakPasswordException -> "Weak password"
                    else -> "Registration failed — check your connection and try again"
                }
            }


        }
    }

}
class RegisterViewModelFactory(
    private val repository: FirebaseRepo
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return RegisterViewModel(repository) as T
    }
}

class LoginViewModel(private val repository: FirebaseRepo): ViewModel(){
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _isLoggingIn = MutableStateFlow<Boolean>(false)
    private val _isLoggedIn = MutableStateFlow<FirebaseUser?>(FirebaseAuth.getInstance().currentUser)
    val errorMessage: StateFlow<String?> = _errorMessage
    val isLoggingIn: StateFlow<Boolean> = _isLoggingIn
    val isLoggedIn: StateFlow<FirebaseUser?> = _isLoggedIn


    fun onLoginClicked(email: String, password: String){
        viewModelScope.launch {
            loginUser(email, password)
        }
    }
    suspend fun loginUser(email: String, password: String){

        if (email.isEmpty() || password.isEmpty()) {
            _errorMessage.value = "Please enter both email and password"
            return
        }
        return withContext(Dispatchers.IO){
            _isLoggingIn.value = true
            try {
                repository.login(email, password)
                _isLoggedIn.value = FirebaseAuth.getInstance().currentUser


                //If ever fcm token is faulty, continue to log in since it isn't important to trigger the lockdown.
                var fcmToken:String? = null
                try {
                    fcmToken = repository.getFcmToken()
                } catch (e: Exception){
                    Log.w("FCM Token Error","FCM is faulty. Continuing Log In...")
                }

                val uid = isLoggedIn.value?.uid ?: throw IllegalStateException("User Log in succeeded but UID was null")
                repository.updateFcmToken(uid, fcmToken)

            }catch (e: Exception){
                _errorMessage.value = when (e){
                    is FirebaseAuthInvalidCredentialsException -> "Invalid email or password format"
                    is FirebaseAuthInvalidUserException -> "No account found with that email"
                    is IllegalStateException -> "User Log in succeeded but UID was null"
                    is FirebaseFirestoreException -> "Database Error: ${e.message}"
                    else -> "Login failed — check your connection and try again"

                }

            } finally {
                _isLoggingIn.value = false
            }
        }
    }

}
class LoginViewModelFactory(private val repository: FirebaseRepo) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return LoginViewModel(repository) as T
    }
}