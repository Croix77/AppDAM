package cl.duoc.m.viewmodel

import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import cl.duoc.m.model.Role
import cl.duoc.m.model.User
import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.RemoteApiException
import cl.duoc.m.repository.SchoolSession
import cl.duoc.m.repository.SyncRepository
import cl.duoc.m.repository.SyncResult
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Credentials
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MpazViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val session = SchoolSession()
    private val courseA = "2.º Básico A"
    private val courseB = "2.º Básico B"
    private val teacher = User(2, "docente", "Docente", Role.DOCENTE, courseA, null)
    private val student = User(3, "estudiante", "Sol", Role.ESTUDIANTE, courseA, 2)
    private val otherCourse = User(5, "mateo", "Mateo", Role.ESTUDIANTE, courseB, 2)
    private val due = LocalDate.now().plusDays(7).toString()
    private val work = RemoteWorkDto(12, teacher.id, courseA, "Lenguaje", "Trabajo", "Lee y responde", due)
    private val delivery = SubmissionDto(9, 12, student.id, "Mi respuesta", "2026-11-27T10:00:00")

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() {
        session.end()
        Dispatchers.resetMain()
    }

    private fun viewModel(sync: SyncRepository) =
        MpazViewModel({ _, _ -> sync }, mockk<ExternalApiRepository>(relaxed = true), session)

    private fun signInAs(user: User) {
        session.start(user, "demo-test")
        session.update(user, if (user.role == Role.DOCENTE) listOf(student, otherCourse) else emptyList())
    }

    private fun SyncRepository.stubWorks(vararg works: RemoteWorkDto) {
        coEvery { refresh() } returns SyncResult(works.toList(), offline = false)
        works.forEach { work ->
            work.id?.let { id -> coEvery { this@stubWorks.work(id) } returns Result.success(work) }
        }
    }

    private fun MpazViewModel.openWork() {
        loadRemoteWorks()
        onEvent(MpazEvent.LoadRemoteSubmissions(12))
    }

    private fun create(course: String = courseA, title: String = "Trabajo") =
        MpazEvent.CreateRemoteWork(title, "Lenguaje", course, "Lee y responde", due, "Anotación")

    @Test
    fun createsServiceOnlyForTheSuccessfulLocalAccountAndClearsOnLogout() = runTest {
        val sync = mockk<SyncRepository>()
        sync.stubWorks(work)
        val sessions = mutableListOf<Pair<Long, String>>()
        val vm = MpazViewModel({ accountId, header ->
            sessions += accountId to header
            sync
        }, mockk(relaxed = true), session)

        sessions shouldBe emptyList()
        signInAs(teacher)
        vm.loadRemoteWorks()

        sessions shouldBe listOf(teacher.id to Credentials.basic("docente", "demo-test", Charsets.UTF_8))
        vm.state.value.remoteCourses shouldBe listOf(courseA, courseB)
        vm.state.value.remoteWorks shouldBe listOf(work)
        session.end()
        vm.state.value.remoteWorks shouldBe emptyList()
        vm.state.value.remoteCourses shouldBe emptyList()
        sessions.size shouldBe 1
    }

    @Test
    fun ignoresAnOldRefreshWhenSwitchingToAnotherAccount() = runTest {
        val firstSync = mockk<SyncRepository>()
        val secondSync = mockk<SyncRepository>()
        val response = CompletableDeferred<SyncResult>()
        coEvery { firstSync.refresh() } coAnswers { response.await() }
        secondSync.stubWorks(work.copy(id = 13, course = courseB))
        val vm = MpazViewModel({ id, _ -> if (id == teacher.id) firstSync else secondSync }, mockk(relaxed = true), session)

        signInAs(teacher)
        vm.loadRemoteWorks()
        vm.state.value.remoteLoading shouldBe true

        signInAs(otherCourse)
        vm.loadRemoteWorks()
        response.complete(SyncResult(listOf(work), offline = false))

        vm.state.value.remoteWorks.map { it.id } shouldBe listOf(13L)
    }

    @Test
    fun studentCloudReadOnlyShowsOwnCourseAndRejectsTeacherControls() = runTest {
        val sync = mockk<SyncRepository>()
        val legacyCourse = work.copy(course = "2° Básico A")
        coEvery { sync.refresh() } returns SyncResult(
            listOf(legacyCourse, work.copy(id = 13, course = courseB)), offline = true, error = "Sin red"
        )
        val vm = viewModel(sync)
        signInAs(student)
        vm.loadRemoteWorks()

        vm.state.value.remoteWorks shouldBe listOf(legacyCourse)
        vm.state.value.remoteOffline shouldBe true
        vm.onEvent(create())
        vm.onEvent(MpazEvent.DeleteRemoteWork(12))
        vm.state.value.remoteError shouldBe "Solo el docente puede gestionar los trabajos en la nube"
        coVerify(exactly = 0) { sync.create(any()) }
        coVerify(exactly = 0) { sync.delete(any()) }
    }

    @Test
    fun rejectsMissingTitleAndUnassignedCourseBeforeSending() = runTest {
        val sync = mockk<SyncRepository>()
        val vm = viewModel(sync)
        signInAs(teacher)

        vm.onEvent(create(title = " "))
        vm.state.value.remoteError shouldBe "Escribe un título"
        vm.onEvent(create(course = "Otro curso"))
        vm.state.value.remoteError shouldBe "Selecciona uno de tus cursos"
        coVerify(exactly = 0) { sync.create(any()) }
    }

    @Test
    fun marksCreateSuccessfulOnlyAfterTheServerSavesOwnTeacherAndCourse() = runTest {
        val sync = mockk<SyncRepository>()
        val payload = slot<RemoteWorkDto>()
        val saved = work.copy(course = courseB)
        coEvery { sync.create(capture(payload)) } returnsMany listOf(
            Result.failure(IOException("Sin red")), Result.success(saved)
        )
        val vm = viewModel(sync)
        signInAs(teacher)

        vm.onEvent(create(course = courseB))
        vm.state.value.remoteCreatedVersion shouldBe 0
        vm.state.value.remoteError shouldBe "Sin red"
        vm.state.value.busy shouldBe false

        vm.onEvent(create(course = courseB))
        payload.captured.teacherId shouldBe teacher.id
        payload.captured.course shouldBe courseB
        vm.state.value.remoteWorks shouldBe listOf(saved)
        vm.state.value.remoteCreatedVersion shouldBe 1
    }

    @Test
    fun keepsCanonicalWorkAndAppliesOnlyValidLabelOnSuccessfulEdit() = runTest {
        val sync = mockk<SyncRepository>()
        sync.stubWorks(work, work.copy(id = 13, teacherId = 100))
        val changed = work.copy(etiqueta = "Nueva")
        coEvery { sync.update(12, changed) } returnsMany listOf(
            Result.failure(IOException("Sin red")), Result.success(changed)
        )
        val vm = viewModel(sync)
        signInAs(teacher)
        vm.loadRemoteWorks()
        vm.state.value.remoteWorks shouldBe listOf(work)

        vm.onEvent(MpazEvent.UpdateRemoteWork(work, "x".repeat(121)))
        vm.state.value.remoteError shouldBe "La etiqueta no puede superar 120 caracteres"
        coVerify(exactly = 0) { sync.update(any(), any()) }

        val request = MpazEvent.UpdateRemoteWork(work.copy(course = "Otro curso"), " Nueva ")
        vm.onEvent(request)
        vm.state.value.remoteEditedVersion shouldBe 0
        vm.state.value.remoteWorks shouldBe listOf(work)

        vm.onEvent(request)
        vm.state.value.remoteEditedVersion shouldBe 1
        vm.state.value.remoteWorks shouldBe listOf(changed)
    }

    @Test
    fun keepsWorkOnDeletionConflictAndRemovesItOnlyOnSuccess() = runTest {
        val sync = mockk<SyncRepository>()
        sync.stubWorks(work)
        coEvery { sync.delete(12) } returnsMany listOf(
            Result.failure(RemoteApiException(409, "El trabajo tiene entregas")), Result.success(Unit)
        )
        val vm = viewModel(sync)
        signInAs(teacher)
        vm.loadRemoteWorks()

        vm.onEvent(MpazEvent.DeleteRemoteWork(12))
        vm.state.value.remoteWorks shouldBe listOf(work)
        vm.state.value.remoteError shouldBe "El trabajo tiene entregas"

        vm.onEvent(MpazEvent.DeleteRemoteWork(12))
        vm.state.value.remoteWorks shouldBe emptyList()
        vm.state.value.remoteError shouldBe null
    }

    @Test
    fun hidesPeerSubmissionsAndUnpublishedGradesButShowsPublishedGrades() = runTest {
        val sync = mockk<SyncRepository>()
        sync.stubWorks(work)
        val draft = delivery.copy(gradeTenths = 65, feedback = "Privado")
        val published = draft.copy(feedback = "Publicado", published = true)
        coEvery { sync.submissions(12) } returnsMany listOf(
            Result.success(listOf(draft, draft.copy(id = 10, studentId = 4))),
            Result.success(listOf(published))
        )
        val vm = viewModel(sync)
        signInAs(student)
        vm.openWork()

        vm.state.value.remoteSubmissionsLoaded shouldBe true
        vm.state.value.remoteSubmissions shouldBe listOf(delivery)
        vm.onEvent(MpazEvent.LoadRemoteSubmissions(12))
        vm.state.value.remoteSubmissions shouldBe listOf(published)
    }

    @Test
    fun studentCanRetryDeliveryAndCannotDeliverTwiceOrWithEmptyText() = runTest {
        val sync = mockk<SyncRepository>()
        val allowedByServer = work.copy(
            dueDate = LocalDate.now().minusDays(1).toString(),
            canSubmit = true
        )
        sync.stubWorks(allowedByServer)
        coEvery { sync.submissions(12) } returns Result.success(emptyList())
        val expectedPayload = SubmissionDto(workId = 12, studentId = student.id, response = "Mi respuesta")
        coEvery { sync.submit(expectedPayload) } returnsMany listOf(
            Result.failure(IOException("Sin red")), Result.success(delivery)
        )
        val vm = viewModel(sync)
        signInAs(student)
        vm.openWork()

        vm.onEvent(MpazEvent.SubmitRemoteWork(12, " "))
        vm.state.value.remoteSubmissionError shouldBe "La respuesta no puede quedar vacía"
        val send = MpazEvent.SubmitRemoteWork(12, " Mi respuesta ")
        vm.onEvent(send)
        vm.state.value.remoteSubmissionsLoaded shouldBe true
        vm.state.value.remoteSubmittedVersion shouldBe 0
        vm.state.value.remoteSubmissionError shouldBe "Sin red"
        vm.state.value.canSubmitRemoteWork(12) shouldBe false

        vm.onEvent(send)
        coVerify(exactly = 1) { sync.submit(expectedPayload) }
        vm.onEvent(MpazEvent.LoadRemoteSubmissions(12))
        vm.state.value.canSubmitRemoteWork(12) shouldBe true
        vm.onEvent(send)
        vm.state.value.remoteSubmittedVersion shouldBe 1
        vm.state.value.remoteSubmissions shouldBe listOf(delivery)
        vm.state.value.canSubmitRemoteWork(12) shouldBe false
        vm.onEvent(send)
        coVerify(exactly = 2) { sync.submit(expectedPayload) }
    }

    @Test
    fun doesNotSendWhenServerBlocksDeliveryOrBeforeLoadingTheDetail() = runTest {
        val sync = mockk<SyncRepository>()
        sync.stubWorks(work.copy(canSubmit = true))
        coEvery { sync.work(12) } returns Result.success(
            work.copy(submissionBlockReason = "El plazo de entrega terminó")
        )
        coEvery { sync.submissions(12) } returns Result.success(emptyList())
        val vm = viewModel(sync)
        signInAs(student)
        vm.loadRemoteWorks()

        val send = MpazEvent.SubmitRemoteWork(12, "Mi respuesta")
        vm.onEvent(send)
        vm.state.value.remoteSubmissionsLoaded shouldBe false
        vm.onEvent(MpazEvent.LoadRemoteSubmissions(12))
        vm.onEvent(send)
        vm.state.value.remoteSubmissionError shouldBe "El plazo de entrega terminó"
        coVerify(exactly = 0) { sync.submit(any()) }
    }

    @Test
    fun refreshesTheDetailIfAnotherDeviceDeliveredBeforeTheStudentSent() = runTest {
        val sync = mockk<SyncRepository>()
        val allowed = work.copy(canSubmit = true)
        val blocked = work.copy(submissionBlockReason = "Este trabajo ya fue entregado")
        sync.stubWorks(allowed)
        coEvery { sync.work(12) } returnsMany listOf(Result.success(allowed), Result.success(blocked))
        coEvery { sync.submissions(12) } returnsMany listOf(
            Result.success(emptyList()),
            Result.success(listOf(delivery))
        )
        coEvery { sync.submit(any()) } returns Result.failure(
            RemoteApiException(409, "Este trabajo ya fue entregado")
        )
        val vm = viewModel(sync)
        signInAs(student)
        vm.openWork()
        vm.state.value.canSubmitRemoteWork(12) shouldBe true

        vm.onEvent(MpazEvent.SubmitRemoteWork(12, "Mi nueva respuesta"))

        vm.state.value.remoteSubmissions shouldBe listOf(delivery)
        vm.state.value.remoteSubmissionError shouldBe blocked.submissionBlockReason
        vm.state.value.canSubmitRemoteWork(12) shouldBe false
        vm.onEvent(MpazEvent.SubmitRemoteWork(12, "Mi nueva respuesta"))
        coVerify(exactly = 1) { sync.submit(any()) }
    }

    @Test
    fun cachedListDoesNotAuthorizeSendingAndClosingClearsTheFreshDecision() = runTest {
        val sync = mockk<SyncRepository>()
        val allowed = work.copy(canSubmit = true)
        coEvery { sync.refresh() } returns SyncResult(listOf(allowed), offline = true, error = "Sin red")
        coEvery { sync.work(12) } returnsMany listOf(
            Result.failure(IOException("Sin red")), Result.success(allowed)
        )
        coEvery { sync.submissions(12) } returns Result.success(emptyList())
        val vm = viewModel(sync)
        signInAs(student)
        vm.openWork()
        vm.state.value.canSubmitRemoteWork(12) shouldBe false

        vm.onEvent(MpazEvent.LoadRemoteSubmissions(12))
        vm.state.value.canSubmitRemoteWork(12) shouldBe true
        vm.onEvent(MpazEvent.CloseRemoteSubmissions(12))
        vm.state.value.canSubmitRemoteWork(12) shouldBe false
        vm.onEvent(MpazEvent.SubmitRemoteWork(12, "Respuesta"))
        coVerify(exactly = 0) { sync.submit(any()) }
    }

    @Test
    fun teacherCanPublishWithAValidGradeAndCannotModifyPublishedReview() = runTest {
        val sync = mockk<SyncRepository>()
        sync.stubWorks(work)
        coEvery { sync.submissions(12) } returns Result.success(listOf(delivery))
        val expected = delivery.copy(gradeTenths = 65, feedback = "Bien", published = true)
        coEvery { sync.review(9, expected) } returns Result.success(expected)
        val vm = viewModel(sync)
        signInAs(teacher)
        vm.openWork()

        val review = MpazEvent.ReviewRemoteSubmission(delivery, "6,5", "Bien", publish = true)
        vm.onEvent(review.copy(grade = "7,1"))
        vm.state.value.remoteReviewedVersion shouldBe 0
        vm.onEvent(review)
        vm.state.value.remoteReviewedVersion shouldBe 1
        vm.state.value.remoteSubmissions shouldBe listOf(expected)
        vm.onEvent(review)
        vm.state.value.remoteSubmissionError shouldBe "La evaluación ya está publicada"
        coVerify(exactly = 1) { sync.review(9, expected) }
    }

    @Test
    fun separatesPhotoErrorAndAllowsTheAssignedTeacherToRetry() = runTest {
        val sync = mockk<SyncRepository>()
        coEvery { sync.uploadPhoto(student.id, any()) } returnsMany listOf(
            Result.failure(IOException("Sin red")),
            Result.success(PhotoResponseDto(5, student.id, "avatar.jpg", "2026-11-27"))
        )
        val vm = viewModel(sync)
        signInAs(teacher)

        vm.onEvent(MpazEvent.UploadPhoto(99, "/tmp/avatar.jpg"))
        vm.state.value.photoError shouldBe "Solo el docente asignado al estudiante puede subir su imagen"
        val photo = MpazEvent.UploadPhoto(student.id, "/tmp/avatar.jpg")
        vm.onEvent(photo)
        vm.state.value.photoError shouldBe "Sin red"
        vm.state.value.remoteError shouldBe null
        vm.state.value.uploadingPhoto shouldBe false

        vm.onEvent(photo)
        vm.state.value.photoError shouldBe null
        vm.state.value.photoUploadedVersion shouldBe 1
    }
}
