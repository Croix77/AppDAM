package cl.duoc.m.viewmodel

import cl.duoc.m.data.remote.dto.ExternalPostDto
import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.SchoolSession
import cl.duoc.m.repository.SyncRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ApiScreenTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsPostsForExternalScreen() = runTest {
        val external = mockk<ExternalApiRepository>()
        coEvery { external.posts() } returns listOf(ExternalPostDto(1, 1, "Título", "Cuerpo"))
        val vm = MpazViewModel({ _, _ -> mockk<SyncRepository>(relaxed = true) }, external, SchoolSession())

        vm.onEvent(MpazEvent.LoadExternalPosts)

        vm.state.value.externalPosts.size shouldBe 1
        vm.state.value.externalError shouldBe null
    }

    @Test
    fun reportsErrorForExternalScreen() = runTest {
        val external = mockk<ExternalApiRepository>()
        coEvery { external.posts() } throws IOException("Sin conexión")
        val vm = MpazViewModel({ _, _ -> mockk<SyncRepository>(relaxed = true) }, external, SchoolSession())

        vm.onEvent(MpazEvent.LoadExternalPosts)

        vm.state.value.externalError shouldBe "Sin conexión"
    }

    @Test
    fun loadsPostDetailById() = runTest {
        val external = mockk<ExternalApiRepository>()
        coEvery { external.post(7) } returns ExternalPostDto(1, 7, "Detalle", "Contenido")
        val vm = MpazViewModel({ _, _ -> mockk<SyncRepository>(relaxed = true) }, external, SchoolSession())

        vm.onEvent(MpazEvent.LoadExternalPost(7))

        vm.state.value.externalPostDetail?.id shouldBe 7
        vm.state.value.externalPostDetail?.title shouldBe "Detalle"
    }

    @Test
    fun reportsDefaultErrorForPostDetail() = runTest {
        val external = mockk<ExternalApiRepository>()
        coEvery { external.post(9) } throws IOException()
        val vm = MpazViewModel({ _, _ -> mockk<SyncRepository>(relaxed = true) }, external, SchoolSession())

        vm.onEvent(MpazEvent.LoadExternalPost(9))

        vm.state.value.externalError shouldBe null
        vm.state.value.externalDetailError shouldBe "No pudimos cargar el detalle de la API externa"
    }
}
