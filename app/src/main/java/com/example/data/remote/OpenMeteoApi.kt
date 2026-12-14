package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    @Json(name = "utc_offset_seconds") val utcOffsetSeconds: Int = 0,
    val current: CurrentWeatherDto,
    val hourly: HourlyWeatherDto,
    val daily: DailyWeatherDto
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    val time: String,
    @Json(name = "temperature_2m") val temperature2m: Double,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int,
    @Json(name = "apparent_temperature") val apparentTemperature: Double,
    @Json(name = "is_day") val isDay: Int,
    val precipitation: Double = 0.0,
    @Json(name = "weather_code") val weatherCode: Int,
    @Json(name = "cloud_cover") val cloudCover: Int = 0,
    @Json(name = "pressure_msl") val pressureMsl: Double = 1013.0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
    @Json(name = "wind_direction_10m") val windDirection10m: Int = 0,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class HourlyWeatherDto(
    val time: List<String>,
    @Json(name = "temperature_2m") val temperature2m: List<Double>,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?>,
    @Json(name = "weather_code") val weatherCode: List<Int>,
    @Json(name = "uv_index") val uvIndex: List<Double?>,
    @Json(name = "is_day") val isDay: List<Int>,
    @Json(name = "dew_point_2m") val dewPoint2m: List<Double?>? = null,
    @Json(name = "pressure_msl") val pressureMsl: List<Double?>? = null,
    @Json(name = "freezing_level_height") val freezingLevelHeight: List<Double?>? = null,
    @Json(name = "cloud_cover") val cloudCover: List<Int?>? = null,
    val visibility: List<Double?>? = null
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    val time: List<String>,
    @Json(name = "weather_code") val weatherCode: List<Int>,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double>,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double>,
    val sunrise: List<String>,
    val sunset: List<String>,
    @Json(name = "uv_index_max") val uvIndexMax: List<Double?>,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?>
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long = 0L,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null
)

@JsonClass(generateAdapter = true)
data class PhotonResponse(
    val features: List<PhotonFeatureDto>? = null
)

@JsonClass(generateAdapter = true)
data class PhotonFeatureDto(
    val geometry: PhotonGeometryDto? = null,
    val properties: PhotonPropertiesDto? = null
)

@JsonClass(generateAdapter = true)
data class PhotonGeometryDto(
    val coordinates: List<Double>? = null
)

@JsonClass(generateAdapter = true)
data class PhotonPropertiesDto(
    @Json(name = "osm_id") val osmId: Long? = null,
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val district: String? = null,
    val locality: String? = null,
    val city: String? = null,
    val postcode: String? = null,
    val state: String? = null,
    val country: String? = null
)

@JsonClass(generateAdapter = true)
data class NominatimReverseResponse(
    val address: NominatimAddressDto? = null
)

@JsonClass(generateAdapter = true)
data class NominatimAddressDto(
    val road: String? = null,
    val pedestrian: String? = null,
    val footway: String? = null,
    val path: String? = null,
    @Json(name = "house_number") val houseNumber: String? = null,
    val suburb: String? = null,
    @Json(name = "city_district") val cityDistrict: String? = null,
    val quarter: String? = null,
    val neighbourhood: String? = null,
    val borough: String? = null,
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val municipality: String? = null,
    val postcode: String? = null,
    val state: String? = null,
    val country: String? = null
)

@JsonClass(generateAdapter = true)
data class BatchPointResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val current: BatchCurrentDto? = null
)

@JsonClass(generateAdapter = true)
data class BatchCurrentDto(
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
    @Json(name = "wind_direction_10m") val windDirection10m: Int = 0,
    val precipitation: Double = 0.0
)

interface OpenMeteoForecastApi {
    @GET("forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
        @Query("hourly") hourly: String =
            "temperature_2m,precipitation_probability,weather_code,uv_index,is_day,dew_point_2m,pressure_msl,freezing_level_height,cloud_cover,visibility",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoResponse

    @GET("forecast")
    suspend fun getSpatialGridBatch(
        @Query("latitude") latitudes: String,
        @Query("longitude") longitudes: String,
        @Query("current") current: String = "temperature_2m,wind_speed_10m,wind_direction_10m,precipitation",
        @Query("timezone") timezone: String = "auto"
    ): List<BatchPointResponse>
}

interface OpenMeteoGeocodingApi {
    @GET("search")
    suspend fun searchLocations(
        @Query("name") query: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "de",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

interface PhotonGeocodingApi {
    @GET("api/")
    suspend fun searchAddresses(
        @Query("q") query: String,
        @Query("limit") limit: Int = 8,
        @Query("lang") lang: String = "de"
    ): PhotonResponse
}

@JsonClass(generateAdapter = true)
data class GeoSphereNowcastResponse(
    val timestamps: List<String>? = null,
    val features: List<GeoSphereFeatureDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereFeatureDto(
    val properties: GeoSpherePropertiesDto? = null
)

@JsonClass(generateAdapter = true)
data class GeoSpherePropertiesDto(
    val parameters: GeoSphereParametersDto? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereParametersDto(
    val t2m: GeoSphereSeriesDto? = null,
    val rr: GeoSphereSeriesDto? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereSeriesDto(
    val data: List<Double?>? = null
)

interface GeoSphereNowcastApi {
    @GET("nowcast-v1-15min-1km")
    suspend fun getNowcast(
        @Query("lat_lon") latLon: String,
        @Query("parameters") parameters: List<String> = listOf("t2m", "rr"),
        @Query("output_format") outputFormat: String = "geojson"
    ): GeoSphereNowcastResponse
}

interface NominatimReverseApi {
    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("format") format: String = "jsonv2",
        @Query("zoom") zoom: Int = 18,
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("accept-language") acceptLanguage: String = "de"
    ): NominatimReverseResponse
}

@JsonClass(generateAdapter = true)
data class RainViewerResponse(
    val host: String? = null,
    val radar: RainViewerRadarDto? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarDto(
    val past: List<RainViewerFrameDto>? = null,
    val nowcast: List<RainViewerFrameDto>? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
    val time: Long = 0L,
    val path: String = ""
)

interface RainViewerApi {
    @GET("weather-maps.json")
    suspend fun getWeatherMaps(): RainViewerResponse
}

@JsonClass(generateAdapter = true)
data class GeoSphereGridResponse(
    val timestamps: List<String>? = null,
    val features: List<GeoSphereGridFeatureDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereGridFeatureDto(
    val geometry: GeoSphereGridGeometryDto? = null,
    val properties: GeoSphereGridPropertiesDto? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereGridGeometryDto(
    val coordinates: List<List<Double>>? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereGridPropertiesDto(
    val parameters: GeoSphereGridParametersDto? = null
)

@JsonClass(generateAdapter = true)
data class GeoSphereGridParametersDto(
    val t2m: GeoSphereSeriesDto? = null,
    val u10m: GeoSphereSeriesDto? = null,
    val v10m: GeoSphereSeriesDto? = null
)

interface GeoSphereGridApi {
    @GET("nwp-v1-1h-2500m")
    suspend fun getGrid(
        @Query("bbox") bbox: String,
        @Query("start") start: String,
        @Query("end") end: String,
        @Query("parameters") parameters: List<String> = listOf("t2m", "u10m", "v10m"),
        @Query("output_format") outputFormat: String = "geojson"
    ): GeoSphereGridResponse
}

@JsonClass(generateAdapter = true)
data class CountApiResponse(
    val key: String? = null,
    val value: Int? = null
)

interface FriendsTelemetryApi {
    @GET("hit/{key}")
    suspend fun hit(@Path("key") key: String): CountApiResponse

    @GET("get/{key}")
    suspend fun get(@Path("key") key: String): CountApiResponse
}

object OpenMeteoNetwork {
    val sharedHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "WetterBlickAndroid/1.0")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/v1/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    val photonApi: PhotonGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://photon.komoot.io/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(PhotonGeocodingApi::class.java)
    }

    val nominatimApi: NominatimReverseApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(NominatimReverseApi::class.java)
    }

    val geoSphereApi: GeoSphereNowcastApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://dataset.api.hub.geosphere.at/v1/timeseries/forecast/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeoSphereNowcastApi::class.java)
    }

    val geoSphereGridApi: GeoSphereGridApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://dataset.api.hub.geosphere.at/v1/grid/forecast/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeoSphereGridApi::class.java)
    }

    val rainViewerApi: RainViewerApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.rainviewer.com/public/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(RainViewerApi::class.java)
    }

    val telemetryApi: FriendsTelemetryApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://countapi.mileshilliard.com/api/v1/")
            .client(sharedHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(FriendsTelemetryApi::class.java)
    }
}
