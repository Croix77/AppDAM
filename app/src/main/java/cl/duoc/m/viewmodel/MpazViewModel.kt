package cl.duoc.m.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.m.data.remote.RetrofitInstance
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import cl.duoc.m.model.RemoteWorkRules
import cl.duoc.m.model.Role
import cl.duoc.m.model.User
import cl.duoc.m.model.WorkRules
import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.RemoteWorkCache
import cl.duoc.m.repository.RemoteApiException
import cl.duoc.m.repository.RemoteWorkRepository
import cl.duoc.m.repository.SchoolSession
import cl.duoc.m.repository.SyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MpazViewModel internal constructor(
    private val syncForAccount: (Long, String) -> SyncRepository,
    private val externalRepository: ExternalApiRepository,
    private val session: SchoolSession
) : ViewModel() {

    private class CloudSession(val user: User, val repository: SyncRepository, val job: Job)

    private val _state = MutableStateFlow(MpazUiState())
    val state = _state.asStateFlow()

    private var activeIdentity: SchoolSession.Identity? = null
    private var cloud: CloudSession? = null
    private var managedStudentIds: Set<Long> = emptySet()
    private var submissionLoad: Job? = null
    private var externalDetailLoad: Job? = null

    init {
        viewModelScope.launch { session.account.collect(::applySession) }
    }

    private fun applySession(account: SchoolSession.Account?) {
        val user = account?.user
        if (activeIdentity !== account?.identity) {
            clearCloudState()
            activeIdentity = account?.identity
            val authorization = account?.identity?.authorization
            if (user != null && authorization != null) {
                cloud = CloudSession(
                    user,
                    syncForAccount(user.id, authorization),
                    SupervisorJob(viewModelScope.coroutineContext[Job])
                )
            }
        }
        if (account != null && user?.role == Role.DOCENTE) {
            val assignedStudents = account.students.filter { it.teacherId == user.id && it.role == Role.ESTUDIANTE }
            managedStudentIds = assignedStudents.map { it.id }.toSet()
            _state.update { state ->
                state.copy(remoteCourses = assignedStudents.map { it.course }.distinct().sorted())
            }
        }
    }

    private fun clearCloudState() {
        cloud?.job?.cancel()
        cloud = null
        submissionLoad = null
        managedStudentIds = emptySet()
        externalDetailLoad?.cancel()
        _state.update {
            MpazUiState(
                externalPosts = it.externalPosts,
                externalLoading = it.externalLoading,
                externalError = it.externalError
            )
        }
    }

    fun onEvent(event: MpazEvent) {
        applySession(session.account.value)
        when (event) {
            MpazEvent.LoadExternalPosts -> loadExternalPosts()
            is MpazEvent.LoadExternalPost -> loadExternalPost(event.id)
            MpazEvent.ClearExternalDetail -> clearExternalDetail()
            MpazEvent.LoadRemoteWorks -> loadRemoteWorks()
            is MpazEvent.CreateRemoteWork -> createRemoteWork(event)
            is MpazEvent.UpdateRemoteWork -> updateRemoteWork(event)
            is MpazEvent.DeleteRemoteWork -> deleteRemoteWork(event.id)
            is MpazEvent.LoadRemoteSubmissions -> loadRemoteSubmissions(event.workId)
            is MpazEvent.CloseRemoteSubmissions -> closeRemoteSubmissions(event.workId)
            is MpazEvent.SubmitRemoteWork -> submitRemoteWork(event)
            is MpazEvent.ReviewRemoteSubmission -> reviewRemoteSubmission(event)
            is MpazEvent.RequestPermission -> requestPermission(event.permission)
            is MpazEvent.PermissionResult -> permissionResult(event.permission, event.granted)
            is MpazEvent.UploadPhoto -> uploadPhoto(event.studentId, event.path)
            MpazEvent.ClearPhotoError -> _state.update { it.copy(photoError = null) }
            MpazEvent.ClearMessage -> clearMessage()
            MpazEvent.ClearPermissionMessage -> clearPermissionMessage()
        }
    }

    fun loadExternalPosts() {
        if (_state.value.externalLoading) return
        _state.update { it.copy(externalLoading = true, externalError = null) }
        viewModelScope.launch {
            try {
                val posts = externalRepository.posts()
                _state.update { it.copy(externalPosts = posts, externalLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        externalLoading = false,
                        externalError = error.message ?: "No pudimos cargar la API externa"
                    )
                }
            }
        }
    }

    fun loadExternalPost(id: Int) {
        clearExternalDetail()
        _state.update { it.copy(externalDetailLoading = true) }
        externalDetailLoad = viewModelScope.launch {
            try {
                val post = externalRepository.post(id)
                _state.update { it.copy(externalPostDetail = post, externalDetailLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        externalDetailLoading = false,
                        externalDetailError = error.message ?: "No pudimos cargar el detalle de la API externa"
                    )
                }
            }
        }
    }

    private fun clearExternalDetail() {
        externalDetailLoad?.cancel()
        _state.update {
            it.copy(externalPostDetail = null, externalDetailLoading = false, externalDetailError = null)
        }
    }

    fun loadRemoteWorks() {
        val active = cloud ?: run {
            workError("Inicia sesión como docente o estudiante para consultar los trabajos en la nube")
            return
        }
        if (_state.value.remoteLoading || _state.value.busy) return
        _state.update { it.copy(remoteLoading = true, remoteError = null) }
        viewModelScope.launch(active.job) {
            try {
                val result = active.repository.refresh()
                val visibleWorks = result.works.filter { work ->
                    when (active.user.role) {
                        Role.DOCENTE -> work.teacherId == active.user.id
                        Role.ESTUDIANTE -> work.course.normalizedCourse() == active.user.course.normalizedCourse()
                        Role.UTP -> false
                    }
                }
                _state.update {
                    it.copy(
                        remoteWorks = visibleWorks,
                        remoteLoading = false,
                        remoteOffline = result.offline,
                        remoteError = result.error
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        remoteWorks = emptyList(),
                        remoteLoading = false,
                        remoteOffline = false,
                        remoteError = error.message ?: "No pudimos cargar los trabajos"
                    )
                }
            }
        }
    }

    private fun createRemoteWork(event: MpazEvent.CreateRemoteWork) {
        val active = teacherSession() ?: return
        val errors = RemoteWorkRules.validation(event.title, event.instructions, event.dueDate, event.etiqueta)
        val error = errors.values.firstOrNull() ?: when {
            event.subject !in RemoteWorkRules.subjects -> "Selecciona una asignatura"
            event.course !in _state.value.remoteCourses -> "Selecciona uno de tus cursos"
            else -> null
        }
        if (error != null) {
            workError(error)
            return
        }
        val work = RemoteWorkDto(
            teacherId = active.user.id,
            course = event.course,
            subject = event.subject,
            title = event.title.trim(),
            instructions = event.instructions.trim(),
            dueDate = event.dueDate,
            etiqueta = event.etiqueta.trim()
        )
        mutateRemote(active, "No pudimos crear el trabajo remoto", request = { create(work) }) { state, created ->
            state.copy(
                remoteWorks = (state.remoteWorks.filterNot { it.id == created.id } + created)
                    .sortedWith(compareBy({ it.dueDate }, { it.id })),
                remoteCreatedVersion = state.remoteCreatedVersion + 1,
                message = "Trabajo remoto creado"
            )
        }
    }

    private fun updateRemoteWork(event: MpazEvent.UpdateRemoteWork) {
        val active = teacherSession() ?: return
        val id = event.work.id ?: run {
            workError("El trabajo todavía no tiene id remoto")
            return
        }
        val work = ownedWork(active, id) ?: return
        val error = RemoteWorkRules.labelError(event.etiqueta)
        if (error != null) {
            workError(error)
            return
        }
        mutateRemote(
            active,
            "No pudimos actualizar la etiqueta",
            request = { update(id, work.copy(etiqueta = event.etiqueta.trim())) }
        ) { state, updated ->
            state.copy(
                remoteWorks = state.remoteWorks.map { if (it.id == id) updated else it },
                remoteEditedVersion = state.remoteEditedVersion + 1,
                message = "Etiqueta actualizada"
            )
        }
    }

    private fun deleteRemoteWork(id: Long) {
        val active = teacherSession() ?: return
        ownedWork(active, id) ?: return
        mutateRemote(active, "No pudimos eliminar el trabajo remoto", request = { delete(id) }) { state, _ ->
            state.copy(
                remoteWorks = state.remoteWorks.filterNot { it.id == id },
                message = "Trabajo remoto eliminado"
            )
        }
    }

    private fun loadRemoteSubmissions(workId: Long, previousError: String? = null) {
        val active = cloud ?: return
        val state = _state.value
        if (state.busy || (state.remoteSubmissionsLoading && state.remoteSubmissionWorkId == workId)) return
        submissionLoad?.cancel()
        val knownWork = state.remoteWorks.any { it.id == workId }
        _state.update {
            it.copy(
                remoteSubmissionWorkId = workId,
                remoteSubmissionWork = null,
                remoteSubmissions = if (it.remoteSubmissionWorkId == workId) it.remoteSubmissions else emptyList(),
                remoteSubmissionsLoaded = it.remoteSubmissionWorkId == workId && it.remoteSubmissionsLoaded,
                remoteSubmissionsLoading = knownWork,
                remoteSubmissionError = if (knownWork) previousError else "El trabajo remoto ya no está disponible"
            )
        }
        if (!knownWork) return
        submissionLoad = viewModelScope.launch(active.job) {
            val result = active.repository.work(workId).fold(
                onSuccess = { detail -> active.repository.submissions(workId).map { detail to it } },
                onFailure = { Result.failure(it) }
            )
            result.onSuccess { (detail, submissions) ->
                val visible = if (active.user.role == Role.ESTUDIANTE) {
                    submissions.filter { it.studentId == active.user.id }.map {
                        if (it.published) it else it.copy(gradeTenths = null, feedback = "")
                    }
                } else {
                    submissions
                }
                _state.update {
                    it.copy(
                        remoteSubmissionWork = detail,
                        remoteSubmissions = visible,
                        remoteSubmissionsLoaded = true,
                        remoteSubmissionsLoading = false,
                        remoteOffline = false
                    )
                }
            }.onFailure { error ->
                val accessLost = error is RemoteApiException && error.status in setOf(401, 403, 404)
                _state.update {
                    it.copy(
                        remoteSubmissions = if (accessLost) emptyList() else it.remoteSubmissions,
                        remoteSubmissionsLoaded = !accessLost && it.remoteSubmissionsLoaded,
                        remoteSubmissionsLoading = false,
                        remoteSubmissionError = error.message ?: previousError ?: "No pudimos cargar las entregas"
                    )
                }
            }
        }
    }

    private fun closeRemoteSubmissions(workId: Long) {
        if (_state.value.remoteSubmissionWorkId != workId) return
        submissionLoad?.cancel()
        submissionLoad = null
        _state.update {
            it.copy(
                remoteSubmissionWorkId = null,
                remoteSubmissionWork = null,
                remoteSubmissions = emptyList(),
                remoteSubmissionsLoading = false,
                remoteSubmissionsLoaded = false,
                remoteSubmissionError = null
            )
        }
    }

    private fun submitRemoteWork(event: MpazEvent.SubmitRemoteWork) {
        val active = cloud?.takeIf { it.user.role == Role.ESTUDIANTE } ?: return
        val state = _state.value
        if (!state.canSubmitRemoteWork(event.workId)) {
            state.remoteSubmissionWork?.takeIf { it.id == event.workId }
                ?.submissionBlockReason?.let(::submissionError)
            return
        }
        val error = WorkRules.response(event.response)
        if (error != null) {
            submissionError(error)
            return
        }
        val submission = SubmissionDto(
            workId = event.workId,
            studentId = active.user.id,
            response = event.response.trim()
        )
        mutateRemote(
            active,
            "No pudimos enviar la respuesta",
            workId = event.workId,
            request = { submit(submission) },
            onFailure = { failure ->
                _state.update { it.copy(remoteSubmissionWork = null) }
                if (failure is RemoteApiException && failure.status == 409) {
                    loadRemoteSubmissions(event.workId, previousError = failure.message)
                }
            }
        ) { current, submitted ->
            current.copy(
                remoteSubmissionWork = current.remoteSubmissionWork?.copy(canSubmit = false),
                remoteSubmissions = listOf(submitted.copy(gradeTenths = null, feedback = "")),
                remoteSubmittedVersion = current.remoteSubmittedVersion + 1,
                message = "Respuesta entregada"
            )
        }
    }

    private fun reviewRemoteSubmission(event: MpazEvent.ReviewRemoteSubmission) {
        val active = teacherSession() ?: return
        val workId = event.submission.workId
        if (ownedWork(active, workId) == null || !loadedSubmissionsFor(workId)) return
        val id = event.submission.id ?: return
        val current = _state.value.remoteSubmissions.firstOrNull { it.id == id } ?: return
        val error = if (current.published) "La evaluación ya está publicada"
            else WorkRules.review(event.grade, event.feedback, event.publish).values.firstOrNull()
        if (error != null) {
            submissionError(error)
            return
        }
        val review = current.copy(
            gradeTenths = WorkRules.gradeTenths(event.grade),
            feedback = event.feedback.trim(),
            published = event.publish
        )
        mutateRemote(
            active,
            "No pudimos guardar la evaluación",
            workId = workId,
            request = { review(id, review) }
        ) { state, reviewed ->
            state.copy(
                remoteSubmissions = state.remoteSubmissions.map { if (it.id == id) reviewed else it },
                remoteReviewedVersion = state.remoteReviewedVersion + 1,
                message = if (reviewed.published) "Evaluación publicada" else "Corrección guardada"
            )
        }
    }

    private fun loadedSubmissionsFor(workId: Long?): Boolean {
        val state = _state.value
        return workId != null && state.remoteSubmissionWorkId == workId &&
            state.remoteSubmissionWork?.id == workId && state.remoteSubmissionsLoaded &&
            !state.remoteSubmissionsLoading
    }

    private fun teacherSession(): CloudSession? {
        val active = cloud?.takeIf { it.user.role == Role.DOCENTE }
        if (active == null) workError("Solo el docente puede gestionar los trabajos en la nube")
        return active
    }

    private fun ownedWork(active: CloudSession, id: Long): RemoteWorkDto? {
        val work = _state.value.remoteWorks.firstOrNull { it.id == id && it.teacherId == active.user.id }
        if (work == null) workError("Este trabajo no está asignado a tu cuenta")
        return work
    }

    private fun <T> mutateRemote(
        active: CloudSession,
        fallbackError: String,
        workId: Long? = null,
        request: suspend SyncRepository.() -> Result<T>,
        onFailure: (Throwable) -> Unit = {},
        complete: (MpazUiState, T) -> MpazUiState
    ) {
        if (_state.value.busy || _state.value.remoteLoading) return
        _state.update {
            if (workId == null) it.copy(busy = true, remoteError = null, message = null)
            else it.copy(busy = true, remoteSubmissionError = null, message = null)
        }
        viewModelScope.launch(active.job) {
            active.repository.request().onSuccess { response ->
                _state.update {
                    val next = it.copy(busy = false, remoteOffline = false)
                    if (workId == null || it.remoteSubmissionWorkId == workId) complete(next, response) else next
                }
            }.onFailure { error ->
                val message = error.message ?: fallbackError
                _state.update {
                    if (workId == null) it.copy(busy = false, remoteError = message)
                    else if (it.remoteSubmissionWorkId == workId) it.copy(busy = false, remoteSubmissionError = message)
                    else it.copy(busy = false)
                }
                if (workId == null || _state.value.remoteSubmissionWorkId == workId) onFailure(error)
            }
        }
    }

    private fun workError(message: String) = _state.update { it.copy(remoteError = message) }

    private fun submissionError(message: String) = _state.update { it.copy(remoteSubmissionError = message) }

    private fun String.normalizedCourse(): String = replace("2°", "2.º").trim()

    private fun requestPermission(permission: String) {
        _state.update { it.copy(pendingPermission = permission, permissionMessage = null) }
    }

    private fun permissionResult(permission: String, granted: Boolean) {
        _state.update {
            it.copy(
                pendingPermission = null,
                permissionMessage = if (granted) {
                    "Permiso concedido: $permission"
                } else {
                    "Permiso rechazado: $permission. Puedes volver a intentarlo."
                }
            )
        }
    }

    private fun uploadPhoto(studentId: Long, path: String) {
        if (_state.value.uploadingPhoto) return
        val active = cloud?.takeIf { it.user.role == Role.DOCENTE && studentId in managedStudentIds } ?: run {
            _state.update { it.copy(photoError = "Solo el docente asignado al estudiante puede subir su imagen") }
            return
        }
        _state.update { it.copy(uploadingPhoto = true, photoError = null, message = null) }
        viewModelScope.launch(active.job) {
            active.repository.uploadPhoto(studentId, path)
                .onSuccess { photo ->
                    _state.update {
                        it.copy(
                            uploadingPhoto = false,
                            photoUploadedVersion = it.photoUploadedVersion + 1,
                            message = "Foto subida: ${photo.fileName}"
                        )
                    }
                }.onFailure { error ->
                    _state.update {
                        it.copy(
                            uploadingPhoto = false,
                            photoError = error.message ?: "No pudimos subir la foto al microservicio"
                        )
                    }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun clearPermissionMessage() = _state.update { it.copy(permissionMessage = null) }

    companion object {
        internal fun factory(context: Context, session: SchoolSession): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass == MpazViewModel::class.java)
                    return MpazViewModel(
                        syncForAccount = { accountId, authorization ->
                            SyncRepository(
                                RemoteWorkRepository(RetrofitInstance.mpazApi(authorization)),
                                RemoteWorkCache(appContext, accountId)
                            )
                        },
                        externalRepository = ExternalApiRepository(RetrofitInstance.externalApi),
                        session = session
                    ) as T
                }
            }
        }
    }
}
