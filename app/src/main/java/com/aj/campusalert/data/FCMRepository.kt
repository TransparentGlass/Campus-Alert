package com.aj.campusalert.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException


//TODO: When the database and registration is integrated, do this next.
interface FCMRepository {
    suspend fun getToken();
    suspend fun sendToken(): Boolean;

    }
