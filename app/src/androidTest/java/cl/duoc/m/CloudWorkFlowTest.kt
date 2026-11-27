package cl.duoc.m

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class CloudWorkFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun useOnlyTheIsolatedTestService() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("mpazCloud") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".validation"))
        check(BuildConfig.MPAZ_BASE_URL == "http://10.0.2.2:18089/") {
            "Inicia Spring Boot de prueba en el puerto 18089, con una base desechable"
        }
    }

    @Test
    fun teacherPublishesAnEvaluationAfterTheStudentDeliversACloudWork() {
        val title = "Actividad EV4 " + UUID.randomUUID().toString().take(8)
        val card = hasTestTag("remote-work-$title")
        val comment = "La idea principal está bien explicada."

        login("docente", "Profe123", "Mis cursos")
        openCloud()
        waitText("Actualizar desde servidor")
        fill("Título", title)
        fill("Instrucciones", "Escribe la idea principal de un cuento.")
        click("Crear en microservicio")
        waitFor(card)
        cardAction(card, "Editar etiqueta")
        waitText("Nueva etiqueta")
        fill("Nueva etiqueta", "verificado")
        click("Guardar etiqueta")
        waitText("Etiqueta: verificado")
        logout()

        login("mateo", "Aprendo123", "¿Qué exploramos?")
        openCloud()
        waitText("Todavía no tienes trabajos asignados en la nube.")
        compose.onNodeWithText("Crear en microservicio").assertDoesNotExist()
        compose.onNode(card).assertDoesNotExist()
        logout()

        login("estudiante", "Aprendo123", "¿Qué exploramos?")
        openCloud()
        waitFor(card)
        compose.onNodeWithText("Crear en microservicio").assertDoesNotExist()
        compose.onNodeWithText("Eliminar").assertDoesNotExist()
        cardAction(card, "Abrir trabajo remoto")
        waitText("Escribe tu respuesta")
        fill("Escribe tu respuesta", "Un grupo comparte sus libros y los cuida.")
        click("Entregar trabajo remoto")
        waitText("¿Entregar trabajo remoto?")
        click("Entregar", scroll = false)
        waitText("Entregado")
        logout()

        login("docente", "Profe123", "Mis cursos")
        openCloud()
        waitFor(card)
        cardAction(card, "Ver entregas")
        waitFor(hasTestTag("remote-submission-3"))
        cardAction(hasTestTag("remote-submission-3"), "Revisar entrega en la nube")
        waitText("Nota (1,0 a 7,0)")
        fill("Nota (1,0 a 7,0)", "6,5")
        fill("Comentario para el estudiante", comment)
        click("Publicar evaluación")
        waitText("¿Publicar evaluación?")
        click("Publicar", scroll = false)
        waitText("Evaluación publicada")
        logout()

        login("estudiante", "Aprendo123", "¿Qué exploramos?")
        openCloud()
        waitFor(card)
        cardAction(card, "Abrir trabajo remoto")
        waitText("Nota 6,5")
        waitText(comment)
        compose.onNodeWithText("Entregar trabajo remoto").assertDoesNotExist()
    }

    private fun login(user: String, password: String, home: String) {
        waitText("Entrar")
        fill("Usuario", user)
        fill("Clave", password)
        click("Entrar")
        waitText(home)
    }

    private fun logout() {
        click("Salir", scroll = false)
        waitText("Entrar")
    }

    private fun openCloud() {
        if (compose.onAllNodesWithText("Mis cursos").fetchSemanticsNodes().isNotEmpty()) {
            click("2.º Básico A")
            click("Trabajos", scroll = false)
        } else {
            click("Trabajos", scroll = false)
        }
        click("Abrir trabajos en la nube")
    }

    private fun fill(label: String, value: String) {
        waitFor(hasText(label) and isEnabled())
        val field = compose.onNodeWithText(label).performScrollTo()
        field.performTextReplacement(value)
        if (label != "Clave") field.assertTextContains(value)
        closeSoftKeyboard()
    }

    private fun click(text: String, scroll: Boolean = true) {
        waitFor(hasText(text) and isEnabled())
        val node = compose.onNodeWithText(text)
        if (scroll) node.performScrollTo()
        node.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick) { it() }
    }

    private fun cardAction(card: SemanticsMatcher, text: String) {
        val matcher = hasText(text) and hasAnyAncestor(card)
        waitFor(matcher and isEnabled())
        compose.onNode(matcher).performScrollTo().assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
    }

    private fun waitText(text: String) {
        try {
            waitFor(hasText(text))
        } catch (error: ComposeTimeoutException) {
            throw AssertionError("No se encontró «$text».\n${compose.onRoot().printToString()}", error)
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(20_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty())
    }
}
