package cl.duoc.m.mvvm.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.m.data.remote.RetrofitInstance
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.model.MpazDomainRules
import cl.duoc.m.model.RemoteWorkRules
import cl.duoc.m.model.Role
import cl.duoc.m.mvvm.event.MpazEvent
import cl.duoc.m.mvvm.state.MpazTab
import cl.duoc.m.mvvm.state.MpazUiState
import cl.duoc.m.repository.ExternalApiRepository
import cl.duoc.m.repository.RemoteWorkCache
import cl.duoc.m.repository.RemoteWorkRepository
import cl.duoc.m.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class MpazViewModel(
    private val syncRepository: SyncRepository,
    private val externalRepository: ExternalApiRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MpazUiState())
    val state = _state.asStateFlow()

    fun onEvent(event: MpazEvent) {
        when (event) {
            MpazEvent.LoadExternalPosts -> loadExternalPosts()
            is MpazEvent.LoadExternalPost -> loadExternalPost(event.id)
            MpazEvent.LoadRemoteWorks -> loadRemoteWorks()
            is MpazEvent.CreateRemoteWork -> createRemoteWork(event)
            is MpazEvent.UpdateRemoteWork -> updateRemoteWork(event)
            is MpazEvent.DeleteRemoteWork -> deleteRemoteWork(event.id)
            is MpazEvent.RequestPermission -> requestPermission(event.permission)
            is MpazEvent.PermissionResult -> permissionResult(event.permission, event.granted)
            is MpazEvent.UploadPhoto -> uploadPhoto(event.studentId, event.path)
            MpazEvent.ClearMessage -> _state.update { it.copy(message = null) }
            MpazEvent.ClearPermissionMessage -> _state.update { it.copy(permissionMessage = null) }
        }
    }

    fun loadExternalPosts() {
        if (_state.value.externalLoading) return
        _state.update { it.copy(externalLoading = true, externalError = null) }
        viewModelScope.launch {
            try {
                val posts = externalRepository.posts()
                _state.update { it.copy(externalPosts = posts, externalLoading = false) }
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
        viewModelScope.launch {
            try {
                val post = externalRepository.post(id)
                _state.update { it.copy(externalPostDetail = post, externalError = null) }
            } catch (error: Exception) {
                _state.update {
                    it.copy(externalError = error.message ?: "No pudimos cargar el detalle de la API externa")
                }
            }
        }
    }

    fun loadRemoteWorks() {
        if (_state.value.remoteLoading) return
        _state.update { it.copy(remoteLoading = true, remoteError = null) }
        viewModelScope.launch {
            val result = syncRepository.refresh()
            _state.update {
                it.copy(
                    remoteWorks = result.works,
                    remoteLoading = false,
                    remoteOffline = result.offline,
                    remoteError = result.error
                )
            }
        }
    }

    private fun createRemoteWork(event: MpazEvent.CreateRemoteWork) {
        if (_state.value.busy) return
        val errors = RemoteWorkRules.validation(event.title, event.instructions, event.dueDate)
        if (errors.isNotEmpty()) {
            _state.update { it.copy(message = errors.values.first()) }
            return
        }
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val work = RemoteWorkDto(
                teacherId = 1,
                course = event.course.ifBlank { "2° Básico A" },
                subject = event.subject.ifBlank { RemoteWorkRules.subjects.first() },
                title = event.title.trim(),
                instructions = event.instructions.trim(),
                dueDate = event.dueDate.ifBlank { LocalDate.now().plusDays(7).toString() },
                etiqueta = event.etiqueta.trim()
            )
            val result = syncRepository.create(work)
            result.onSuccess { created ->
                _state.update {
                    it.copy(
                        busy = false,
                        remoteWorks = (listOf(created) + it.remoteWorks.filterNot { item -> item.id == created.id })
                            .sortedBy { item -> item.dueDate },
                        remoteOffline = false,
                        remoteError = null,
                        message = "Trabajo remoto creado"
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        busy = false,
                        remoteError = error.message ?: "No pudimos crear el trabajo remoto"
                    )
                }
            }
        }
    }

    private fun updateRemoteWork(event: MpazEvent.UpdateRemoteWork) {
        val id = event.work.id ?: run {
            _state.update { it.copy(message = "El trabajo todavía no tiene id remoto") }
            return
        }
        if (_state.value.busy) return
        if (event.etiqueta.length > 120) {
            _state.update { it.copy(message = "La etiqueta no puede superar 120 caracteres") }
            return
        }
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            syncRepository.update(id, event.work.copy(etiqueta = event.etiqueta.trim()))
                .onSuccess { updated ->
                    _state.update {
                        it.copy(
                            busy = false,
                            remoteWorks = it.remoteWorks.map { item -> if (item.id == id) updated else item },
                            message = "Etiqueta actualizada en el microservicio"
                        )
                    }
                }.onFailure { error ->
                    _state.update {
                        it.copy(busy = false, remoteError = error.message ?: "No pudimos actualizar la etiqueta")
                    }
                }
        }
    }

    private fun deleteRemoteWork(id: Long) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            syncRepository.delete(id).onSuccess {
                _state.update {
                    it.copy(
                        busy = false,
                        remoteWorks = it.remoteWorks.filterNot { work -> work.id == id },
                        message = "Trabajo remoto eliminado"
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        busy = false,
                        remoteError = error.message ?: "No pudimos eliminar el trabajo remoto"
                    )
                }
            }
        }
    }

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
        _state.update { it.copy(uploadingPhoto = true, message = null) }
        viewModelScope.launch {
            syncRepository.uploadPhoto(studentId, path)
                .onSuccess { photo ->
                    _state.update {
                        it.copy(
                            uploadingPhoto = false,
                            message = "Foto subida: ${photo.fileName}"
                        )
                    }
                }.onFailure { error ->
                    _state.update {
                        it.copy(
                            uploadingPhoto = false,
                            remoteError = error.message ?: "No pudimos subir la foto al microservicio"
                        )
                    }
                }
        }
    }

    fun loginError(email: String, password: String): String? = MpazDomainRules.loginError(email, password)

    fun practice(completed: Int, total: Int): MpazDomainRules.PracticeSummary =
        MpazDomainRules.practice(completed, total)

    fun testAvailable(attemptsUsed: Int): Boolean = MpazDomainRules.testAvailable(attemptsUsed)

    fun gradeTenths(raw: String): Int? = MpazDomainRules.gradeTenths(raw)

    fun workStatus(dueDate: String): String = MpazDomainRules.workStatus(dueDate)

    fun photoFileName(studentId: Long, path: String): String =
        MpazDomainRules.photoFileName(studentId, path)

    fun tabsFor(role: Role): List<MpazTab> = when (role) {
        Role.ESTUDIANTE -> listOf(
            MpazTab("Inicio", "home"),
            MpazTab("Trabajos", "works"),
            MpazTab("Perfil", "profile")
        )
        Role.DOCENTE -> listOf(
            MpazTab("Cursos", "home"),
            MpazTab("Curso", "course"),
            MpazTab("Perfil", "profile")
        )
        Role.UTP -> listOf(
            MpazTab("Gestión", "home"),
            MpazTab("Unidades", "editor"),
            MpazTab("Historial", "audit"),
            MpazTab("Perfil", "profile")
        )
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearPermissionMessage() = _state.update { it.copy(permissionMessage = null) }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val sync = SyncRepository(
                    RemoteWorkRepository(RetrofitInstance.mpazApi),
                    RemoteWorkCache(context.applicationContext)
                )
                val external = ExternalApiRepository(RetrofitInstance.externalApi)
                return MpazViewModel(sync, external) as T
            }
        }
    }
}
