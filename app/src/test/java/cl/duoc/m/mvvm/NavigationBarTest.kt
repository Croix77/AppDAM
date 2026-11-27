package cl.duoc.m.mvvm

import cl.duoc.m.model.Role
import cl.duoc.m.mvvm.viewmodel.MpazViewModel
import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.SyncRepository
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import org.junit.Test

class NavigationBarTest {
    private val vm = MpazViewModel(
        mockk<SyncRepository>(relaxed = true),
        mockk<ExternalApiRepository>(relaxed = true)
    )

    @Test
    fun studentTabs() {
        vm.tabsFor(Role.ESTUDIANTE).map { it.label to it.route } shouldBe listOf(
            "Inicio" to "home",
            "Trabajos" to "works",
            "Perfil" to "profile"
        )
    }

    @Test
    fun teacherTabs() {
        vm.tabsFor(Role.DOCENTE).map { it.label to it.route } shouldBe listOf(
            "Cursos" to "home",
            "Curso" to "course",
            "Perfil" to "profile"
        )
    }

    @Test
    fun utpTabs() {
        vm.tabsFor(Role.UTP).map { it.label to it.route } shouldBe listOf(
            "Gestión" to "home",
            "Unidades" to "editor",
            "Historial" to "audit",
            "Perfil" to "profile"
        )
    }
}
