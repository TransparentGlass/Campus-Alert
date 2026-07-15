package com.aj.campusalert.data

import android.content.Context
import android.util.Log
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.internal.concurrent.Task

class FirebaseRepositoryImpl : FirebaseRepo {
    override suspend fun addUserToDB(
        email: String,
        uid: String,
        role: String,
        schoolID: String,
        phoneNumber: String
    ) {
        val firestore = FirebaseFirestore.getInstance()

        val result = firestore.collection("users").document(uid).set(
            mapOf(
                "role" to role,
                "schoolID" to schoolID,
                "phoneNumber" to phoneNumber,
                "email" to email,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }


    override suspend fun createUser(email: String, password: String):  AuthResult{
        val result = FirebaseAuth.getInstance()
            .createUserWithEmailAndPassword(email, password)
            .await()

        return result
    }

    override suspend fun login(email: String, password: String): AuthResult {
        val firebaseAuth = FirebaseAuth.getInstance()
        val authResult = firebaseAuth
            .signInWithEmailAndPassword(email, password)
            .await()

        return authResult
    }
}



