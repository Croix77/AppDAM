package cl.duoc.m.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import cl.duoc.m.model.ActivityKind
import cl.duoc.m.model.Role
import cl.duoc.m.model.UnitStatus
import cl.duoc.m.repository.SchoolDatabase
import cl.duoc.m.repository.SchoolRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val databaseName = "school_viewmodel_test.db"
    private lateinit var app: Application
    private lateinit var database: SchoolDatabase
    private lateinit var vm: SchoolViewModel
    private val state get() = vm.state.value

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        app = ApplicationProvider.getApplicationContext()
        app.deleteDatabase(databaseName)
        database = SchoolDatabase(app, databaseName)
        vm = SchoolViewModel(app, database, dispatcher)
    }

    @After
    fun tearDown() {
        vm.viewModelScope.cancel()
        dispatcher.scheduler.runCurrent()
        database.close()
        app.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    @Test
    fun loginReportsErrorsAndLoadsOnlyTheAuthenticatedRole() {
        act { login(" ", "") }
        assertEquals(setOf("username", "password"), state.loginErrors.keys)
        assertNull(state.user)
        assertNull(vm.session.account.value)

        act { login("estudiante", "incorrecta") }
        assertTrue(state.loginErrors.containsKey("password"))
        assertNull(state.user)
        assertNull(vm.session.account.value)
        signInStudent()
        assertEquals(Role.ESTUDIANTE, state.user?.role)
        assertEquals(state.user, vm.session.account.value?.user)
        assertNotNull(vm.session.account.value?.identity?.authorization)
        assertEquals(8, state.lessons.size)
        assertTrue(state.students.isEmpty())
        assertTrue(state.loginErrors.isEmpty())

        act { logout() }
        assertNull(state.user)
        assertNull(vm.session.account.value)
        assertTrue(state.lessons.isEmpty())
    }

    @Test
    fun testRequiresCompletePracticeAndUpdatesResultAndProgressAfterSubmission() {
        signInStudent()
        act { selectSubject("Lenguaje") }
        assertEquals("Lenguaje", state.selectedSubject)
        act { selectLesson(1) }
        assertEquals(1L, state.lesson?.id)
        val first = state.practice.first()
        act { answerPractice(first.id, (first.correct + 1) % first.options.size) }
        assertFalse(state.answers.single().correct)
        state.test.forEach { question -> act { choose(question.id, question.correct) } }
        act { submitTest() }
        assertTrue(state.attempts.isEmpty())
        assertFalse(state.testFinished)

        state.practice.forEach { question -> act { answerPractice(question.id, question.correct) } }
        act { startTest() }
        val test = state.test
        test.forEach { question -> act { choose(question.id, question.correct) } }
        act { submitTest() }
        assertTrue(state.testFinished)
        assertEquals(test.size, state.attempts.single().score)
        assertEquals(100, state.lessonProgress[1L])
        assertTrue(state.choices.isEmpty())
        act { startTest() }
        assertFalse(state.testFinished)
        act { showTestResult() }
        assertTrue(state.testFinished)
        assertEquals(1, state.attempts.size)
    }

    @Test
    fun numericalPracticeProvidesFeedbackAndAcceptsTheCorrectNumber() {
        signInStudent()
        val repo = SchoolRepository(database)
        val lesson = state.lessons.first {
            repo.questions(it.id, false).any { question -> question.kind == ActivityKind.NUMERO }
        }
        act { selectLesson(lesson.id) }
        val question = state.practice.first { it.kind == ActivityKind.NUMERO }
        act { submitActivity(question.id, "incorrecto") }
        assertTrue(state.activityFeedback.containsKey(question.id))
        act { submitActivity(question.id, question.options[question.correct]) }
        assertFalse(state.activityFeedback.containsKey(question.id))
        assertTrue(state.answers.single { it.questionId == question.id }.correct)
    }

    @Test
    fun utpCanCreateReviewAndPublishAUnitAndSeeAuditEntries() {
        act { login("utp", "Utp12345") }
        act { newLesson() }
        assertTrue(vm.lessonErrors(listOf("Título", "")).containsKey(1))
        assertTrue(vm.questionErrors("Pregunta", listOf("A", "a", "C"), "Explicación").containsKey(1))
        act { saveLesson(null, "Lenguaje", "Lectura", "Objetivo", "Explicación", "Ejemplo", "Equipo") }
        val id = requireNotNull(state.lesson).id
        assertEquals(UnitStatus.BORRADOR, state.lesson?.status)
        assertEquals(listOf(UnitStatus.EN_REVISION), state.unitStatusTargets)
        act { saveQuestion("Práctica", listOf("A", "B", "C"), 0, "A es correcta", false) }
        act { saveQuestion("Prueba", listOf("A", "B", "C"), 1, "B es correcta", true) }
        act { setStatus(id, UnitStatus.EN_REVISION) }
        act { setStatus(id, UnitStatus.AUTORIZADO) }
        act { setStatus(id, UnitStatus.PUBLICADO) }
        act { loadAudit() }
        assertEquals(UnitStatus.PUBLICADO, state.lesson?.status)
        assertEquals(listOf(UnitStatus.DESHABILITADO), state.unitStatusTargets)
        assertTrue(state.audit.any { it.action.contains("AUTORIZADO") })
    }

    @Test
    fun teacherCanAssignAUnitAndExportTheValidatedObservation() {
        signInTeacher()
        act { selectStudent(3) }
        assertEquals(3L, state.student?.id)
        assertEquals(setOf("count", "start", "end"), vm.assignmentErrors("0", "hoy", "").keys)
        act { assign(3, 1, "0", "hoy", "") }
        assertEquals("Revisa los campos marcados", state.message)
        val today = LocalDate.now()
        act { assign(3, 1, "3", today.toString(), today.plusDays(7).toString()) }
        assertEquals(3, state.assignments.first { it.lessonId == 1L }.maxAttempts)
        act { loadReport(3, 1) }
        assertNotNull(vm.noteErrors(" "))
        act { saveNote("Revisar el orden de las palabras", true) }
        assertTrue(state.report?.validated == true)
        val destination = File.createTempFile("informe-", ".txt", app.cacheDir)
        try {
            act { exportReport(Uri.fromFile(destination)) }
            assertTrue(destination.readText().contains("Revisar el orden de las palabras"))
            assertEquals("Informe descargado", state.message)
            act { exportReport(null) }
            assertEquals("Descarga cancelada", state.message)
        } finally {
            destination.delete()
        }
    }

    @Test
    fun localWorkRemainsAvailableAcrossRolesAndShowsOnlyThePublishedReview() {
        signInTeacher()
        act { selectCourse("2.º Básico A") }
        act { newWork() }
        act { createWork("Lenguaje", "Mi cuento", "Escribe el resumen", LocalDate.now().plusDays(1).toString()) }
        val id = requireNotNull(state.work).id
        assertEquals(2, state.workStudents.size)
        act { logout() }
        signInStudent()
        act { selectWork(id) }
        assertNull(state.workResponseBlockReason)
        act { saveWorkResponse("Un resumen del cuento", false) }
        assertFalse(requireNotNull(state.ownSubmissions[id]).delivered)
        act { saveWorkResponse("Un resumen del cuento", true) }
        assertTrue(requireNotNull(state.submission).delivered)
        assertEquals("Este trabajo ya fue entregado", state.workResponseBlockReason)
        act { logout() }

        signInTeacher()
        act { selectWork(id) }
        act { selectWorkStudent(3) }
        act { saveWorkReview("6,5", "Buen resumen", false) }
        assertFalse(requireNotNull(state.submission).published)
        act { saveWorkReview("6,5", "Buen resumen", true) }
        act { logout() }
        signInStudent()
        act { selectWork(id) }
        assertEquals("6,5", state.submission?.gradeLabel)
        assertEquals("Buen resumen", state.submission?.feedback)
    }

    private fun act(action: SchoolViewModel.() -> Unit) {
        vm.action()
        dispatcher.scheduler.runCurrent()
    }

    private fun signInStudent() = act { login(" Estudiante ", "Aprendo123") }
    private fun signInTeacher() = act { login("docente", "Profe123") }
}
