package cl.duoc.m.repository

import cl.duoc.m.data.remote.MpazApiService
import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File

class RemoteWorkRepository(private val api: MpazApiService) {
    suspend fun works(): List<RemoteWorkDto> = request { api.works() }

    suspend fun work(id: Long): RemoteWorkDto = request { api.work(id) }

    suspend fun create(work: RemoteWorkDto): RemoteWorkDto = request { api.createWork(work) }

    suspend fun update(id: Long, work: RemoteWorkDto): RemoteWorkDto = request { api.updateWork(id, work) }

    suspend fun delete(id: Long) = request {
        val response = api.deleteWork(id)
        if (!response.isSuccessful) throw HttpException(response)
    }

    suspend fun submissions(workId: Long): List<SubmissionDto> = request { api.submissions(workId) }

    suspend fun submit(submission: SubmissionDto): SubmissionDto = request { api.createSubmission(submission) }

    suspend fun review(id: Long, submission: SubmissionDto): SubmissionDto = request {
        api.updateSubmission(id, submission)
    }

    suspend fun health(): Map<String, String> = request { api.health() }

    suspend fun uploadPhoto(studentId: Long, path: String): PhotoResponseDto = request {
        val file = File(path)
        require(file.isFile) { "No encontramos la imagen para subir" }
        val mediaType = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }.toMediaTypeOrNull()
        val part = MultipartBody.Part.createFormData("file", file.name, file.asRequestBody(mediaType))
        api.uploadPhoto(studentId.toString().toRequestBody(), part)
    }

    private suspend fun <T> request(call: suspend () -> T): T = try {
        call()
    } catch (error: HttpException) {
        val status = error.code()
        val serverMessage = error.response()?.errorBody()?.use { body ->
            runCatching { JsonParser.parseReader(body.charStream()).asJsonObject["message"]?.asString }
                .getOrNull()?.takeIf { it.isNotBlank() }
        }
        throw RemoteApiException(
            status,
            serverMessage ?: when (status) {
                401 -> "El servidor rechazó tus credenciales"
                403 -> "No tienes permiso para esta acción"
                404 -> "El registro ya no está disponible"
                else -> "El servidor no pudo completar la solicitud (HTTP $status)"
            }
        )
    }
}

class RemoteApiException(val status: Int, message: String) : IllegalStateException(message)
