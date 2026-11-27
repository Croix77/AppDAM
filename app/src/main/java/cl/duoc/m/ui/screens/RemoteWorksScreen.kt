package cl.duoc.m.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import cl.duoc.m.model.RemoteWorkRules
import cl.duoc.m.model.Role
import cl.duoc.m.model.User
import cl.duoc.m.model.WorkRules
import cl.duoc.m.viewmodel.MpazEvent
import cl.duoc.m.viewmodel.MpazUiState
import cl.duoc.m.ui.components.Action
import cl.duoc.m.ui.components.Field
import cl.duoc.m.ui.components.Notice
import cl.duoc.m.ui.components.Page
import cl.duoc.m.ui.components.Panel
import java.time.LocalDate

@Composable
fun RemoteWorksScreen(
    state: MpazUiState,
    actor: User,
    preferredCourse: String,
    onEvent: (MpazEvent) -> Unit,
    onOpen: (Long) -> Unit
) {
    val teacher = actor.role == Role.DOCENTE
    val available = !state.remoteLoading && !state.busy
    val canWrite = available && !state.remoteOffline
    var editingId by rememberSaveable(actor.id) { mutableStateOf<Long?>(null) }
    var editEtiqueta by rememberSaveable(actor.id) { mutableStateOf("") }
    var editSubmitted by rememberSaveable(actor.id) { mutableStateOf(false) }
    var deleteId by rememberSaveable(actor.id) { mutableStateOf<Long?>(null) }
    var seenEdit by rememberSaveable(actor.id) { mutableIntStateOf(state.remoteEditedVersion) }
    val focus = LocalFocusManager.current

    LaunchedEffect(actor.id) { onEvent(MpazEvent.LoadRemoteWorks) }
    LaunchedEffect(state.remoteEditedVersion) {
        if (seenEdit != state.remoteEditedVersion) {
            editingId = null
            editSubmitted = false
            seenEdit = state.remoteEditedVersion
        }
    }

    Page("Trabajos en la nube", if (teacher) "Mis cursos" else actor.course) {
        OutlinedButton(
            onClick = { onEvent(MpazEvent.LoadRemoteWorks) },
            enabled = available
        ) { Text("Actualizar desde servidor") }
        if (state.remoteLoading || state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.remoteOffline) {
            Notice("Mostrando la última copia local. Conéctate al servidor para guardar cambios.")
        }
        state.remoteError?.let { Notice(it, true) }

        if (teacher) {
            RemoteWorkEditor(state, actor.id, preferredCourse, canWrite, onEvent)
        }
        if (!state.remoteLoading && !state.remoteOffline && state.remoteError == null && state.remoteWorks.isEmpty()) {
            Notice(if (teacher) "Todavía no tienes trabajos en la nube." else "Todavía no tienes trabajos asignados en la nube.")
        }

        state.remoteWorks.forEach { work ->
            val id = work.id ?: return@forEach
            Panel(work.title, Modifier.testTag("remote-work-${work.title}")) {
                Text("${work.subject} · ${work.course}", style = MaterialTheme.typography.labelLarge)
                Text("Entrega hasta ${work.dueDate}")
                if (work.etiqueta.isNotBlank()) Text("Etiqueta: ${work.etiqueta}")
                Action(if (teacher) "Ver entregas" else "Abrir trabajo remoto", available) { onOpen(id) }
                if (teacher && work.teacherId == actor.id) {
                    if (editingId == id) {
                        val error = if (editSubmitted) RemoteWorkRules.labelError(editEtiqueta) else null
                        Field("Nueva etiqueta", editEtiqueta, { editEtiqueta = it }, error, enabled = canWrite)
                        state.remoteError?.let { Notice(it, true) }
                        Action("Guardar etiqueta", canWrite) {
                            editSubmitted = true
                            if (RemoteWorkRules.labelError(editEtiqueta) == null) {
                                focus.clearFocus()
                                onEvent(MpazEvent.UpdateRemoteWork(work, editEtiqueta))
                            }
                        }
                        OutlinedButton(onClick = { editingId = null }, enabled = available) { Text("Cancelar edición") }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    editingId = id
                                    editEtiqueta = work.etiqueta
                                    editSubmitted = false
                                },
                                enabled = canWrite
                            ) { Text("Editar etiqueta") }
                            OutlinedButton(onClick = { deleteId = id }, enabled = canWrite) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }

    val deleting = state.remoteWorks.firstOrNull { deleteId != null && it.id == deleteId }
    if (teacher && deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("¿Eliminar trabajo de la nube?") },
            text = { Text("Se eliminará «${deleting.title}» si todavía no tiene entregas.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting.id?.let { onEvent(MpazEvent.DeleteRemoteWork(it)) }
                        deleteId = null
                    },
                    enabled = canWrite
                ) { Text("Confirmar eliminación") }
            },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun RemoteWorkEditor(
    state: MpazUiState,
    teacherId: Long,
    preferredCourse: String,
    enabled: Boolean,
    onEvent: (MpazEvent) -> Unit
) {
    val courses = state.remoteCourses
    var chosenCourse by rememberSaveable(teacherId) { mutableStateOf(preferredCourse) }
    val course = chosenCourse.takeIf { it in courses } ?: courses.firstOrNull().orEmpty()
    var title by rememberSaveable(teacherId) { mutableStateOf("") }
    var instructions by rememberSaveable(teacherId) { mutableStateOf("") }
    var dueDate by rememberSaveable(teacherId) { mutableStateOf(defaultDueDate()) }
    var subject by rememberSaveable(teacherId) { mutableStateOf(RemoteWorkRules.subjects.first()) }
    var etiqueta by rememberSaveable(teacherId) { mutableStateOf("") }
    var submitted by rememberSaveable(teacherId) { mutableStateOf(false) }
    var waitingForSave by rememberSaveable(teacherId) { mutableStateOf(false) }
    var seenCreate by rememberSaveable(teacherId) { mutableIntStateOf(state.remoteCreatedVersion) }
    val focus = LocalFocusManager.current
    val errors = if (submitted) RemoteWorkRules.validation(title, instructions, dueDate, etiqueta) else emptyMap()

    LaunchedEffect(state.remoteCreatedVersion) {
        if (seenCreate != state.remoteCreatedVersion) {
            title = ""
            instructions = ""
            etiqueta = ""
            dueDate = defaultDueDate()
            submitted = false
            waitingForSave = false
            seenCreate = state.remoteCreatedVersion
        }
    }

    if (courses.isEmpty()) {
        Notice("No tienes cursos asignados para crear trabajos en la nube.")
        return
    }
    Panel("Crear trabajo remoto", Modifier.testTag("remote-create")) {
        Text("Curso", style = MaterialTheme.typography.labelLarge)
        courses.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    FilterChip(
                        selected = course == option,
                        onClick = { chosenCourse = option },
                        label = { Text(option) },
                        modifier = Modifier.weight(1f),
                        enabled = enabled
                    )
                }
            }
        }
        Text("Asignatura", style = MaterialTheme.typography.labelLarge)
        RemoteWorkRules.subjects.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    FilterChip(
                        selected = subject == option,
                        onClick = { subject = option },
                        label = { Text(option) },
                        modifier = Modifier.weight(1f),
                        enabled = enabled
                    )
                }
            }
        }
        Field("Título", title, { title = it }, errors["title"], enabled = enabled)
        OutlinedTextField(
            value = instructions,
            onValueChange = { instructions = it },
            label = { Text("Instrucciones") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 8,
            enabled = enabled,
            isError = errors["instructions"] != null,
            supportingText = errors["instructions"]?.let { error -> { Text(error) } }
        )
        Field("Fecha de entrega (AAAA-MM-DD)", dueDate, { dueDate = it }, errors["dueDate"], enabled = enabled)
        Field("Etiqueta (opcional)", etiqueta, { etiqueta = it }, errors["etiqueta"], enabled = enabled)
        if (waitingForSave) state.remoteError?.let { Notice(it, true) }
        Action("Crear en microservicio", enabled) {
            submitted = true
            if (RemoteWorkRules.validation(title, instructions, dueDate, etiqueta).isEmpty()) {
                waitingForSave = true
                focus.clearFocus()
                onEvent(MpazEvent.CreateRemoteWork(title, subject, course, instructions, dueDate, etiqueta))
            }
        }
    }
}

private fun defaultDueDate(): String = LocalDate.now().plusDays(7).toString()

@Composable
fun RemoteWorkDetailScreen(
    work: RemoteWorkDto,
    state: MpazUiState,
    actor: User,
    students: List<User>,
    onEvent: (MpazEvent) -> Unit
) {
    val workId = work.id ?: return
    val teacher = actor.role == Role.DOCENTE
    val sameWork = state.remoteSubmissionWorkId == workId
    val loaded = sameWork && state.remoteSubmissionsLoaded
    val loading = !sameWork || state.remoteSubmissionsLoading
    val submissions = if (loaded) state.remoteSubmissions else emptyList()
    val refreshed = state.remoteSubmissionWork?.takeIf { it.id == workId }
    val currentWork = refreshed ?: work
    val blockReason = refreshed?.submissionBlockReason?.takeUnless { it == state.remoteSubmissionError }

    DisposableEffect(workId) {
        onEvent(MpazEvent.LoadRemoteSubmissions(workId))
        onDispose { onEvent(MpazEvent.CloseRemoteSubmissions(workId)) }
    }

    Page(if (teacher) "Entregas del trabajo remoto" else "Mi trabajo en la nube", currentWork.course) {
        Panel(currentWork.title) {
            Text(currentWork.subject, style = MaterialTheme.typography.labelLarge)
            Text(currentWork.instructions, style = MaterialTheme.typography.bodyLarge)
            Text("Entrega hasta ${currentWork.dueDate}")
        }
        OutlinedButton(
            onClick = { onEvent(MpazEvent.LoadRemoteSubmissions(workId)) },
            enabled = !state.remoteSubmissionsLoading && !state.busy
        ) { Text("Actualizar entregas") }
        if (loading || state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (sameWork) state.remoteSubmissionError?.let { Notice(it, true) }

        if (loaded && teacher && work.teacherId == actor.id) {
            RemoteTeacherSubmissions(currentWork, students, submissions, state.busy || loading || refreshed == null, onEvent)
        } else if (loaded && actor.role == Role.ESTUDIANTE) {
            RemoteStudentSubmission(
                workId = workId,
                submission = submissions.firstOrNull { it.studentId == actor.id },
                canSubmit = state.canSubmitRemoteWork(workId),
                blockReason = blockReason,
                onEvent = onEvent
            )
        }
    }
}

@Composable
private fun RemoteStudentSubmission(
    workId: Long,
    submission: SubmissionDto?,
    canSubmit: Boolean,
    blockReason: String?,
    onEvent: (MpazEvent) -> Unit
) {
    var response by rememberSaveable(workId) { mutableStateOf("") }
    var submitted by rememberSaveable(workId) { mutableStateOf(false) }
    var confirm by rememberSaveable(workId) { mutableStateOf(false) }
    val error = if (submitted) WorkRules.response(response) else null
    val focus = LocalFocusManager.current

    if (submission != null) {
        WorkStatus(if (submission.published) "Revisado" else "Entregado")
        Panel("Tu respuesta") { Text(submission.response) }
        if (submission.published) RemotePublishedReview(submission)
        else Notice("Evaluación pendiente.")
        return
    }

    blockReason?.let { Notice(it, true) }
    OutlinedTextField(
        value = response,
        onValueChange = { response = it },
        label = { Text("Escribe tu respuesta") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 5,
        maxLines = 12,
        enabled = canSubmit,
        isError = error != null,
        supportingText = { Text(error ?: "${response.length}/4000 caracteres") }
    )
    Action("Entregar trabajo remoto", canSubmit) {
        submitted = true
        if (WorkRules.response(response) == null) {
            focus.clearFocus()
            confirm = true
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("¿Entregar trabajo remoto?") },
            text = { Text("La respuesta enviada no se podrá cambiar.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = false
                        onEvent(MpazEvent.SubmitRemoteWork(workId, response))
                    },
                    enabled = canSubmit
                ) { Text("Entregar") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Seguir escribiendo") } }
        )
    }
}

@Composable
private fun RemoteTeacherSubmissions(
    work: RemoteWorkDto,
    students: List<User>,
    submissions: List<SubmissionDto>,
    busy: Boolean,
    onEvent: (MpazEvent) -> Unit
) {
    var selectedId by rememberSaveable(work.id) { mutableStateOf<Long?>(null) }
    if (submissions.isEmpty()) {
        Notice("Aún no hay entregas para este trabajo.")
    }
    submissions.forEach { submission ->
        val studentName = students.firstOrNull { it.id == submission.studentId }?.name ?: "Estudiante"
        Panel(studentName, Modifier.testTag("remote-submission-${submission.studentId}")) {
            WorkStatus(if (submission.published) "Revisado" else "Entregado")
            Text(submission.response, style = MaterialTheme.typography.bodyLarge)
            if (submission.published) RemotePublishedReview(submission)
            else if (selectedId != null && selectedId == submission.id) {
                RemoteReviewForm(submission, busy, onEvent)
                OutlinedButton(onClick = { selectedId = null }, enabled = !busy) { Text("Cerrar corrección") }
            } else {
                OutlinedButton(onClick = { selectedId = submission.id }, enabled = !busy) { Text("Revisar entrega en la nube") }
            }
        }
    }
}

@Composable
private fun RemoteReviewForm(
    submission: SubmissionDto,
    busy: Boolean,
    onEvent: (MpazEvent) -> Unit
) {
    var grade by rememberSaveable(submission.id) { mutableStateOf(remoteGradeLabel(submission.gradeTenths)) }
    var feedback by rememberSaveable(submission.id) { mutableStateOf(submission.feedback) }
    var mode by rememberSaveable(submission.id) { mutableStateOf<Boolean?>(null) }
    var confirm by rememberSaveable(submission.id) { mutableStateOf(false) }
    val errors = mode?.let { WorkRules.review(grade, feedback, it) }.orEmpty()
    val focus = LocalFocusManager.current

    OutlinedTextField(
        value = grade,
        onValueChange = { grade = it },
        label = { Text("Nota (1,0 a 7,0)") },
        modifier = Modifier.fillMaxWidth(),
        enabled = !busy,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        isError = errors["grade"] != null,
        supportingText = errors["grade"]?.let { error -> { Text(error) } }
    )
    OutlinedTextField(
        value = feedback,
        onValueChange = { feedback = it },
        label = { Text("Comentario para el estudiante") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3,
        maxLines = 8,
        enabled = !busy,
        isError = errors["feedback"] != null,
        supportingText = errors["feedback"]?.let { error -> { Text(error) } }
    )
    OutlinedButton(onClick = {
        mode = false
        if (WorkRules.review(grade, feedback, false).isEmpty()) {
            focus.clearFocus()
            onEvent(MpazEvent.ReviewRemoteSubmission(submission, grade, feedback, false))
        }
    }, enabled = !busy) { Text("Guardar corrección") }
    Action("Publicar evaluación", !busy) {
        mode = true
        if (WorkRules.review(grade, feedback, true).isEmpty()) {
            focus.clearFocus()
            confirm = true
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("¿Publicar evaluación?") },
            text = { Text("El estudiante verá la nota y tu comentario. La evaluación publicada no podrá editarse.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = false
                        onEvent(MpazEvent.ReviewRemoteSubmission(submission, grade, feedback, true))
                    },
                    enabled = !busy
                ) { Text("Publicar") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Seguir revisando") } }
        )
    }
}

@Composable
private fun RemotePublishedReview(submission: SubmissionDto) {
    HorizontalDivider()
    Text("Evaluación publicada", style = MaterialTheme.typography.titleMedium)
    Text("Nota ${remoteGradeLabel(submission.gradeTenths)}", style = MaterialTheme.typography.headlineSmall)
    Text(submission.feedback)
}

private fun remoteGradeLabel(grade: Int?): String = grade?.let { "${it / 10},${it % 10}" }.orEmpty()
