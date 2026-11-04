package com.example.motonav.data.remote

import android.os.Build
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val DEFAULT_EMULATOR_HOST = "10.0.2.2"
    private const val DEFAULT_LAN_HOST = "172.23.55.88"
    private const val DEFAULT_PORT = "3000"
    private const val API_PATH = "motonav_api/"

    /**
     * Reliable hardware and build property check to distinguish between
     * an Android Emulator and a physical Android smartphone.
     */
    val isEmulator: Boolean
        get() = (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk" == Build.PRODUCT)

    @Volatile
    private var customBaseUrl: String? = null

    @Volatile
    private var currentAuthToken: String? = null

    fun setAuthToken(token: String?) {
        currentAuthToken = token
    }

    fun getBaseUrl(): String {
        customBaseUrl?.let { return it }
        val host = if (isEmulator) DEFAULT_EMULATOR_HOST else DEFAULT_LAN_HOST
        return "http://$host:$DEFAULT_PORT/$API_PATH"
    }

    /**
     * Dynamically update the backend server URL at runtime.
     * Supports connecting to any PC IP address when testing on physical Wi-Fi devices.
     */
    fun setBaseUrl(url: String) {
        val normalized = if (url.endsWith("/")) url else "$url/"
        customBaseUrl = normalized
        rebuildRetrofit(normalized)
    }

    fun updateHost(host: String, port: String = DEFAULT_PORT) {
        val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").removeSuffix("/")
        val newUrl = "http://$cleanHost:$port/$API_PATH"
        setBaseUrl(newUrl)
    }

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()

        currentAuthToken?.takeIf { it.isNotBlank() }?.let { token ->
            builder.header("Authorization", "Bearer $token")
        }

        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var retrofit: Retrofit = buildRetrofit(getBaseUrl())

    @Volatile
    private var _apiService: MotoNavApiService = retrofit.create(MotoNavApiService::class.java)

    val apiService: MotoNavApiService
        get() = _apiService

    private fun buildRetrofit(url: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(url)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Synchronized
    private fun rebuildRetrofit(url: String) {
        retrofit = buildRetrofit(url)
        _apiService = retrofit.create(MotoNavApiService::class.java)
    }
}
