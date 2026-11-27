package cl.duoc.m.model

import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.maps.shouldBeEmpty
import org.junit.Test
import java.time.LocalDate

class RemoteWorkRulesTest {
    @Test
    fun validatesRequiredFields() {
        val errors = RemoteWorkRules.validation("", "", "fecha-invalida")

        errors.shouldContainKey("title")
        errors.shouldContainKey("instructions")
        errors.shouldContainKey("dueDate")
    }

    @Test
    fun acceptsValidWork() {
        RemoteWorkRules.validation("Título", "Instrucciones", LocalDate.now().toString()).shouldBeEmpty()
    }

    @Test
    fun rejectsLateDatesAndAnOverlongLabel() {
        val errors = RemoteWorkRules.validation(
            "Título", "Instrucciones", LocalDate.now().minusDays(1).toString(), "a".repeat(121)
        )
        errors.shouldContainKey("dueDate")
        errors.shouldContainKey("etiqueta")
    }
}
