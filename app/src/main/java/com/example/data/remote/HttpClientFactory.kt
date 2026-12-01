package com.example.data.remote

import com.example.config.AppConfig
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object HttpClientFactory {

    val sharedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(AppConfig.SOURCE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(AppConfig.SOURCE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(AppConfig.SOURCE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "${AppConfig.APP_NAME}/1.0 (Android Clinical Evidence Tool)")
                    .header("Accept", "application/json, application/xml, text/xml")
                    .build()
                chain.proceed(request)
            }
            .build()
    }
}
