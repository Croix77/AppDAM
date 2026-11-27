package cl.duoc.m.data.remote

import cl.duoc.m.BuildConfig
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.test.runTest
import okhttp3.Credentials
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test

class RetrofitInstanceTest {
    @Test
    fun exposesConfiguredServices() {
        ApiConfig.MPAZ_BASE_URL shouldBe BuildConfig.MPAZ_BASE_URL
        ApiConfig.EXTERNAL_BASE_URL shouldBe "https://jsonplaceholder.typicode.com/"

        RetrofitInstance.mpazApi(Credentials.basic("docente", "demo-test")) shouldNotBe null
        RetrofitInstance.externalApi shouldNotBe null
    }

    @Test
    fun keepsCredentialsWithTheSessionAndDoesNotFollowServerRedirects() = runTest {
        MockWebServer().use { server ->
            MockWebServer().use { redirectTarget ->
                server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", redirectTarget.url("/")))
                server.enqueue(MockResponse().setBody("[]"))
                val teacherAuth = Credentials.basic("docente", "demo-test")
                val studentAuth = Credentials.basic("estudiante", "demo-test")
                val base = server.url("/").toString()
                val teacher = RetrofitInstance.mpazApi(teacherAuth, base)
                val student = RetrofitInstance.mpazApi(studentAuth, base)

                runCatching { teacher.works() }.isFailure shouldBe true
                student.works().isEmpty() shouldBe true
                server.takeRequest().getHeader("Authorization") shouldBe teacherAuth
                server.takeRequest().getHeader("Authorization") shouldBe studentAuth
                redirectTarget.requestCount shouldBe 0
            }
        }
    }
}
