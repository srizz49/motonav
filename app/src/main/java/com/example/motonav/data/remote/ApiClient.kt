package com.example.motonav.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object ApiClient {

    // Primary URL set to the computer's local LAN IP address (172.23.55.88:3000)
    // so physical devices on Wi-Fi/Ethernet connect instantly without timing out!
    private const val BASE_URL = "http://172.23.55.88:3000/motonav_api/"

    // Automatic fallback interceptor for Emulators & ADB reverse
    private val hostFallbackInterceptor = Interceptor { chain ->
        val request = chain.request()
        try {
            return@Interceptor chain.proceed(request)
        } catch (e: IOException) {
            val urlString = request.url.toString()
            val fallbackUrl = when {
                urlString.contains("172.23.55.88") -> urlString.replace("172.23.55.88", "10.0.2.2")
                urlString.contains("10.0.2.2") -> urlString.replace("10.0.2.2", "127.0.0.1")
                else -> throw e
            }
            val newRequest = request.newBuilder().url(fallbackUrl).build()
            return@Interceptor chain.proceed(newRequest)
        }
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(hostFallbackInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    val apiService: MotoNavApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MotoNavApiService::class.java)
    }
}
