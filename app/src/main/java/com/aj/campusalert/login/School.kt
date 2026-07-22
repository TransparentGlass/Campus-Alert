package com.aj.campusalert.login

import com.google.firebase.firestore.DocumentId

data class School(
    @DocumentId val id: String = "",
    val name: String = "",
)
