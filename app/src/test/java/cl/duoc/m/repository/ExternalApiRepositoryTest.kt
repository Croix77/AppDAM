package cl.duoc.m.repository

import cl.duoc.m.data.remote.ExternalApiService
import cl.duoc.m.data.remote.dto.ExternalPostDto
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExternalApiRepositoryTest {
    @Test
    fun loadsPostsAndSinglePost() = runTest {
        val api = mockk<ExternalApiService>()
        val post = ExternalPostDto(1, 10, "Titulo", "Cuerpo")
        coEvery { api.posts() } returns listOf(post)
        coEvery { api.post(10) } returns post
        val repository = ExternalApiRepository(api)

        repository.posts() shouldHaveSize 1
        repository.post(10).title shouldBe "Titulo"
    }
}
