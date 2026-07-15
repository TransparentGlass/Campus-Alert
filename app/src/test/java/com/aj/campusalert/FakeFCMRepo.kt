package com.aj.campusalert

import com.aj.campusalert.data.FCMRepository

class FakeFCMRepo : FCMRepository {
    override suspend fun sendToken(): Boolean {
        // Fake always succeeds without making network calls or using Android APIs
        return true
    }

    override suspend fun getToken() {
        return
    }
}
