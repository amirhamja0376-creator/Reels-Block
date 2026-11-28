package com.example.admin.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.admin.AdminApp
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AdminAuthRepository(private val context: Context) {

    private val auth: FirebaseAuth?
        get() = if (AdminApp.isFirebaseConfigured) FirebaseAuth.getInstance() else null

    private val credentialManager by lazy { CredentialManager.create(context) }

    fun currentUser(): FirebaseUser? = auth?.currentUser

    fun observeAuthState(): Flow<FirebaseUser?> {
        val firebaseAuth = auth ?: return flowOf(null)
        return callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { a ->
                trySend(a.currentUser)
            }
            firebaseAuth.addAuthStateListener(listener)
            trySend(firebaseAuth.currentUser)
            awaitClose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    /**
     * Strictly verifies Firebase Auth Custom Claim `admin == true` issued server-side.
     * If missing for the authorized admin email, attempts server-side `syncAdminClaim` Cloud Function
     * and refreshes the ID token. Never trusts email matching alone.
     */
    suspend fun checkIsVerifiedAdmin(forceRefresh: Boolean = false): Boolean {
        val user = auth?.currentUser ?: return false
        return try {
            var tokenResult = user.getIdToken(forceRefresh).awaitTask()
            var hasAdminClaim = (tokenResult.claims["admin"] as? Boolean) == true
            val isExpectedEmail = user.email.equals(AdminApp.AUTHORIZED_ADMIN_EMAIL, ignoreCase = true)

            if (!hasAdminClaim && isExpectedEmail) {
                runCatching {
                    FirebaseFunctions.getInstance()
                        .getHttpsCallable("syncAdminClaim")
                        .call()
                        .awaitTask()
                }
                tokenResult = user.getIdToken(true).awaitTask()
                hasAdminClaim = (tokenResult.claims["admin"] as? Boolean) == true
            }

            if (hasAdminClaim && isExpectedEmail) {
                syncAdminFcmToken(user.uid)
            }
            hasAdminClaim && isExpectedEmail
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun syncAdminFcmToken(uid: String) {
        if (!AdminApp.isFirebaseConfigured) return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.awaitTask()
            if (token.isNotBlank()) {
                FirebaseDatabase.getInstance(AdminApp.FIREBASE_RTDB_URL)
                    .getReference("users")
                    .child(uid)
                    .child("fcmToken")
                    .setValue(token)
                    .awaitTask()
            }
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val firebaseAuth = auth
            ?: return Result.failure(
                IllegalStateException("Add admin/google-services.json for com.aistudio.reelsblock.admin from Firebase Console project guidebookbd and rebuild.")
            )
        return runCatching {
            val webClientId = resolveWebClientId()
                ?: error("Missing default_web_client_id from admin/google-services.json.")

            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = firebaseAuth.signInWithCredential(firebaseCred).awaitTask()
                authResult.user ?: error("Google Sign-In did not return a Firebase user.")
            } else {
                error("Unsupported credential type returned.")
            }
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        val firebaseAuth = auth
            ?: return Result.failure(
                IllegalStateException("Add admin/google-services.json for com.aistudio.reelsblock.admin from Firebase Console project guidebookbd and rebuild.")
            )
        return runCatching {
            val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).awaitTask()
            result.user ?: error("Authentication succeeded but user is null.")
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val firebaseAuth = auth
            ?: return Result.failure(IllegalStateException("Firebase is not configured for Admin app yet."))
        return runCatching {
            firebaseAuth.sendPasswordResetEmail(email.trim()).awaitTask()
            Unit
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching { auth?.signOut() }
            runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { Log.w(TAG, "Clear credential state failed", it) }
        }
    }

    private fun resolveWebClientId(): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else null
    }

    companion object {
        private const val TAG = "AdminAuthRepository"
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            cont.resume(task.result as T)
        } else {
            cont.resumeWithException(task.exception ?: IllegalStateException("Firebase task failed"))
        }
    }
}
