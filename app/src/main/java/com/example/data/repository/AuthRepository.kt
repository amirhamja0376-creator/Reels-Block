package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ReelsBlockApp
import com.example.data.model.FirebaseUserProfile
import com.example.data.preferences.RemotePolicyCache
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { e ->
        if (cont.isActive) cont.resumeWithException(e)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

class AuthRepository(
    private val context: Context,
    private val policyCache: RemotePolicyCache
) {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance(ReelsBlockApp.FIREBASE_RTDB_URL)
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(ReelsBlockApp.FIREBASE_STORAGE_BUCKET)
    private val credentialManager: CredentialManager = CredentialManager.create(context)

    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    /**
     * Checks server-minted Firebase Custom Claims (admin: true).
     * Never trusts client-only flags or hardcoded passwords.
     */
    suspend fun checkIsVerifiedAdmin(forceRefresh: Boolean = false): Boolean {
        val user = auth.currentUser ?: return false
        return try {
            val tokenResult = user.getIdToken(forceRefresh).awaitTask()
            val hasAdminClaim = tokenResult.claims["admin"] == true
            val email = user.email?.lowercase().orEmpty()
            hasAdminClaim && email == ReelsBlockApp.AUTHORIZED_ADMIN_EMAIL.lowercase()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to verify admin custom claim: ${e.message}")
            false
        }
    }

    suspend fun attemptSilentGoogleSignIn(): Result<FirebaseUser?> {
        val existing = auth.currentUser
        if (existing != null) return Result.success(existing)

        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        if (clientId.isNullOrBlank()) return Result.success(null)

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(idToken, null)
                ).awaitTask()
                val user = authResult.user
                if (user != null) {
                    ensureUserProfileExists(user)
                }
                Result.success(user)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(null)
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In client ID missing in configuration."))
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(idToken, null)
                ).awaitTask()
                val user = result.user
                    ?: return Result.failure(IllegalStateException("Google Sign-In returned empty user."))
                ensureUserProfileExists(user)
                syncFcmToken(user.uid)
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected Google credential type."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).awaitTask()
            val user = result.user
                ?: return Result.failure(IllegalStateException("Sign-in succeeded without user profile."))
            ensureUserProfileExists(user)
            syncFcmToken(user.uid)
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email login failed", e)
            Result.failure(e)
        }
    }

    suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String,
        photoUri: Uri?
    ): Result<FirebaseUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).awaitTask()
            val user = result.user
                ?: return Result.failure(IllegalStateException("Registration failed to create user."))

            var uploadedPhotoUrl = ""
            if (photoUri != null) {
                uploadedPhotoUrl = uploadProfilePhoto(user.uid, photoUri).getOrDefault("")
            }

            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName.trim())
                .apply {
                    if (uploadedPhotoUrl.isNotBlank()) {
                        setPhotoUri(Uri.parse(uploadedPhotoUrl))
                    }
                }
                .build()
            runCatching { user.updateProfile(profileUpdates).awaitTask() }

            saveInitialUserProfile(
                uid = user.uid,
                name = fullName.trim(),
                email = email.trim(),
                photoUrl = uploadedPhotoUrl
            )
            syncFcmToken(user.uid)
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email registration failed", e)
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(name: String, newPhotoUri: Uri?): Result<FirebaseUserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            var photoUrl = user.photoUrl?.toString().orEmpty()
            if (newPhotoUri != null) {
                photoUrl = uploadProfilePhoto(user.uid, newPhotoUri).getOrThrow()
            }

            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim())
                .apply {
                    if (photoUrl.isNotBlank()) setPhotoUri(Uri.parse(photoUrl))
                }
                .build()
            user.updateProfile(profileUpdates).awaitTask()

            val updates = mapOf(
                "name" to name.trim(),
                "photoURL" to photoUrl
            )
            database.getReference("users").child(user.uid).updateChildren(updates).awaitTask()

            val snap = database.getReference("users").child(user.uid).get().awaitTask()
            val updated = snap.getValue(FirebaseUserProfile::class.java) ?: FirebaseUserProfile(
                uid = user.uid,
                name = name.trim(),
                email = user.email.orEmpty(),
                photoURL = photoUrl
            )
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadProfilePhoto(uid: String, photoUri: Uri): Result<String> {
        return try {
            val ref = storage.reference.child("profile_photos/$uid/avatar.jpg")
            ref.putFile(photoUri).awaitTask()
            val downloadUrl = ref.downloadUrl.awaitTask().toString()
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Profile photo upload failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfileExists(user: FirebaseUser) {
        val userRef = database.getReference("users").child(user.uid)
        runCatching {
            val snapshot = userRef.get().awaitTask()
            if (!snapshot.exists()) {
                saveInitialUserProfile(
                    uid = user.uid,
                    name = user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "Reels Block Learner",
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString().orEmpty()
                )
            } else {
                val status = snapshot.child("status").getValue(String::class.java) ?: "active"
                policyCache.setActiveUserMeta(user.uid, status)
            }
        }
    }

    private suspend fun saveInitialUserProfile(
        uid: String,
        name: String,
        email: String,
        photoUrl: String
    ) {
        val payload = mapOf(
            "uid" to uid,
            "name" to name,
            "email" to email,
            "photoURL" to photoUrl,
            "role" to "user",
            "status" to "active",
            "createdAt" to ServerValue.TIMESTAMP
        )
        database.getReference("users").child(uid).setValue(payload).awaitTask()
        policyCache.setActiveUserMeta(uid, "active")
    }

    suspend fun syncFcmToken(uid: String) {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.awaitTask()
            if (token.isNotBlank()) {
                database.getReference("users").child(uid).child("fcmToken").setValue(token).awaitTask()
            }
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            runCatching { policyCache.clearOnSignOut() }
            auth.signOut()
        }
    }

    companion object {
        private const val TAG = "AuthRepository"
    }
}
