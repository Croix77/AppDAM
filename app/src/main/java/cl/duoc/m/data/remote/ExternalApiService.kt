package cl.duoc.m.data.remote

import cl.duoc.m.data.remote.dto.ExternalPostDto
import retrofit2.http.GET
import retrofit2.http.Path

interface ExternalApiService {
    @GET("posts")
    suspend fun posts(): List<ExternalPostDto>

    @GET("posts/{id}")
    suspend fun post(@Path("id") id: Int): ExternalPostDto
}
