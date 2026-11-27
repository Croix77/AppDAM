package cl.duoc.m.viewmodel

import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.SchoolSession
import cl.duoc.m.repository.SyncRepository
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PermissionFlowTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = MpazViewModel(
        { _, _ -> mockk<SyncRepository>(relaxed = true) },
        mockk<ExternalApiRepository>(relaxed = true),
        SchoolSession()
    )

    @Test
    fun tracksRequestAndGrantedPermission() {
        val vm = viewModel()

        vm.onEvent(MpazEvent.RequestPermission("cámara"))
        vm.state.value.pendingPermission shouldBe "cámara"

        vm.onEvent(MpazEvent.PermissionResult("cámara", true))
        vm.state.value.pendingPermission shouldBe null
        vm.state.value.permissionMessage shouldBe "Permiso concedido: cámara"
    }

    @Test
    fun showsRetryMessageWhenPermissionIsRejected() {
        val vm = viewModel()

        vm.onEvent(MpazEvent.RequestPermission("fototeca"))
        vm.onEvent(MpazEvent.PermissionResult("fototeca", false))

        vm.state.value.permissionMessage shouldBe "Permiso rechazado: fototeca. Puedes volver a intentarlo."
        vm.onEvent(MpazEvent.ClearPermissionMessage)
        vm.state.value.permissionMessage shouldBe null
    }
}
