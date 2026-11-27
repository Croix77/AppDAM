package cl.duoc.m.model

import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.maps.shouldBeEmpty
import org.junit.Test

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
        RemoteWorkRules.validation("Título", "Instrucciones", "2026-12-01").shouldBeEmpty()
    }
}
