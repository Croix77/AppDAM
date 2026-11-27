package cl.duoc.m.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import cl.duoc.m.mvvm.event.MpazEvent
import cl.duoc.m.mvvm.viewmodel.MpazViewModel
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
    var error by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }
    val mpazState by mpaz.state.collectAsState()

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            pending = cameraPath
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
        if (granted) openCamera() else error = "Permiso de cámara rechazado."
    }
    val galleryPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val galleryPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result.values.all { it }
        mpaz.onEvent(MpazEvent.PermissionResult("fototeca", granted))
        if (granted) openGallery() else error = "Permiso de fototeca rechazado."
    }

    val retryPermission: () -> Unit = {
        val permission = mpazState.pendingPermission ?: Manifest.permission.CAMERA
        mpaz.onEvent(MpazEvent.RequestPermission(permission))
        if (permission == Manifest.permission.CAMERA || permission == "cámara") {
            cameraPermission.launch(Manifest.permission.CAMERA)
        } else {
            galleryPermission.launch(galleryPermissions)
        }
    }

    Page("Imagen del estudiante", student.name) {
        Panel(if (pending.isBlank()) "Imagen actual" else "Vista previa sin guardar") {
            Avatar(pending.ifBlank { student.photo }, student.name)
        }
        error?.let { Notice(it, true) }
        mpazState.permissionMessage?.let { Notice(it, true) }
        mpazState.message?.let { Notice(it) }
        mpazState.remoteError?.let { Notice(it, true) }
        if (error != null || mpazState.permissionMessage != null) {
            OutlinedButton(onClick = retryPermission) { Text("Reintentar permiso") }
        }
        Action("Elegir desde galería", !s.busy && !importing) {
            if (galleryPermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
                openGallery()
            } else {
                mpaz.onEvent(MpazEvent.RequestPermission("fototeca"))
                galleryPermission.launch(galleryPermissions)
            }
        }
        Action("Tomar foto", !s.busy && !importing) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                mpaz.onEvent(MpazEvent.RequestPermission("cámara"))
                cameraPermission.launch(Manifest.permission.CAMERA)
            }
        }
        if (pending.isNotBlank()) {
            Action("Guardar esta imagen", !s.busy && !importing) { vm.savePhoto(student.id, pending) }
            Action(
                "Subir foto al microservicio",
                !mpazState.uploadingPhoto && mpazState.remoteError == null
            ) { mpaz.onEvent(MpazEvent.UploadPhoto(student.id, pending)) }
            if (mpazState.uploadingPhoto) CircularProgressIndicator()
            OutlinedButton(onClick = { mpaz.onEvent(MpazEvent.ClearMessage) }) { Text("Limpiar mensaje") }
            OutlinedButton(onClick = { pending = "" }, enabled = !s.busy) { Text("Cancelar vista previa") }
        }
        if (student.photo.isNotBlank()) {
            OutlinedButton(onClick = { pending = ""; vm.removePhoto(student.id) }, enabled = !s.busy) {
                Text("Volver al avatar predeterminado")
            }
        }
        if (importing) CircularProgressIndicator()
    }
}
