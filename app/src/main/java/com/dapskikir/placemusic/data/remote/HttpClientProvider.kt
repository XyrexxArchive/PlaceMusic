package com.dapskikir.placemusic.data.remote

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

object HttpClientProvider {

    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    @Volatile
    private var instance: OkHttpClient? = null

    fun init(context: Context) {
        if (instance == null) {
            synchronized(this) {
                if (instance == null) {
                    val cacheDir = File(context.cacheDir, "http_cache")
                    instance = OkHttpClient.Builder()
                        .cache(Cache(cacheDir, 32L * 1024L * 1024L))
                        .connectTimeout(12, TimeUnit.SECONDS)
                        .readTimeout(20, TimeUnit.SECONDS)
                        .writeTimeout(20, TimeUnit.SECONDS)
                        .build()
                }
            }
        }
    }

    val client: OkHttpClient
        get() = instance ?: OkHttpClient.Builder().build()
}
