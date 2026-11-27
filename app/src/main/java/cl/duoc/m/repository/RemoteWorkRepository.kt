package cl.duoc.m.repository

import cl.duoc.m.data.remote.MpazApiService
import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException

class RemoteWorkRepository(private val api: MpazApiService) {
    suspend fun works(): List<RemoteWorkDto> = api.works()

    suspend fun work(id: Long): RemoteWorkDto = api.work(id)

    suspend fun create(work: RemoteWorkDto): RemoteWorkDto = api.createWork(work)

    suspend fun update(id: Long, work: RemoteWorkDto): RemoteWorkDto = api.updateWork(id, work)

    suspend fun delete(id: Long) {
        val response = api.deleteWork(id)
        if (!response.isSuccessful) throw IOException("No pudimos eliminar el trabajo remoto (${response.code()})")
    }

    suspend fun submissions(workId: Long): List<SubmissionDto> = api.submissions(workId)

    suspend fun health(): Map<String, String> = api.health()

    suspend fun uploadPhoto(studentId: Long, path: String): PhotoResponseDto {
        val file = File(path)
        if (!file.exists()) throw IOException("No encontramos la imagen para subir")
        val mediaType = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }.toMediaTypeOrNull()
        val part = MultipartBody.Part.createFormData("file", file.name, file.asRequestBody(mediaType))
        return api.uploadPhoto(studentId.toString().toRequestBody(), part)
    }
}
