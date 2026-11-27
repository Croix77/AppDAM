package cl.duoc.m.mvvm.state

import cl.duoc.m.data.remote.dto.ExternalPostDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto

data class MpazUiState(
    val externalPosts: List<ExternalPostDto> = emptyList(),
    val externalLoading: Boolean = false,
    val externalError: String? = null,
    val externalPostDetail: ExternalPostDto? = null,
    val remoteWorks: List<RemoteWorkDto> = emptyList(),
    val remoteLoading: Boolean = false,
    val remoteError: String? = null,
    val remoteOffline: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val permissionMessage: String? = null,
    val pendingPermission: String? = null,
    val uploadingPhoto: Boolean = false
)

data class MpazTab(
    val label: String,
    val route: String
)
