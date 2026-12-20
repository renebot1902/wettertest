package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val current: AirQualityCurrentDto? = null
)

@JsonClass(generateAdapter = true)
data class AirQualityCurrentDto(
    @Json(name = "european_aqi") val europeanAqi: Int? = null,
    @Json(name = "pm2_5") val pm25: Double? = null,
    val pm10: Double? = null,
    val ozone: Double? = null,
    @Json(name = "nitrogen_dioxide") val nitrogenDioxide: Double? = null,
    @Json(name = "birch_pollen") val birchPollen: Double? = null,
    @Json(name = "grass_pollen") val grassPollen: Double? = null,
    @Json(name = "alder_pollen") val alderPollen: Double? = null,
    @Json(name = "ragweed_pollen") val ragweedPollen: Double? = null
)

interface OpenMeteoAirQualityApi {
    @GET("air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide,birch_pollen,grass_pollen,alder_pollen,ragweed_pollen"
    ): AirQualityResponse
}

@JsonClass(generateAdapter = true)
data class HistoricalArchiveResponse(
    val daily: HistoricalDailyDto? = null
)

@JsonClass(generateAdapter = true)
data class HistoricalDailyDto(
    val time: List<String>? = null,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double?>? = null,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double?>? = null
)

interface OpenMeteoArchiveApi {
    @GET("archive")
    suspend fun getHistoricalDay(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("start_date") startDate: String,
        @Query("end_date") endDate: String,
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min",
        @Query("timezone") timezone: String = "auto"
    ): HistoricalArchiveResponse
}

@JsonClass(generateAdapter = true)
data class MultiModelResponse(
    val hourly: MultiModelHourlyDto? = null
)

@JsonClass(generateAdapter = true)
data class MultiModelHourlyDto(
    val time: List<String>? = null,
    @Json(name = "temperature_2m_icon_seamless") val tempIcon: List<Double?>? = null,
    @Json(name = "temperature_2m_ecmwf_ifs025") val tempEcmwf: List<Double?>? = null,
    @Json(name = "temperature_2m_meteofrance_seamless") val tempArome: List<Double?>? = null,
    @Json(name = "precipitation_icon_seamless") val precipIcon: List<Double?>? = null,
    @Json(name = "precipitation_ecmwf_ifs025") val precipEcmwf: List<Double?>? = null,
    @Json(name = "precipitation_meteofrance_seamless") val precipArome: List<Double?>? = null,
    @Json(name = "precipitation_probability_icon_seamless") val rainIcon: List<Int?>? = null,
    @Json(name = "precipitation_probability_ecmwf_ifs025") val rainEcmwf: List<Int?>? = null,
    @Json(name = "precipitation_probability_meteofrance_seamless") val rainArome: List<Int?>? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteBatchResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val current: FavoriteBatchCurrentDto? = null,
    val daily: FavoriteBatchDailyDto? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteBatchCurrentDto(
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteBatchDailyDto(
    val time: List<String>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int?>? = null,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double?>? = null,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?>? = null
)

interface OpenMeteoProApi {
    @GET("forecast")
    suspend fun getModelComparison(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("hourly") hourly: String = "temperature_2m,precipitation,precipitation_probability",
        @Query("models") models: String = "icon_seamless,ecmwf_ifs025,meteofrance_seamless",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 2
    ): MultiModelResponse

    @GET("forecast")
    suspend fun getFavoritesBatch(
        @Query("latitude") latitudes: String,
        @Query("longitude") longitudes: String,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): List<FavoriteBatchResponse>

    @GET("forecast")
    suspend fun getFavoriteSingle(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): FavoriteBatchResponse
}

object ProWeatherNetwork {
    val airQualityApi: OpenMeteoAirQualityApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://air-quality-api.open-meteo.com/v1/")
            .client(OpenMeteoNetwork.sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenMeteoAirQualityApi::class.java)
    }

    val archiveApi: OpenMeteoArchiveApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://archive-api.open-meteo.com/v1/")
            .client(OpenMeteoNetwork.sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenMeteoArchiveApi::class.java)
    }

    val proForecastApi: OpenMeteoProApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(OpenMeteoNetwork.sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenMeteoProApi::class.java)
    }
}
