package com.example.nammaplatform
import retrofit2.http.GET
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Header
import retrofit2.http.Query

// 1. Data model to catch the API response
data class PnrResponse(
    val success: Boolean?,      // Tells us if the PNR was valid
    val message: String?,
    val trainName: String?,
    val currentStation: String?,
    val platform: String?,
    val coachSequence: List<String>?
)

// 2. The interface that defines the HTTP request
interface TrainApiService {
    @GET("getPNRStatus/{pnr}")
    suspend fun getPnrStatus(
        @Query("pnr") pnr: String,
        @Header("X-RapidAPI-Key") apiKey: String = BuildConfig.RAPID_API_KEY,
        @Header("X-RapidAPI-Host") host: String = "irctc-indian-railway-pnr-status.p.rapidapi.com"
    ): PnrResponse
}

// 3. The API Client to build the Retrofit engine
object ApiClient {
    private const val BASE_URL = "https://irctc-indian-railway-pnr-status.p.rapidapi.com/"

    val retrofitService: TrainApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TrainApiService::class.java)
    }
}