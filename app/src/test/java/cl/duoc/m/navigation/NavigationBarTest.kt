package cl.duoc.m.navigation

import cl.duoc.m.model.Role
import cl.duoc.m.navigation.tabsFor
import io.kotest.matchers.shouldBe
import org.junit.Test

class NavigationBarTest {
    @Test
    fun studentTabs() {
        tabsFor(Role.ESTUDIANTE).map { it.label to it.route } shouldBe listOf(
            "Inicio" to "home",
            "Trabajos" to "works",
            "Perfil" to "profile"
        )
    }

    @Test
    fun teacherTabs() {
        tabsFor(Role.DOCENTE).map { it.label to it.route } shouldBe listOf(
            "Cursos" to "home",
            "Curso" to "course",
            "Perfil" to "profile"
        )
    }

    @Test
    fun utpTabs() {
        tabsFor(Role.UTP).map { it.label to it.route } shouldBe listOf(
            "Gestión" to "home",
            "Unidades" to "editor",
            "Historial" to "audit",
            "Perfil" to "profile"
        )
    }
}
