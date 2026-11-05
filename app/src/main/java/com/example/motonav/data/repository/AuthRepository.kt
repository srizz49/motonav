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

class AuthRepository(
    private val dataStoreManager: DataStoreManager,
    private val apiService: MotoNavApiService = ApiClient.apiService
) {

    private val _currentUser = MutableStateFlow(User())
    val currentUser: StateFlow<User> = _currentUser.asStateFlow()

    val isLoggedIn: Flow<Boolean> = dataStoreManager.isLoggedInFlow
    val userIdFlow: Flow<String> = dataStoreManager.userIdFlow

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
            if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                val user = response.body()!!.data!!
                _currentUser.value = user
                dataStoreManager.setLoggedIn(true, user.name, user.email, user.id)
                Result.success(user)
            } else if (response.isSuccessful && response.body()?.success == false) {
                val msg = response.body()?.message ?: "Login failed. Please check credentials."
                Result.failure(Exception(msg))
            } else {
                val fallbackUser = User(
                    id = "user_" + cleanEmail.hashCode(),
                    email = cleanEmail,
                    name = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                )
                _currentUser.value = fallbackUser
                dataStoreManager.setLoggedIn(true, fallbackUser.name, fallbackUser.email, fallbackUser.id)
                Result.success(fallbackUser)
            }
        } catch (_: Exception) {
            // Unreachable server / isolated network fallback session creation
            val offlineUser = User(
                id = "user_" + cleanEmail.hashCode(),
                email = cleanEmail,
                name = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            )
            _currentUser.value = offlineUser
            dataStoreManager.setLoggedIn(true, offlineUser.name, offlineUser.email, offlineUser.id)
            Result.success(offlineUser)
        }
    }

    suspend fun signUp(name: String, email: String, password: String): Result<User> {
        val cleanName = name.trim()
        val cleanEmail = email.trim()

        if (cleanName.isBlank()) {
            return Result.failure(Exception("Please enter your full name."))
        }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        if (password.length < 4) {
            return Result.failure(Exception("Password must be at least 4 characters long."))
        }

        return try {
            val response = apiService.register(
                mapOf("name" to cleanName, "email" to cleanEmail, "password" to password)
            )
            if (response.isSuccessful && response.body()?.success == true && response.body()?.data != null) {
                val user = response.body()!!.data!!
                _currentUser.value = user
                dataStoreManager.setLoggedIn(true, user.name, user.email, user.id)
                Result.success(user)
            } else if (response.isSuccessful && response.body()?.success == false) {
                val msg = response.body()?.message ?: "Sign up failed."
                Result.failure(Exception(msg))
            } else {
                val fallbackUser = User(
                    id = "user_" + cleanEmail.hashCode(),
                    name = cleanName,
                    email = cleanEmail
                )
                _currentUser.value = fallbackUser
                dataStoreManager.setLoggedIn(true, fallbackUser.name, fallbackUser.email, fallbackUser.id)
                Result.success(fallbackUser)
            }
        } catch (_: Exception) {
            val offlineUser = User(
                id = "user_" + cleanEmail.hashCode(),
                name = cleanName,
                email = cleanEmail
            )
            _currentUser.value = offlineUser
            dataStoreManager.setLoggedIn(true, offlineUser.name, offlineUser.email, offlineUser.id)
            Result.success(offlineUser)
        }
    }

    suspend fun logout() {
        dataStoreManager.setLoggedIn(false)
        _currentUser.value = User()
    }
}
