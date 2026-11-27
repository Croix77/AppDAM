package cl.duoc.m.model

import java.time.LocalDate

object RemoteWorkRules {
    val subjects = WorkRules.subjects

    fun validation(title: String, instructions: String, dueDate: String): Map<String, String> = buildMap {
        if (title.isBlank()) put("title", "Escribe un título")
        if (instructions.isBlank()) put("instructions", "Escribe las instrucciones")
        if (runCatching { LocalDate.parse(dueDate) }.isFailure) {
            put("dueDate", "Usa una fecha válida: AAAA-MM-DD")
        }
    }
}
