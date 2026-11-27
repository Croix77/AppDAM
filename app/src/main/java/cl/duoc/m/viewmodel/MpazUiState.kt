package cl.duoc.m.viewmodel

import cl.duoc.m.data.remote.dto.ExternalPostDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto

data class MpazUiState(
    val externalPosts: List<ExternalPostDto> = emptyList(),
    val externalLoading: Boolean = false,
    val externalError: String? = null,
    val externalPostDetail: ExternalPostDto? = null,
    val externalDetailLoading: Boolean = false,
    val externalDetailError: String? = null,
    val remoteWorks: List<RemoteWorkDto> = emptyList(),
    val remoteCourses: List<String> = emptyList(),
    val remoteLoading: Boolean = false,
    val remoteError: String? = null,
    val remoteOffline: Boolean = false,
    val remoteCreatedVersion: Int = 0,
    val remoteEditedVersion: Int = 0,
    val remoteSubmissionWorkId: Long? = null,
    val remoteSubmissionWork: RemoteWorkDto? = null,
    val remoteSubmissions: List<SubmissionDto> = emptyList(),
    val remoteSubmissionsLoading: Boolean = false,
    val remoteSubmissionsLoaded: Boolean = false,
    val remoteSubmissionError: String? = null,
    val remoteSubmittedVersion: Int = 0,
    val remoteReviewedVersion: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val permissionMessage: String? = null,
    val pendingPermission: String? = null,
    val uploadingPhoto: Boolean = false,
    val photoError: String? = null,
    val photoUploadedVersion: Int = 0
) {
    fun canSubmitRemoteWork(workId: Long): Boolean =
        !busy && !remoteOffline && !remoteLoading && !remoteSubmissionsLoading &&
            remoteSubmissionsLoaded && remoteSubmissionWorkId == workId &&
            remoteSubmissionWork?.let { it.id == workId && it.canSubmit } == true
}
