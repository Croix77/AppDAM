package cl.duoc.m.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import cl.duoc.m.viewmodel.MpazEvent
import cl.duoc.m.viewmodel.MpazViewModel
import cl.duoc.m.repository.MediaFiles
import cl.duoc.m.ui.components.*
import cl.duoc.m.viewmodel.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun Avatar(path: String, name: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 112.dp) {
    val bitmap by produceState<android.graphics.Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { if (path.isBlank()) null else MediaFiles.decode(path) }
    }
    if (bitmap != null) {
        Image(
            bitmap!!.asImageBitmap(),
            "Imagen de $name",
            modifier.size(size).clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(modifier.size(size), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text(
                    name.removePrefix("Estudiante ").take(2).uppercase(),
                    style = if (size < 80.dp) MaterialTheme.typography.labelLarge else MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}

@Composable
fun PhotoScreen(s: SchoolUiState, vm: SchoolViewModel, mpaz: MpazViewModel) {
    val student = s.student ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraPath by rememberSaveable(student.id) { mutableStateOf("") }
    var pending by rememberSaveable(student.id) { mutableStateOf("") }
    var savedPhoto by rememberSaveable(student.id) { mutableStateOf(student.photo) }
    LaunchedEffect(student.photo) {
        if (savedPhoto != student.photo) {
            pending = ""
            savedPhoto = student.photo
        }
    }
    var error by rememberSaveable(student.id) { mutableStateOf<String?>(null) }
    var cameraDenied by rememberSaveable(student.id) { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    val mpazState by mpaz.state.collectAsState()

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            pending = cameraPath
            error = null
            mpaz.onEvent(MpazEvent.ClearPhotoError)
        } else {
            File(cameraPath).delete()
            error = "Captura cancelada. La imagen guardada no cambió."
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            importing = true
            try {
                pending = withContext(Dispatchers.IO) { MediaFiles.candidate(context, uri) }
                error = null
                mpaz.onEvent(MpazEvent.ClearPhotoError)
            } catch (e: Exception) {
                error = e.message ?: "No pudimos cargar la imagen"
            } finally {
                importing = false
            }
        }
    }

    val openCamera: () -> Unit = {
        try {
            val directory = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File.createTempFile("capture_", ".jpg", directory)
            cameraPath = file.path
            camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.files", file))
        } catch (_: Exception) {
            error = "No pudimos abrir la cámara. Puedes usar la galería."
        }
    }
    val openGallery: () -> Unit = {
        runCatching { gallery.launch("image/*") }
            .onFailure { error = "No hay una aplicación de galería disponible" }
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        mpaz.onEvent(MpazEvent.PermissionResult("cámara", granted))
        cameraDenied = !granted
        if (granted) {
            error = null
            openCamera()
        } else {
            error = "Permiso de cámara rechazado."
        }
    }
    val requestCamera: () -> Unit = {
        mpaz.onEvent(MpazEvent.RequestPermission("cámara"))
        cameraPermission.launch(Manifest.permission.CAMERA)
    }
    val ready = !s.busy && !importing && !mpazState.uploadingPhoto

    Page("Imagen del estudiante", student.name) {
        Panel(if (pending.isBlank()) "Imagen actual" else "Vista previa sin guardar") {
            Avatar(pending.ifBlank { student.photo }, student.name)
        }
        error?.let { Notice(it, true) }
        if (cameraDenied) {
            OutlinedButton(onClick = requestCamera, enabled = ready) { Text("Reintentar permiso de cámara") }
        }
        Action("Elegir desde galería", ready, openGallery)
        Action("Tomar foto", ready) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                cameraDenied = false
                openCamera()
            } else {
                requestCamera()
            }
        }
        if (pending.isNotBlank()) {
            Action("Guardar esta imagen", ready) { vm.savePhoto(student.id, pending) }
            mpazState.photoError?.let { Notice(it, true) }
            Action(
                if (mpazState.photoError == null) "Subir foto al microservicio" else "Reintentar subida",
                ready
            ) { mpaz.onEvent(MpazEvent.UploadPhoto(student.id, pending)) }
            if (mpazState.uploadingPhoto) CircularProgressIndicator()
            OutlinedButton(
                onClick = {
                    pending = ""
                    mpaz.onEvent(MpazEvent.ClearPhotoError)
                },
                enabled = ready
            ) { Text("Cancelar vista previa") }
        }
        if (student.photo.isNotBlank()) {
            OutlinedButton(onClick = { pending = ""; vm.removePhoto(student.id) }, enabled = ready) {
                Text("Volver al avatar predeterminado")
            }
        }
        if (importing) CircularProgressIndicator()
    }
}
