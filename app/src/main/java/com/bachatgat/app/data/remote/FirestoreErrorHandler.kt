package com.bachatgat.app.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

object FirestoreErrorHandler {

    private const val TAG = "FirestoreError"

    fun handleFirestoreError(
        exception: Exception,
        operationType: OperationType,
        path: String?
    ): String {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val providerArray = JSONArray()
        currentUser?.providerData?.forEach { info ->
            providerArray.put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: JSONObject.NULL)
                    put("email", info.email ?: JSONObject.NULL)
                    put("photoUrl", info.photoUrl?.toString() ?: JSONObject.NULL)
                }
            )
        }

        val errJson = JSONObject().apply {
            put("error", exception.message ?: exception.toString())
            put("operationType", operationType.value)
            put("path", path ?: JSONObject.NULL)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", currentUser?.uid ?: JSONObject.NULL)
                    put("email", currentUser?.email ?: JSONObject.NULL)
                    put("emailVerified", currentUser?.isEmailVerified ?: false)
                    put("isAnonymous", currentUser?.isAnonymous ?: false)
                    put("providerInfo", providerArray)
                }
            )
        }

        Log.e(TAG, errJson.toString(), exception)

        val rawMsg = exception.message.orEmpty()
        val code = (exception as? FirebaseFirestoreException)?.code
        val isQuota = code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ||
            rawMsg.contains("Quota exceeded", ignoreCase = true)

        return when {
            currentUser == null ->
                "Firebase लॉगिन सत्र उपलब्ध नाही. कृपया पुन्हा प्रवेश करा."
            isQuota ->
                "आजची क्लाउड मर्यादा पूर्ण झाली आहे. तुमची माहिती मोबाईलमध्ये सुरक्षित आहे; उद्या पुन्हा सिंक होईल."
            code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "इंटरनेट किंवा सर्व्हर संपर्क उपलब्ध नाही ($code). माहिती मोबाईलवर सुरक्षित जतन झाली आहे."
            code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Firebase ओळख पडताळणी कालबाह्य झाली आहे. कृपया 'बाहेर' वर क्लिक करून पुन्हा प्रवेश करा."
            code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firebase डेटा परवानगी नाकारली ($code). कृपया अ‍ॅप अद्ययावत करा किंवा पुन्हा प्रवेश करा."
            code == FirebaseFirestoreException.Code.INVALID_ARGUMENT ||
                code == FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Firebase सिंक माहिती पडताळणी त्रुटी ($code)."
            code != null ->
                "क्लाउड सिंकमध्ये अडचण आली ($code). स्थानिक माहिती सुरक्षित आहे."
            else -> {
                val hint = rawMsg.take(60).takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                "क्लाउड सिंकमध्ये अडचण आली$hint. स्थानिक माहिती सुरक्षित आहे."
            }
        }
    }
}
