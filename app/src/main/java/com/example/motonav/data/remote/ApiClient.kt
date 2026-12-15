package com.example.motonav.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val BASE_URL = "http://127.0.0.1:3000/motonav_api/"

    private val ipList = listOf("127.0.0.1", "10.0.2.2", "172.23.55.88", "192.168.21.1", "192.168.107.1")

    // Fast multi-IP fallback interceptor (2-second timeout per attempt)
    private val hostFallbackInterceptor = Interceptor { chain ->
        val request = chain.request()
        try {
            return@Interceptor chain.proceed(request)
        } catch (e: IOException) {
            val urlString = request.url.toString()
            val currentIp = ipList.find { urlString.contains(it) } ?: "127.0.0.1"
            val currentIndex = ipList.indexOf(currentIp)
            
            if (currentIndex >= 0 && currentIndex < ipList.size - 1) {
                val nextIp = ipList[currentIndex + 1]
                val fallbackUrl = urlString.replace(currentIp, nextIp)
                val newRequest = request.newBuilder().url(fallbackUrl).build()
                return@Interceptor chain.proceed(newRequest)
            } else {
                throw e
            }
        }
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(hostFallbackInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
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
