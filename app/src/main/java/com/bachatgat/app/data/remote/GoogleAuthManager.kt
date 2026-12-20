package com.bachatgat.app.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.bachatgat.app.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data object NoSavedCredential : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

class GoogleAuthManager(
    private val auth: FirebaseAuth = Firebase.auth
) {
    /**
     * Silent startup attempt using previously authorized Google accounts only.
     * Uses a single credential option per GetCredentialRequest for API 36 safety.
     */
    suspend fun attemptAutoSignIn(activityContext: Context): GoogleSignInOutcome {
        return try {
            val hostContext = activityContext.findActivity() ?: activityContext
            val webClientId = hostContext.getString(R.string.default_web_client_id)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credentialManager = CredentialManager.create(hostContext)
            val response = credentialManager.getCredential(hostContext, request)
            signInWithCredentialResponse(response.credential)
        } catch (e: NoCredentialException) {
            Log.i(TAG, "No previously authorized Google credential for silent sign-in", e)
            GoogleSignInOutcome.NoSavedCredential
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent Google Sign-In cancelled", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Silent Google Sign-In skipped", e)
            GoogleSignInOutcome.NoSavedCredential
        }
    }

    /**
     * Interactive Google Sign-In triggered by the user tapping the Sign-In button.
     */
    suspend fun signInInteractive(activityContext: Context): GoogleSignInOutcome {
        return try {
            val hostContext = activityContext.findActivity() ?: activityContext
            val webClientId = hostContext.getString(R.string.default_web_client_id)
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credentialManager = CredentialManager.create(hostContext)
            val response = credentialManager.getCredential(hostContext, request)
            signInWithCredentialResponse(response.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In: ${e.errorMessage}", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            if (detail != null) {
                GoogleSignInOutcome.Error("प्रवेश पूर्ण होऊ शकला नाही: $detail")
            } else {
                GoogleSignInOutcome.Error("Google प्रवेश रद्द झाला (SHA-1 / OAuth तपासणी करा किंवा पुन्हा प्रयत्न करा).")
            }
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error: ${e.type} - ${e.errorMessage}", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.type
            GoogleSignInOutcome.Error("प्रवेश पूर्ण होऊ शकला नाही ($detail)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Interactive Google Sign-In failed", e)
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            GoogleSignInOutcome.Error("प्रवेश पूर्ण होऊ शकला नाही ($detail)")
        }
    }

    private suspend fun signInWithCredentialResponse(
        credential: androidx.credentials.Credential
    ): GoogleSignInOutcome {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return GoogleSignInOutcome.Error("खाते पडताळणी अपयशी ठरली. कृपया पुन्हा प्रयत्न करा.")
                GoogleSignInOutcome.Success(user)
            } catch (e: FirebaseAuthException) {
                Log.e(TAG, "Firebase Auth failed: ${e.errorCode} - ${e.message}", e)
                GoogleSignInOutcome.Error("Firebase प्रवेश अयशस्वी (${e.errorCode})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase credential exchange failed", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                GoogleSignInOutcome.Error("Firebase प्रवेश अयशस्वी ($detail)")
            }
        }
        return GoogleSignInOutcome.Error("अवैध ओळखपत्र प्राप्त झाले. कृपया पुन्हा प्रयत्न करा.")
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            auth.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { error ->
                Log.w(TAG, "Failed to clear credential state on sign-out", error)
            }
        }
    }

    private companion object {
        const val TAG = "Auth"
    }
}
