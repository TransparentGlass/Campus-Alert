package com.aj.campusalert.data

// TODO: When the database and registration is integrated, do this next.
interface FCMRepository {
    suspend fun getToken()

    suspend fun sendToken(): Boolean
}
