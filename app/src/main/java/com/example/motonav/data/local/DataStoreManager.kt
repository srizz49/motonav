package com.example.motonav.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.motonav.data.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "motonav_prefs")

class DataStoreManager(private val context: Context) {

    companion object {
        val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_AUTH_TOKEN = stringPreferencesKey("auth_token")
        val KEY_SERVER_BASE_URL = stringPreferencesKey("server_base_url")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_PETROL_PRICE_INR = doublePreferencesKey("petrol_price_inr")
        val KEY_DEFAULT_BIKE_ID = stringPreferencesKey("default_bike_id")
        val KEY_GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val KEY_SAVED_RIDES_JSON = stringPreferencesKey("saved_rides_json")
        val KEY_IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    }

    val isDarkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_IS_DARK_MODE] ?: true
    }

    val savedRidesFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SAVED_RIDES_JSON] ?: ""
    }

    val isLoggedInFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_IS_LOGGED_IN] ?: false
    }

    val userIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER_ID] ?: ""
    }

    val userNameFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER_NAME] ?: ""
    }

    val userEmailFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER_EMAIL] ?: ""
    }

    val authTokenFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTH_TOKEN] ?: ""
    }

    val serverBaseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SERVER_BASE_URL] ?: ""
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_COMPLETED] ?: false
    }

    val petrolPriceFlow: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[KEY_PETROL_PRICE_INR] ?: 104.50
    }

    val defaultBikeIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_BIKE_ID] ?: ""
    }

    val geminiApiKeyFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_GEMINI_API_KEY] ?: ""
    }

    /**
     * Persist complete user session upon genuine backend verification.
     */
    suspend fun saveSession(user: User) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = true
            prefs[KEY_USER_ID] = user.id
            prefs[KEY_USER_NAME] = user.name
            prefs[KEY_USER_EMAIL] = user.email
            user.token?.let {
                if (it.isNotBlank()) {
                    prefs[KEY_AUTH_TOKEN] = it
                }
            }
        }
    }

    /**
     * Complete cleanup of local authentication credentials upon logout.
     */
    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = false
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_USER_EMAIL)
            prefs.remove(KEY_AUTH_TOKEN)
        }
    }

    suspend fun setServerBaseUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SERVER_BASE_URL] = url
        }
    }

    suspend fun setLoggedIn(isLoggedIn: Boolean, name: String = "", email: String = "", userId: String = "") {
        if (!isLoggedIn) {
            clearSession()
        } else {
            context.dataStore.edit { prefs ->
                prefs[KEY_IS_LOGGED_IN] = true
                if (name.isNotEmpty()) prefs[KEY_USER_NAME] = name
                if (email.isNotEmpty()) prefs[KEY_USER_EMAIL] = email
                if (userId.isNotEmpty()) prefs[KEY_USER_ID] = userId
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setPetrolPrice(price: Double) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PETROL_PRICE_INR] = price
        }
    }

    suspend fun setDefaultBikeId(bikeId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_BIKE_ID] = bikeId
        }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setSavedRidesJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SAVED_RIDES_JSON] = json
        }
    }

    private fun bikesKeyForUser(userId: String): Preferences.Key<String> {
        val safeId = userId.ifBlank { "guest" }
        return stringPreferencesKey("saved_bikes_json_$safeId")
    }

    fun savedBikesFlowForUser(userId: String): Flow<String> {
        val key = bikesKeyForUser(userId)
        return context.dataStore.data.map { prefs ->
            prefs[key] ?: ""
        }
    }

    suspend fun setSavedBikesJsonForUser(userId: String, json: String) {
        val key = bikesKeyForUser(userId)
        context.dataStore.edit { prefs ->
            prefs[key] = json
        }
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_DARK_MODE] = isDark
        }
    }
}
