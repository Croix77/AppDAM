package cl.duoc.m.viewmodel

import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto

sealed interface MpazEvent {
    data object LoadExternalPosts : MpazEvent
    data class LoadExternalPost(val id: Int) : MpazEvent
    data object ClearExternalDetail : MpazEvent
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
    data class LoadRemoteSubmissions(val workId: Long) : MpazEvent
    data class CloseRemoteSubmissions(val workId: Long) : MpazEvent
    data class SubmitRemoteWork(val workId: Long, val response: String) : MpazEvent
    data class ReviewRemoteSubmission(
        val submission: SubmissionDto,
        val grade: String,
        val feedback: String,
        val publish: Boolean
    ) : MpazEvent

    data class RequestPermission(val permission: String) : MpazEvent
    data class PermissionResult(val permission: String, val granted: Boolean) : MpazEvent
    data class UploadPhoto(val studentId: Long, val path: String) : MpazEvent
    data object ClearPhotoError : MpazEvent

    data object ClearMessage : MpazEvent
    data object ClearPermissionMessage : MpazEvent
}
