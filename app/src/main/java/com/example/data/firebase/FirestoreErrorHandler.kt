package com.example.data.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = FirebaseAuth.getInstance().currentUser
    val code = (rootError as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN"

    val errorInfoJson = JSONObject().apply {
        put("code", code)
        put("operationType", operationType.value)
        put("path", path.orEmpty())
        put("hasUser", currentUser != null)
        put("providerCount", currentUser?.providerData?.size ?: 0)
        if (BuildConfig.DEBUG) {
            put("error", rootError.message ?: rootError.javaClass.simpleName)
        }
    }

    val jsonString = errorInfoJson.toString()
    if (BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    } else {
        Log.e("FirestoreError", "Firestore operation=${operationType.value} failed code=$code")
    }
    return jsonString
}
