package cl.duoc.m.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.m.mvvm.event.MpazEvent
import cl.duoc.m.mvvm.state.MpazUiState
import cl.duoc.m.ui.components.Notice
import cl.duoc.m.ui.components.Page
import cl.duoc.m.ui.components.Panel

@Composable
fun ExternalPostsScreen(
    state: MpazUiState,
    onEvent: (MpazEvent) -> Unit
) {
    LaunchedEffect(Unit) { onEvent(MpazEvent.LoadExternalPosts) }

    Page("Recursos externos", "Consumo de una API REST pública con Retrofit. No se mezcla con el microservicio propio.") {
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
                 OutlinedButton(onClick = { onEvent(MpazEvent.LoadExternalPost(post.id)) }) {
                     Text("Ver detalle por id")
                 }
             }
         }
         state.externalPostDetail?.let { detail ->
             Panel("Detalle del recurso #${detail.id}") {
                 Text(detail.title, style = MaterialTheme.typography.titleMedium)
                 Text(detail.body, style = MaterialTheme.typography.bodyMedium)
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
}
