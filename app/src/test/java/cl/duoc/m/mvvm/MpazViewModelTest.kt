package cl.duoc.m.mvvm

import cl.duoc.m.data.remote.dto.ExternalPostDto
import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.model.Role
import cl.duoc.m.mvvm.event.MpazEvent
import cl.duoc.m.mvvm.viewmodel.MpazViewModel
import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.SyncRepository
import cl.duoc.m.repository.SyncResult
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeBlank
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MpazViewModelTest {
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
    fun loadsExternalPosts() = runTest {
        val sync = mockk<SyncRepository>(relaxed = true)
        val external = mockk<ExternalApiRepository>()
        coEvery { external.posts() } returns listOf(ExternalPostDto(1, 10, "Título", "Cuerpo"))
        val vm = MpazViewModel(sync, external)

        vm.loadExternalPosts()

        vm.state.value.externalPosts shouldHaveSize 1
        vm.state.value.externalPosts.first().title shouldBe "Título"
        vm.state.value.externalError shouldBe null
    }

    @Test
    fun loadsRemoteWorksAndKeepsOfflineState() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        val work = RemoteWorkDto(1, 2, "2° Básico A", "Lenguaje", "Trabajo", "Instrucciones", "2026-12-01", "demo")
        coEvery { sync.refresh() } returns SyncResult(listOf(work), offline = true, error = "Sin red")
        val vm = MpazViewModel(sync, external)

        vm.loadRemoteWorks()

        vm.state.value.remoteWorks shouldHaveSize 1
        vm.state.value.remoteOffline shouldBe true
        vm.state.value.remoteError shouldBe "Sin red"
    }

    @Test
    fun createsRemoteWorkAndAddsItToState() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        val created = RemoteWorkDto(7, 1, "2° Básico A", "Lenguaje", "Creado", "Instrucciones", "2026-12-01", "demo")
        coEvery { sync.create(any()) } returns Result.success(created)
        val vm = MpazViewModel(sync, external)

        vm.onEvent(
            MpazEvent.CreateRemoteWork(
                title = "Creado",
                subject = "Lenguaje",
                course = "2° Básico A",
                instructions = "Instrucciones",
                dueDate = "2026-12-01",
                etiqueta = "demo"
            )
        )

        vm.state.value.remoteWorks shouldHaveSize 1
        vm.state.value.remoteWorks.first().id shouldBe 7
        vm.state.value.message shouldBe "Trabajo remoto creado"
    }

    @Test
    fun exposesRoleTabsAndPermissionMessages() {
        val vm = MpazViewModel(
            mockk<SyncRepository>(relaxed = true),
            mockk<ExternalApiRepository>(relaxed = true)
        )

        vm.tabsFor(Role.ESTUDIANTE).map { it.label } shouldBe listOf("Inicio", "Trabajos", "Perfil")
        vm.tabsFor(Role.DOCENTE).map { it.label } shouldBe listOf("Cursos", "Curso", "Perfil")
        vm.tabsFor(Role.UTP).map { it.label } shouldBe listOf("Gestión", "Unidades", "Historial", "Perfil")

        vm.onEvent(MpazEvent.PermissionResult("cámara", false))
        vm.state.value.permissionMessage shouldBe "Permiso rechazado: cámara. Puedes volver a intentarlo."
        vm.onEvent(MpazEvent.ClearPermissionMessage)
        vm.state.value.permissionMessage shouldBe null

        vm.onEvent(MpazEvent.PermissionResult("cámara", true))
        vm.state.value.permissionMessage shouldBe "Permiso concedido: cámara"
    }

    @Test
    fun reportsExternalApiFailure() = runTest {
        val sync = mockk<SyncRepository>(relaxed = true)
        val external = mockk<ExternalApiRepository>()
        coEvery { external.posts() } throws IOException("API caída")
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.LoadExternalPosts)

        vm.state.value.externalLoading shouldBe false
        vm.state.value.externalError shouldBe "API caída"
    }

    @Test
    fun rejectsInvalidCreateInput() = runTest {
        val sync = mockk<SyncRepository>(relaxed = true)
        val external = mockk<ExternalApiRepository>(relaxed = true)
        val vm = MpazViewModel(sync, external)

        vm.onEvent(
            MpazEvent.CreateRemoteWork(
                title = " ",
                subject = "Lenguaje",
                course = "2° Básico A",
                instructions = "Instrucciones",
                dueDate = "2026-12-01"
            )
        )

        vm.state.value.message shouldBe "Escribe un título"
        coVerify(exactly = 0) { sync.create(any()) }
    }

    @Test
    fun appliesDefaultsWhenCreateFieldsAreBlank() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        val created = RemoteWorkDto(8, 1, "2° Básico A", "Lenguaje", "Creado", "Instrucciones", "2026-12-04", "")
        val slot = slot<RemoteWorkDto>()
        coEvery { sync.create(capture(slot)) } returns Result.success(created)
        val vm = MpazViewModel(sync, external)

        vm.onEvent(
            MpazEvent.CreateRemoteWork(
                title = "Creado",
                subject = "",
                course = "",
                instructions = "Instrucciones",
                dueDate = "2026-12-01",
                etiqueta = ""
            )
        )

        slot.captured.course shouldBe "2° Básico A"
        slot.captured.subject.shouldNotBeBlank()
        slot.captured.dueDate shouldBe "2026-12-01"
        slot.captured.etiqueta shouldBe ""
        vm.state.value.message shouldBe "Trabajo remoto creado"
    }

    @Test
    fun reportsCreateFailure() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        coEvery { sync.create(any()) } returns Result.failure(IOException("Sin red"))
        val vm = MpazViewModel(sync, external)

        vm.onEvent(
            MpazEvent.CreateRemoteWork(
                title = "Creado",
                subject = "Lenguaje",
                course = "2° Básico A",
                instructions = "Instrucciones",
                dueDate = "2026-12-01"
            )
        )

        vm.state.value.busy shouldBe false
        vm.state.value.remoteError shouldBe "Sin red"
    }

    @Test
    fun deletesRemoteWork() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        coEvery { sync.delete(7) } returns Result.success(Unit)
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.DeleteRemoteWork(7))

        vm.state.value.busy shouldBe false
        vm.state.value.message shouldBe "Trabajo remoto eliminado"
        coVerify { sync.delete(7) }
    }

    @Test
    fun reportsDeleteFailure() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        coEvery { sync.delete(9) } returns Result.failure(IOException("Sin red"))
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.DeleteRemoteWork(9))

        vm.state.value.busy shouldBe false
        vm.state.value.remoteError shouldBe "Sin red"
    }

    @Test
    fun clearsMessages() = runTest {
        val vm = MpazViewModel(
            mockk<SyncRepository>(relaxed = true),
            mockk<ExternalApiRepository>(relaxed = true)
        )

        vm.onEvent(MpazEvent.PermissionResult("galería", true))
        vm.onEvent(MpazEvent.ClearMessage)
        vm.clearMessage()

        vm.state.value.message shouldBe null
    }

    @Test
    fun usesDefaultMessagesWhenErrorsHaveNoMessage() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>()
        coEvery { external.posts() } throws IOException()
        coEvery { sync.create(any()) } returns Result.failure(IOException())
        coEvery { sync.delete(1) } returns Result.failure(IOException())
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.LoadExternalPosts)
        vm.state.value.externalError shouldBe "No pudimos cargar la API externa"

        vm.onEvent(
            MpazEvent.CreateRemoteWork(
                title = "Creado",
                subject = "Lenguaje",
                course = "2° Básico A",
                instructions = "Instrucciones",
                dueDate = "2026-12-01"
            )
        )
        vm.state.value.remoteError shouldBe "No pudimos crear el trabajo remoto"

        vm.onEvent(MpazEvent.DeleteRemoteWork(1))
        vm.state.value.remoteError shouldBe "No pudimos eliminar el trabajo remoto"
    }

    @Test
    fun validatesLoginPracticeTestsWorkAndPhotoRules() {
        val vm = MpazViewModel(
            mockk<SyncRepository>(relaxed = true),
            mockk<ExternalApiRepository>(relaxed = true)
        )

        vm.loginError("", "abc") shouldBe "Escribe tu correo"
        vm.loginError("ana", "abc") shouldBe "El correo debe incluir @"
        vm.loginError("ana@", "") shouldBe "Escribe tu contraseña"
        vm.loginError("ana@mpaz.cl", "12") shouldBe "La contraseña debe tener al menos 4 caracteres"
        vm.loginError("ana@mpaz.cl", "1234") shouldBe null
        vm.practice(2, 4).message shouldBe "Quedan 2 pasos"
        vm.practice(4, 4).finished shouldBe true
        vm.practice(-2, 0).total shouldBe 1
        vm.testAvailable(2) shouldBe true
        vm.testAvailable(3) shouldBe false
        vm.testAvailable(0) shouldBe true
        vm.gradeTenths("6,5") shouldBe 65
        vm.gradeTenths("8,0") shouldBe null
        vm.gradeTenths("") shouldBe null
        vm.workStatus("2020-01-01") shouldBe "Vencido"
        vm.workStatus(LocalDate.now().toString()) shouldBe "Vence hoy"
        vm.workStatus(LocalDate.now().plusDays(1).toString()) shouldBe "Pendiente"
        vm.workStatus("fecha") shouldBe "Fecha inválida"
        vm.photoFileName(3, "C:/tmp/capture_1.jpg") shouldBe "student-3-capture_1.jpg"
        vm.photoFileName(3, "") shouldBe "student-3-avatar.jpg"
    }

    @Test
    fun updatesEtiquetaThroughViewModel() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        val work = RemoteWorkDto(1, 2, "2° Básico A", "Lenguaje", "Trabajo", "Instrucciones", "2026-12-01", "demo")
        val updated = work.copy(etiqueta = "defensa-vivo")
        coEvery { sync.refresh() } returns SyncResult(listOf(work), offline = false)
        coEvery { sync.update(1, any()) } returns Result.success(updated)
        val vm = MpazViewModel(sync, external)
        vm.loadRemoteWorks()

        vm.onEvent(MpazEvent.UpdateRemoteWork(work, "defensa-vivo"))

        vm.state.value.remoteWorks.first().etiqueta shouldBe "defensa-vivo"
        vm.state.value.message shouldBe "Etiqueta actualizada en el microservicio"
        coVerify { sync.update(1, any()) }
    }

    @Test
    fun uploadsPhotoThroughViewModel() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        coEvery { sync.uploadPhoto(3, "/tmp/avatar.jpg") } returns Result.success(
            PhotoResponseDto(5, 3, "avatar.jpg", "2026-11-27")
        )
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.UploadPhoto(3, "/tmp/avatar.jpg"))

        vm.state.value.uploadingPhoto shouldBe false
        vm.state.value.message shouldBe "Foto subida: avatar.jpg"
        coVerify { sync.uploadPhoto(3, "/tmp/avatar.jpg") }
    }

    @Test
    fun reportsUploadPhotoFailure() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>(relaxed = true)
        coEvery { sync.uploadPhoto(3, any()) } returns Result.failure(IOException("Sin red"))
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.UploadPhoto(3, "/tmp/avatar.jpg"))

        vm.state.value.uploadingPhoto shouldBe false
        vm.state.value.remoteError shouldBe "Sin red"
    }

    @Test
    fun rejectsInvalidUpdateRequests() = runTest {
        val sync = mockk<SyncRepository>(relaxed = true)
        val external = mockk<ExternalApiRepository>(relaxed = true)
        val vm = MpazViewModel(sync, external)
        val work = RemoteWorkDto(null, 1, "Curso", "Lenguaje", "T", "I", "2026-12-01")

        vm.onEvent(MpazEvent.UpdateRemoteWork(work, "demo"))
        vm.state.value.message shouldBe "El trabajo todavía no tiene id remoto"

        val saved = work.copy(id = 2)
        vm.onEvent(MpazEvent.UpdateRemoteWork(saved, "x".repeat(121)))
        vm.state.value.message shouldBe "La etiqueta no puede superar 120 caracteres"
        coVerify(exactly = 0) { sync.update(any(), any()) }
    }

    @Test
    fun reportsUpdateFailureAndExternalDetailFailure() = runTest {
        val sync = mockk<SyncRepository>()
        val external = mockk<ExternalApiRepository>()
        val work = RemoteWorkDto(2, 1, "Curso", "Lenguaje", "T", "I", "2026-12-01")
        coEvery { sync.update(2, any()) } returns Result.failure(IOException("Sin red"))
        coEvery { external.post(5) } throws IOException("Detalle caído")
        val vm = MpazViewModel(sync, external)

        vm.onEvent(MpazEvent.UpdateRemoteWork(work, "demo"))
        vm.state.value.remoteError shouldBe "Sin red"

        vm.onEvent(MpazEvent.LoadExternalPost(5))
        vm.state.value.externalError shouldBe "Detalle caído"
    }
}
