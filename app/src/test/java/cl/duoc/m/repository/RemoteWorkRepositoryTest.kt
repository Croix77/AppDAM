package cl.duoc.m.repository

import cl.duoc.m.data.remote.MpazApiService
import cl.duoc.m.data.remote.dto.SubmissionDto
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File

class RemoteWorkRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var api: MpazApiService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MpazApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun listsWorksFromMicroservice() = runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """[{"id":1,"teacherId":2,"course":"2° Básico A","subject":"Lenguaje",
                    "title":"Trabajo remoto","instructions":"Responde","dueDate":"2026-12-01","etiqueta":"demo",
                    "canSubmit":false,"submissionBlockReason":"Este trabajo ya fue entregado"}]"""
                )
        )
        val repository = RemoteWorkRepository(api)

        val works = repository.works()

        works shouldHaveSize 1
        works.first().title shouldBe "Trabajo remoto"
        works.first().canSubmit shouldBe false
        works.first().submissionBlockReason shouldBe "Este trabajo ya fue entregado"
        server.takeRequest().path shouldBe "/api/works"
    }

    @Test
    fun deletesWorkWith204() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        val repository = RemoteWorkRepository(api)

        repository.delete(4)

        server.takeRequest().path shouldBe "/api/works/4"
    }

    @Test
    fun throwsWhenDeleteFails() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        val repository = RemoteWorkRepository(api)

        runCatching { repository.delete(9) }.isFailure shouldBe true
    }

    @Test
    fun exposesTheServerMessageWhenWorkAlreadyHasSubmissions() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(409)
                .setBody("""{"message":"El trabajo tiene entregas y no se puede eliminar"}""")
        )
        val exception = runCatching { RemoteWorkRepository(api).delete(1) }.exceptionOrNull() as RemoteApiException
        exception.status shouldBe 409
        exception.message shouldBe "El trabajo tiene entregas y no se puede eliminar"
    }

    @Test
    fun sendsSubmissionAndReviewThroughRetrofit() = runTest {
        val submitted = """{"id":5,"workId":1,"studentId":3,"response":"Listo","submittedAt":"2026-11-27T10:00:00",
            "gradeTenths":null,"feedback":"","published":false}"""
        val published = """{"id":5,"workId":1,"studentId":3,"response":"Listo","submittedAt":"2026-11-27T10:00:00",
            "gradeTenths":65,"feedback":"Bien","published":true}"""
        server.enqueue(MockResponse().setResponseCode(201).setBody(submitted))
        server.enqueue(MockResponse().setBody(published))
        val repo = RemoteWorkRepository(api)
        val delivery = repo.submit(SubmissionDto(workId = 1, studentId = 3, response = "Listo"))
        val reviewed = repo.review(5, delivery.copy(gradeTenths = 65, feedback = "Bien", published = true))

        val submitRequest = server.takeRequest()
        submitRequest.method shouldBe "POST"
        submitRequest.path shouldBe "/api/submissions"
        val reviewRequest = server.takeRequest()
        reviewRequest.method shouldBe "PUT"
        reviewRequest.path shouldBe "/api/submissions/5"
        reviewed.gradeTenths shouldBe 65
        reviewed.published shouldBe true
    }

    @Test
    fun loadsSingleWorkUpdatesAndSubmissions() = runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """{"id":1,"teacherId":2,"course":"2 Basico A","subject":"Lenguaje",
                    "title":"Trabajo","instructions":"Responde","dueDate":"2026-12-01","etiqueta":"demo"}"""
                )
        )
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """{"id":1,"teacherId":2,"course":"2 Basico A","subject":"Lenguaje",
                    "title":"Actualizado","instructions":"Responde","dueDate":"2026-12-02","etiqueta":"demo"}"""
                )
        )
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """[{"id":5,"workId":1,"studentId":3,"response":"Listo",
                    "submittedAt":"2026-11-27","gradeTenths":70,"feedback":"Bien","published":true}]"""
                )
        )
        val repository = RemoteWorkRepository(api)
        val updated = cl.duoc.m.data.remote.dto.RemoteWorkDto(
            id = 1,
            teacherId = 2,
            course = "2 Basico A",
            subject = "Lenguaje",
            title = "Actualizado",
            instructions = "Responde",
            dueDate = "2026-12-02",
            etiqueta = "demo"
        )

        repository.work(1).title shouldBe "Trabajo"
        repository.update(1, updated).title shouldBe "Actualizado"
        repository.submissions(1).first().response shouldBe "Listo"
    }

    @Test
    fun uploadsPhotoWithMultipart() = runTest {
        val file = File.createTempFile("mpaz-test-", ".jpg")
        file.writeBytes("contenido".toByteArray())
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"id":2,"studentId":3,"fileName":"avatar.jpg","uploadedAt":"2026-11-27"}""")
        )
        val repository = RemoteWorkRepository(api)

        val photo = repository.uploadPhoto(3, file.absolutePath)

        photo.studentId shouldBe 3
        photo.fileName shouldBe "avatar.jpg"
        server.takeRequest().path shouldBe "/api/photos"
        file.delete()
    }

    @Test
    fun uploadsPngAndRejectsMissingFile() = runTest {
        val file = File.createTempFile("mpaz-test-", ".png")
        file.writeBytes("png".toByteArray())
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"id":6,"studentId":3,"fileName":"avatar.png","uploadedAt":"2026-11-27"}""")
        )
        val repository = RemoteWorkRepository(api)

        repository.uploadPhoto(3, file.absolutePath).fileName shouldBe "avatar.png"

        runCatching { repository.uploadPhoto(3, file.absolutePath + ".missing") }.isFailure shouldBe true
        file.delete()
    }

    @Test
    fun readsHealth() = runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"status":"UP"}""")
        )
        val repository = RemoteWorkRepository(api)

        repository.health()["status"] shouldBe "UP"
    }
}
