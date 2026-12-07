package com.example.motonav.data.repository

import android.util.Log
import android.util.Patterns
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class AuthOutcome {
    data class Authenticated(val user: User) : AuthOutcome()
    data class VerificationRequired(val email: String, val message: String) : AuthOutcome()
}

class AuthRepository(
    private val dataStoreManager: DataStoreManager
) {
    private val TAG = "MotoNav.FirebaseAuth"
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private val _currentUser = MutableStateFlow(User())
    val currentUser: StateFlow<User> = _currentUser.asStateFlow()

    val isLoggedIn: Flow<Boolean> = dataStoreManager.isLoggedInFlow
    val userIdFlow: Flow<String> = dataStoreManager.userIdFlow

    fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        return clean.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(clean).matches()
    }

    fun validatePassword(password: String): String? {
        if (password.length < 8) {
            return "Password must be at least 8 characters."
        }
        if (!password.any { it.isUpperCase() }) {
            return "Password must contain at least one uppercase letter (A-Z)."
        }
        return null
    }

    private suspend fun buildAndSyncFirestoreUser(fbUser: FirebaseUser, explicitName: String? = null): User {
        val uid = fbUser.uid
        val email = fbUser.email ?: ""
        val fallbackName = explicitName?.takeIf { it.isNotBlank() }
            ?: fbUser.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val memberSince = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())

        var user = User(
            id = uid,
            name = fallbackName,
            email = email,
            bio = "MotoNav Rider",
            memberSince = memberSince
        )

        try {
            val docRef = firestore.collection("users").document(uid)
            val doc = docRef.get().await()
            if (doc.exists()) {
                user = user.copy(
                    name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: user.name,
                    email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: user.email,
                    profileImageUri = doc.getString("profileImageUri"),
                    bio = doc.getString("bio") ?: user.bio,
                    memberSince = doc.getString("memberSince") ?: user.memberSince,
                    totalRidesCount = (doc.getLong("totalRidesCount") ?: 0L).toInt(),
                    totalDistanceKm = doc.getDouble("totalDistanceKm") ?: 0.0
                )
                docRef.set(
                    mapOf("emailVerified" to fbUser.isEmailVerified),
                    SetOptions.merge()
                ).await()
            } else {
                val profileMap = hashMapOf(
                    "id" to uid,
                    "name" to user.name,
                    "email" to user.email,
                    "bio" to user.bio,
                    "memberSince" to memberSince,
                    "emailVerified" to fbUser.isEmailVerified,
                    "totalRidesCount" to 0,
                    "totalDistanceKm" to 0.0
                )
                docRef.set(profileMap).await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firestore profile sync warning: ${e.message}")
        }
        return user
    }

    suspend fun login(email: String, password: String): Result<AuthOutcome> {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Password is required."))
        }

        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).await()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Authentication failed."))

            // Reload from Firebase server to get up-to-date verification state
            try {
                fbUser.reload().await()
            } catch (_: Exception) {}

            val user = buildAndSyncFirestoreUser(fbUser)

            if (!fbUser.isEmailVerified) {
                Log.d(TAG, "Login blocked until email verified for uid=${fbUser.uid}")
                return Result.success(
                    AuthOutcome.VerificationRequired(
                        email = user.email,
                        message = "Your email address (${user.email}) is not verified yet. Please click the verification link in your inbox, then tap 'I've Verified'."
                    )
                )
            }

            _currentUser.value = user
            dataStoreManager.saveSession(user)
            Log.d(TAG, "Firebase login success uid=${fbUser.uid}")
            Result.success(AuthOutcome.Authenticated(user))
        } catch (e: Exception) {
            Log.e(TAG, "Firebase login failed: ${e.message}", e)
            Result.failure(Exception(e.localizedMessage ?: "Login failed. Check your email and password."))
        }
    }

    suspend fun signUp(name: String, email: String, password: String): Result<AuthOutcome> {
        val cleanName = name.trim()
        val cleanEmail = email.trim()

        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Full name must be at least 2 characters."))
        }
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        validatePassword(password)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }

        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Account created but user is null."))

            try {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(profileUpdates).await()
            } catch (_: Exception) {}

            // Write initial Firestore document with emailVerified = false
            buildAndSyncFirestoreUser(fbUser, cleanName)

            // Send real Firebase email verification link
            try {
                fbUser.sendEmailVerification().await()
                Log.d(TAG, "Verification email sent to $cleanEmail")
            } catch (e: Exception) {
                Log.w(TAG, "sendEmailVerification warning: ${e.message}")
            }

            Result.success(
                AuthOutcome.VerificationRequired(
                    email = cleanEmail,
                    message = "Verification email sent to $cleanEmail. Check your inbox (and spam folder), click the link, then tap 'I've Verified — Continue'."
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Firebase signUp failed: ${e.message}", e)
            Result.failure(Exception(e.localizedMessage ?: "Sign up failed."))
        }
    }

    suspend fun checkEmailVerification(): Result<AuthOutcome> {
        val fbUser = firebaseAuth.currentUser
            ?: return Result.failure(IllegalStateException("No active sign-up session. Please log in again."))

        return try {
            fbUser.reload().await()
            if (!fbUser.isEmailVerified) {
                return Result.success(
                    AuthOutcome.VerificationRequired(
                        email = fbUser.email ?: "",
                        message = "Not verified yet. Please click the verification link sent to ${fbUser.email}, then try again."
                    )
                )
            }

            val user = buildAndSyncFirestoreUser(fbUser)
            _currentUser.value = user
            dataStoreManager.saveSession(user)
            Log.d(TAG, "Email verified and Firestore updated uid=${fbUser.uid}")
            Result.success(AuthOutcome.Authenticated(user))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Could not check verification status."))
        }
    }

    suspend fun resendVerificationEmail(): Result<String> {
        val fbUser = firebaseAuth.currentUser
            ?: return Result.failure(IllegalStateException("Please log in first to resend the verification email."))
        return try {
            fbUser.sendEmailVerification().await()
            Result.success("Verification email resent to ${fbUser.email}.")
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to resend verification email."))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<String> {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address first."))
        }
        return try {
            firebaseAuth.sendPasswordResetEmail(cleanEmail).await()
            Result.success("Password reset link sent to $cleanEmail.")
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Unable to send password reset email."))
        }
    }

    suspend fun logout() {
        try {
            firebaseAuth.signOut()
        } catch (_: Exception) {}
        dataStoreManager.clearSession()
        _currentUser.value = User()
    }
}
