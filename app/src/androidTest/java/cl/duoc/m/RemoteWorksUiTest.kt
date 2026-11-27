package cl.duoc.m

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard
import cl.duoc.m.data.remote.dto.ExternalPostDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.model.Role
import cl.duoc.m.model.User
import cl.duoc.m.viewmodel.MpazEvent
import cl.duoc.m.viewmodel.MpazUiState
import cl.duoc.m.ui.screens.ExternalPostsScreen
import cl.duoc.m.ui.screens.RemoteWorksScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class RemoteWorksUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun failedCreationKeepsTypedFieldsForRetry() {
        val state = mutableStateOf(MpazUiState(remoteCourses = listOf(course)))
        val savedRequests = mutableListOf<MpazEvent.CreateRemoteWork>()
        compose.setContent {
            MaterialTheme {
                RemoteWorksScreen(state.value, teacher, course, onEvent = { event ->
                    if (event is MpazEvent.CreateRemoteWork) {
                        savedRequests += event
                        state.value = state.value.copy(busy = true, remoteError = null)
                    }
                }, onOpen = {})
            }
        }

        compose.onNodeWithText("Título").performScrollTo().performTextInput("Mi reseña")
        compose.onNodeWithText("Instrucciones").performScrollTo().performTextInput("Escribe tus ideas.")
        closeSoftKeyboard()
        compose.onNodeWithText("Crear en microservicio").performScrollTo().performClick()

        compose.runOnIdle {
            assertEquals(1, savedRequests.size)
            state.value = state.value.copy(busy = false, remoteError = "El servidor no respondió")
        }
        compose.onNodeWithText("Crear en microservicio").performScrollTo().performClick()

        compose.runOnIdle {
            assertEquals(2, savedRequests.size)
            assertEquals(savedRequests.first(), savedRequests.last())
            assertEquals(course, savedRequests.last().course)
        }
    }

    @Test
    fun studentOpensTheWorkWithoutTeacherControls() {
        var openId: Long? = null
        val work = RemoteWorkDto(
            id = 7, teacherId = 2, course = course, subject = "Lenguaje",
            title = "Una reseña", instructions = "Escribe tus ideas.",
            dueDate = LocalDate.now().plusDays(7).toString()
        )
        compose.setContent {
            MaterialTheme {
                RemoteWorksScreen(
                    MpazUiState(remoteWorks = listOf(work)), student, "",
                    onEvent = {}, onOpen = { openId = it }
                )
            }
        }

        compose.onNodeWithText("Crear en microservicio").assertDoesNotExist()
        compose.onNodeWithText("Editar etiqueta").assertDoesNotExist()
        compose.onNodeWithText("Eliminar").assertDoesNotExist()
        compose.onNodeWithText("Abrir trabajo remoto").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(7L, openId) }
    }

    @Test
    fun externalPostDetailOpensWhereItIsSelected() {
        val listed = ExternalPostDto(userId = 2, id = 17, title = "Publicación de prueba", body = "Resumen")
        val state = mutableStateOf(MpazUiState(externalPosts = listOf(listed)))
        compose.setContent {
            MaterialTheme {
                ExternalPostsScreen(state.value) { event ->
                    when (event) {
                        is MpazEvent.LoadExternalPost -> state.value = state.value.copy(
                            externalPostDetail = listed.copy(id = event.id, body = "Detalle consultado")
                        )
                        MpazEvent.ClearExternalDetail -> state.value = state.value.copy(externalPostDetail = null)
                        else -> Unit
                    }
                }
            }
        }

        compose.onNodeWithText("Ver detalle").performScrollTo().performClick()
        compose.onNodeWithText("Detalle consultado").assertIsDisplayed()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Detalle consultado").assertDoesNotExist()
    }

    private companion object {
        const val course = "2.º Básico A"
        val teacher = User(2, "docente", "Docente de prueba", Role.DOCENTE, course, null)
        val student = User(3, "estudiante", "Estudiante de prueba", Role.ESTUDIANTE, course, 2)
    }
}
