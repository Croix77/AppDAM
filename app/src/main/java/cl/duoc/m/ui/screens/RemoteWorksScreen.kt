package cl.duoc.m.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.m.model.RemoteWorkRules
import cl.duoc.m.mvvm.event.MpazEvent
import cl.duoc.m.mvvm.state.MpazUiState
import cl.duoc.m.ui.components.Action
import cl.duoc.m.ui.components.Field
import cl.duoc.m.ui.components.Notice
import cl.duoc.m.ui.components.Page
import cl.duoc.m.ui.components.Panel
import java.time.LocalDate

@Composable
fun RemoteWorksScreen(
    state: MpazUiState,
    onEvent: (MpazEvent) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var instructions by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    var subject by rememberSaveable { mutableStateOf(RemoteWorkRules.subjects.first()) }
    var etiqueta by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editEtiqueta by rememberSaveable { mutableStateOf("") }
    val errors = if (submitted) RemoteWorkRules.validation(title, instructions, dueDate) else emptyMap()

    LaunchedEffect(Unit) { onEvent(MpazEvent.LoadRemoteWorks) }

    Page("Trabajos en la nube", "CRUD contra el microservicio Spring Boot. SQLite queda como respaldo local/offline.") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { onEvent(MpazEvent.LoadRemoteWorks) },
                enabled = !state.remoteLoading && !state.busy
            ) { Text("Actualizar desde servidor") }
        }
        if (state.remoteLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.remoteOffline) {
            Notice("Sin conexión. Mostrando la última copia local del microservicio.")
        }
        state.remoteError?.let { Notice(it, true) }

        Panel("Crear trabajo remoto") {
            Text("Asignatura", style = MaterialTheme.typography.labelLarge)
            RemoteWorkRules.subjects.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { option ->
                        FilterChip(
                            selected = subject == option,
                            onClick = { subject = option },
                            label = { Text(option) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Field("Título", title, { title = it }, errors["title"])
            androidx.compose.material3.OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Instrucciones") },
                minLines = 3,
                maxLines = 8,
                isError = errors["instructions"] != null,
                supportingText = errors["instructions"]?.let { error -> { Text(error) } }
            )
            Field("Fecha de entrega (AAAA-MM-DD)", dueDate, { dueDate = it }, errors["dueDate"])
            Field("Etiqueta para la defensa (opcional)", etiqueta, { etiqueta = it })
        }

        Action("Crear en microservicio", !state.busy && !state.remoteLoading) {
            submitted = true
            if (RemoteWorkRules.validation(title, instructions, dueDate).isEmpty()) {
                onEvent(
                    MpazEvent.CreateRemoteWork(
                        title = title,
                        subject = subject,
                        course = "2° Básico A",
                        instructions = instructions,
                        dueDate = dueDate,
                        etiqueta = etiqueta
                    )
                )
                title = ""
                instructions = ""
                etiqueta = ""
                submitted = false
            }
        }

        if (!state.remoteLoading && state.remoteWorks.isEmpty()) {
            Notice("Todavía no hay trabajos remotos. Crea uno o inicia el microservicio.")
        }

        state.remoteWorks.forEach { work ->
            Panel(work.title.ifBlank { "Trabajo sin título" }) {
                Text(
                    "${work.subject} · ${work.course} · entrega ${work.dueDate}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(work.instructions, style = MaterialTheme.typography.bodyMedium)
                if (work.etiqueta.isNotBlank()) {
                    Text("Etiqueta: ${work.etiqueta}", style = MaterialTheme.typography.bodyMedium)
                }
                if (editingId == work.id) {
                    Field("Nueva etiqueta", editEtiqueta, { editEtiqueta = it })
                    Action("Guardar etiqueta", !state.busy) {
                        work.id?.let { id ->
                            onEvent(MpazEvent.UpdateRemoteWork(work, editEtiqueta))
                            editingId = null
                        }
                    }
                    OutlinedButton(onClick = { editingId = null }) { Text("Cancelar edición") }
                } else {
                    OutlinedButton(onClick = {
                        editingId = work.id
                        editEtiqueta = work.etiqueta
                    }) { Text("Editar etiqueta") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ID remoto: ${work.id ?: "nuevo"}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(
                        onClick = { work.id?.let { id -> onEvent(MpazEvent.DeleteRemoteWork(id)) } },
                        enabled = !state.busy && work.id != null
                    ) { Text("Eliminar") }
                }
            }
        }

        Column {
            Text(
                "Si el servidor no está activo, la app conserva la copia local y muestra el estado offline.",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
