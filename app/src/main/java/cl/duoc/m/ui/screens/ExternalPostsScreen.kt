package cl.duoc.m.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.m.viewmodel.MpazEvent
import cl.duoc.m.viewmodel.MpazUiState
import cl.duoc.m.ui.components.Notice
import cl.duoc.m.ui.components.Page
import cl.duoc.m.ui.components.Panel

@Composable
fun ExternalPostsScreen(
    state: MpazUiState,
    onEvent: (MpazEvent) -> Unit
) {
    var detailId by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { onEvent(MpazEvent.LoadExternalPosts) }
    LaunchedEffect(detailId) { detailId?.let { onEvent(MpazEvent.LoadExternalPost(it)) } }

    Page("Recursos externos", "Publicaciones de demostración de JSONPlaceholder") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { onEvent(MpazEvent.LoadExternalPosts) }, enabled = !state.externalLoading) {
                Text("Actualizar desde JSONPlaceholder")
            }
        }
        if (state.externalLoading) CircularProgressIndicator()
        state.externalError?.let { error ->
            Notice(error, true)
            Button(onClick = { onEvent(MpazEvent.LoadExternalPosts) }) { Text("Reintentar") }
        }
        if (!state.externalLoading && state.externalError == null && state.externalPosts.isEmpty()) {
            Notice("La API no devolvió publicaciones.")
        }
        state.externalPosts.take(20).forEach { post ->
            Panel("Publicación #${post.id}") {
                Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(post.body, style = MaterialTheme.typography.bodyMedium)
                Text("Usuario ${post.userId}", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { detailId = post.id }) {
                    Text("Ver detalle")
                }
            }
        }
        if (state.externalPosts.size > 20) {
            Text(
                "Mostrando 20 de ${state.externalPosts.size} publicaciones.",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    detailId?.let { id ->
        val detail = state.externalPostDetail?.takeIf { it.id == id }
        val close: () -> Unit = {
            detailId = null
            onEvent(MpazEvent.ClearExternalDetail)
        }
        AlertDialog(
            onDismissRequest = close,
            title = { Text("Publicación #$id") },
            text = {
                Column(
                    Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val detailError = state.externalDetailError
                    when {
                        detail != null -> {
                            Text(detail.title, style = MaterialTheme.typography.titleMedium)
                            Text(detail.body)
                        }
                        detailError != null && !state.externalDetailLoading -> {
                            Notice(detailError, true)
                            OutlinedButton(onClick = { onEvent(MpazEvent.LoadExternalPost(id)) }) { Text("Reintentar") }
                        }
                        else -> CircularProgressIndicator()
                    }
                }
            },
            confirmButton = { TextButton(onClick = close) { Text("Cerrar") } }
        )
    }
}
