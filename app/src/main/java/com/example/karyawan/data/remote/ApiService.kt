package com.example.karyawan.data.remote

import com.example.karyawan.BuildConfig
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/** Amplop respons seragam dari GAS: { ok, data, error }. */
data class ApiEnvelope(
    val ok: Boolean = false,
    val data: JsonElement? = null,
    val error: String? = null
)

/** Semua request dikirim sebagai POST ke Web App GAS. Body berisi apiKey, action, token, dan parameter. */
interface ApiService {
    @POST("exec")
    suspend fun call(@Body body: JsonObject): ApiEnvelope
}

object ApiClient {
    private fun normalizedBaseUrl(raw: String): String {
        val trimmed = raw.trim()
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://script.google.com/macros/s/GANTI_DEPLOYMENT_ID/"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    val service: ApiService by lazy {
        val http = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
        Retrofit.Builder()
            .baseUrl(normalizedBaseUrl(BuildConfig.API_BASE_URL))
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
