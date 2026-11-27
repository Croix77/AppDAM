package cl.duoc.m.mvvm.event

import cl.duoc.m.data.remote.dto.RemoteWorkDto

sealed interface MpazEvent {
    data object LoadExternalPosts : MpazEvent
    data class LoadExternalPost(val id: Int) : MpazEvent
    data object LoadRemoteWorks : MpazEvent

    data class CreateRemoteWork(
        val title: String,
        val subject: String,
        val course: String,
        val instructions: String,
        val dueDate: String,
        val etiqueta: String = ""
    ) : MpazEvent

    data class UpdateRemoteWork(val work: RemoteWorkDto, val etiqueta: String) : MpazEvent
    data class DeleteRemoteWork(val id: Long) : MpazEvent

    data class RequestPermission(val permission: String) : MpazEvent
    data class PermissionResult(val permission: String, val granted: Boolean) : MpazEvent
    data class UploadPhoto(val studentId: Long, val path: String) : MpazEvent

    data object ClearMessage : MpazEvent
    data object ClearPermissionMessage : MpazEvent
}
