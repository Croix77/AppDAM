package cl.duoc.m.model

import java.time.LocalDate

object MpazDomainRules {
    data class PracticeSummary(val completed: Int, val total: Int, val finished: Boolean, val message: String)

    fun loginError(email: String, password: String): String? = when {
        email.isBlank() -> "Escribe tu correo"
        !email.contains("@") -> "El correo debe incluir @"
        password.isBlank() -> "Escribe tu contraseña"
        password.length < 4 -> "La contraseña debe tener al menos 4 caracteres"
        else -> null
    }

    fun practice(completed: Int, total: Int): PracticeSummary {
        val safeTotal = total.coerceAtLeast(1)
        val safeCompleted = completed.coerceIn(0, safeTotal)
        return PracticeSummary(
            completed = safeCompleted,
            total = safeTotal,
            finished = safeCompleted == safeTotal,
            message = if (safeCompleted == safeTotal) "Práctica completada" else "Quedan ${safeTotal - safeCompleted} pasos"
        )
    }

    fun testAvailable(attemptsUsed: Int, maxAttempts: Int = 3): Boolean =
        attemptsUsed.coerceAtLeast(0) < maxAttempts.coerceAtLeast(1)

    fun gradeTenths(raw: String): Int? = raw.trim().replace(',', '.').toDoubleOrNull()?.let { value ->
        if (value in 1.0..7.0) (value * 10).toInt() else null
    }

    fun workStatus(dueDate: String, today: LocalDate = LocalDate.now()): String {
        val date = runCatching { LocalDate.parse(dueDate) }.getOrNull() ?: return "Fecha inválida"
        return when {
            date.isBefore(today) -> "Vencido"
            date.isEqual(today) -> "Vence hoy"
            else -> "Pendiente"
        }
    }

    fun photoFileName(studentId: Long, path: String): String =
        "student-$studentId-" + path.substringAfterLast('/').substringAfterLast('\\').ifBlank { "avatar.jpg" }
}
