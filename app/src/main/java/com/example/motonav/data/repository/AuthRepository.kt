package com.example.motonav.data.repository

import com.example.motonav.data.local.DataStoreManager
import com.example.motonav.data.model.User
import com.example.motonav.data.remote.ApiClient
import com.example.motonav.data.remote.MotoNavApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONObject

class AuthRepository(
    private val dataStoreManager: DataStoreManager,
    private val apiService: MotoNavApiService = ApiClient.apiService
) {

    private val _currentUser = MutableStateFlow(User())
    val currentUser: StateFlow<User> = _currentUser.asStateFlow()

    val isLoggedIn: Flow<Boolean> = dataStoreManager.isLoggedInFlow
    val userIdFlow: Flow<String> = dataStoreManager.userIdFlow

    /**
     * Authenticate user strictly against MySQL via the Node.js/PHP backend.
     * No dummy accounts, no offline bypass, and no fallback credentials.
     */
    suspend fun login(email: String, password: String): Result<User> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            return Result.failure(Exception("Please enter your registered email address."))
        }
        if (password.isBlank()) {
            return Result.failure(Exception("Please enter your password."))
        }

        return try {
            val response = apiService.login(mapOf("email" to cleanEmail, "password" to password))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success && body.data != null) {
                    val user = body.data
                    _currentUser.value = user
                    ApiClient.setAuthToken(user.token)
                    dataStoreManager.saveSession(user)
                    Result.success(user)
                } else {
                    val msg = body?.message ?: "Login failed. Incorrect credentials."
                    Result.failure(Exception(msg))
                }
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string(), "Invalid credentials or account not found.")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            val friendlyMsg = if (e.localizedMessage?.contains("connect", ignoreCase = true) == true ||
                e.localizedMessage?.contains("timeout", ignoreCase = true) == true
            ) {
                "Unable to connect to MotoNav server at ${ApiClient.getBaseUrl()}. Please ensure the backend is running and you are on the same network."
            } else {
                "Network connection error: ${e.localizedMessage ?: "Unknown error"}"
            }
            Result.failure(Exception(friendlyMsg))
        }
    }

    /**
     * Register a new user and confirm insertion into MySQL database.
     * No fake success messages without server confirmation.
     */
    suspend fun signUp(name: String, email: String, password: String): Result<User> {
        val cleanName = name.trim()
        val cleanEmail = email.trim()

        if (cleanName.isBlank()) {
            return Result.failure(Exception("Please enter your full name."))
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters long."))
        }

        return try {
            val response = apiService.register(
                mapOf("name" to cleanName, "email" to cleanEmail, "password" to password)
            )
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success && body.data != null) {
                    val user = body.data
                    _currentUser.value = user
                    ApiClient.setAuthToken(user.token)
                    dataStoreManager.saveSession(user)
                    Result.success(user)
                } else {
                    val msg = body?.message ?: "Registration failed."
                    Result.failure(Exception(msg))
                }
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string(), "Unable to complete registration.")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            val friendlyMsg = if (e.localizedMessage?.contains("connect", ignoreCase = true) == true ||
                e.localizedMessage?.contains("timeout", ignoreCase = true) == true
            ) {
                "Unable to connect to MotoNav server at ${ApiClient.getBaseUrl()}. Please ensure the backend is running and you are on the same network."
            } else {
                "Network connection error: ${e.localizedMessage ?: "Unknown error"}"
            }
            Result.failure(Exception(friendlyMsg))
        }
    }

    /**
     * Validate stored session token against the MySQL database on app launch.
     * Does not treat locally stored credentials as proof of authentication.
     */
    suspend fun validateSession(): Result<User> {
        val savedUserId = dataStoreManager.userIdFlow.first()
        val savedToken = dataStoreManager.authTokenFlow.first()

        if (savedUserId.isBlank() && savedToken.isBlank()) {
            return Result.failure(Exception("No active session found."))
        }

        ApiClient.setAuthToken(savedToken)

        return try {
            val response = apiService.validateSession(
                mapOf("token" to savedToken, "userId" to savedUserId)
            )
            if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                val verifiedUser = response.body()!!.data!!
                _currentUser.value = verifiedUser
                dataStoreManager.saveSession(verifiedUser)
                Result.success(verifiedUser)
            } else {
                // Token rejected by MySQL backend - invalidate local session immediately
                logout()
                Result.failure(Exception("Session expired or invalid. Please sign in again."))
            }
        } catch (e: Exception) {
            // If server is unreachable during startup, do not silently let user in as a dummy
            // Re-throw or notify that backend validation could not be performed
            Result.failure(Exception("Server validation failed: ${e.localizedMessage}"))
        }
    }

    /**
     * Terminate user session both remotely on the backend and locally in DataStore.
     */
    suspend fun logout() {
        val currentToken = dataStoreManager.authTokenFlow.first()
        val currentId = dataStoreManager.userIdFlow.first()

        try {
            if (currentToken.isNotBlank() || currentId.isNotBlank()) {
                apiService.logout(mapOf("token" to currentToken, "userId" to currentId))
            }
        } catch (_: Exception) {
            // Ignore network errors during logout so local session is always wiped
        } finally {
            ApiClient.setAuthToken(null)
            dataStoreManager.clearSession()
            _currentUser.value = User()
        }
    }

    private fun parseErrorMessage(errorBodyString: String?, defaultMessage: String): String {
        if (errorBodyString.isNullOrBlank()) return defaultMessage
        return try {
            val json = JSONObject(errorBodyString)
            if (json.has("message")) {
                json.getString("message")
            } else {
                defaultMessage
            }
        } catch (_: Exception) {
            defaultMessage
        }
    }
}
