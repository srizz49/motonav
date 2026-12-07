package com.example.motonav.data.repository

import android.util.Log
import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    suspend fun login(email: String, password: String): Result<User> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Email and password are required."))
        }

        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).await()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Authentication succeeded but user is null."))

            val uid = fbUser.uid
            val fallbackName = fbUser.displayName?.takeIf { it.isNotBlank() }
                ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }

            var user = User(
                id = uid,
                name = fallbackName,
                email = fbUser.email ?: cleanEmail
            )

            try {
                val doc = firestore.collection("users").document(uid).get().await()
                if (doc.exists()) {
                    user = user.copy(
                        name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: user.name,
                        email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: user.email,
                        profileImageUri = doc.getString("profileImageUri"),
                        bio = doc.getString("bio") ?: "MotoNav Rider",
                        memberSince = doc.getString("memberSince") ?: user.memberSince,
                        totalRidesCount = (doc.getLong("totalRidesCount") ?: 0L).toInt(),
                        totalDistanceKm = doc.getDouble("totalDistanceKm") ?: 0.0
                    )
                } else {
                    val memberSince = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
                    val profileMap = hashMapOf(
                        "id" to uid,
                        "name" to user.name,
                        "email" to user.email,
                        "bio" to user.bio,
                        "memberSince" to memberSince,
                        "totalRidesCount" to 0,
                        "totalDistanceKm" to 0.0
                    )
                    firestore.collection("users").document(uid).set(profileMap).await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Firestore profile fetch/create skipped: ${e.message}")
            }

            _currentUser.value = user
            dataStoreManager.saveSession(user)
            Log.d(TAG, "Firebase login success uid=$uid")
            Result.success(user)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase login failed: ${e.message}", e)
            Result.failure(Exception(e.localizedMessage ?: "Login failed. Check your email and password."))
        }
    }

    suspend fun signUp(name: String, email: String, password: String): Result<User> {
        val cleanName = name.trim()
        val cleanEmail = email.trim()

        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Name is required."))
        }
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Email is required."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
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

            val uid = fbUser.uid
            val memberSince = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
            val newUser = User(
                id = uid,
                name = cleanName,
                email = fbUser.email ?: cleanEmail,
                bio = "MotoNav Rider",
                memberSince = memberSince,
                totalRidesCount = 0,
                totalDistanceKm = 0.0
            )

            try {
                val profileMap = hashMapOf(
                    "id" to uid,
                    "name" to newUser.name,
                    "email" to newUser.email,
                    "bio" to newUser.bio,
                    "memberSince" to memberSince,
                    "totalRidesCount" to 0,
                    "totalDistanceKm" to 0.0
                )
                firestore.collection("users").document(uid).set(profileMap).await()
            } catch (e: Exception) {
                Log.w(TAG, "Firestore user profile write error: ${e.message}")
            }

            _currentUser.value = newUser
            dataStoreManager.saveSession(newUser)
            Log.d(TAG, "Firebase signUp success uid=$uid")
            Result.success(newUser)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase signUp failed: ${e.message}", e)
            Result.failure(Exception(e.localizedMessage ?: "Sign up failed."))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your email address first."))
        }
        return try {
            firebaseAuth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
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
