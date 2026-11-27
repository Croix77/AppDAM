package cl.duoc.m.repository

import cl.duoc.m.data.remote.ExternalApiService
import cl.duoc.m.data.remote.dto.ExternalPostDto

class ExternalApiRepository(private val api: ExternalApiService) {
    suspend fun posts(): List<ExternalPostDto> = api.posts()
    suspend fun post(id: Int): ExternalPostDto = api.post(id)
}
