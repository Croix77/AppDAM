package cl.duoc.m.navigation

import cl.duoc.m.model.Role

internal data class SchoolTab(val label: String, val route: String)

internal fun tabsFor(role: Role): List<SchoolTab> = when (role) {
    Role.ESTUDIANTE -> listOf(
        SchoolTab("Inicio", "home"),
        SchoolTab("Trabajos", "works"),
        SchoolTab("Perfil", "profile")
    )
    Role.DOCENTE -> listOf(
        SchoolTab("Cursos", "home"),
        SchoolTab("Curso", "course"),
        SchoolTab("Perfil", "profile")
    )
    Role.UTP -> listOf(
        SchoolTab("Gestión", "home"),
        SchoolTab("Unidades", "editor"),
        SchoolTab("Historial", "audit"),
        SchoolTab("Perfil", "profile")
    )
}
