package cl.duoc.m.data.remote

import cl.duoc.m.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiConfig {
    const val MPAZ_BASE_URL = BuildConfig.MPAZ_BASE_URL
    const val EXTERNAL_BASE_URL = "https://jsonplaceholder.typicode.com/"
}

object RetrofitInstance {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun mpazApi(authorization: String, baseUrl: String = ApiConfig.MPAZ_BASE_URL): MpazApiService {
        // Cada sesión conserva su propio encabezado, incluso si se cambia de cuenta durante una llamada.
        val authenticatedClient = client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("Authorization", authorization).build())
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authenticatedClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MpazApiService::class.java)
    }

    val externalApi: ExternalApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.EXTERNAL_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExternalApiService::class.java)
    }
}
