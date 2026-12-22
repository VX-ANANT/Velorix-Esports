package com.tournaments.velorix.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class OperationType {
    GET, LIST, CREATE, UPDATE, DELETE, WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String
) {
    val user = Firebase.auth.currentUser
    val payload = JSONObject().apply {
        put("error", error.message ?: error.javaClass.simpleName)
        put("operationType", operationType.name)
        put("path", path)
        put("uid", user?.uid ?: "unauthenticated")
        put("email", user?.email ?: "")
    }
    Log.e("VelorixFirestore", payload.toString(), error)
}
