package com.aj.campusalert.firestore

import com.aj.campusalert.data.FirestoreRepository
import com.aj.campusalert.data.UserProfile

class FakeFirestoreRepository : FirestoreRepository {
    // A simple in-memory storage for your tests
    private val fakeDatabase = mutableMapOf<String, UserProfile>()

    override suspend fun addUserToDB(user: UserProfile, phoneNumber: String, uid: String): Result<String> {
        // Just save it to your local map
        fakeDatabase[uid] = user
        return Result.success(uid)
    }

    override suspend fun getFcmToken(): Result<String> {
        return Result.success("fake-token")
    }

    override suspend fun updateFcmToken(user: UserProfile, uid: String, fcmToken: String?): Result<String> {
        // Simulate an update
        return Result.success("Updated")
    }
}
