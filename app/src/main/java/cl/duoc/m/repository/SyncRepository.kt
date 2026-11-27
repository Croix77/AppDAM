package cl.duoc.m.repository

import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import cl.duoc.m.data.remote.dto.SubmissionDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

data class SyncResult(
    val works: List<RemoteWorkDto>,
    val offline: Boolean,
    val error: String? = null
)

class SyncRepository(
    private val remote: RemoteWorkRepository,
    private val cache: RemoteWorkStore
) {
    suspend fun refresh(): SyncResult {
        val works = try {
            remote.works()
        } catch (error: IOException) {
            val cached = operation { withContext(Dispatchers.IO) { cache.all() } }.getOrDefault(emptyList())
            return SyncResult(cached, offline = true, error = error.message ?: "No pudimos conectar con el microservicio")
        }
        updateCache { cache.saveAll(works) }
        return SyncResult(works, offline = false)
    }

    suspend fun create(work: RemoteWorkDto): Result<RemoteWorkDto> = operation {
        remote.create(work).also { saved -> updateCache { cache.save(saved) } }
    }

    suspend fun update(id: Long, work: RemoteWorkDto): Result<RemoteWorkDto> = operation {
        remote.update(id, work).also { saved -> updateCache { cache.save(saved) } }
    }

    suspend fun delete(id: Long): Result<Unit> = operation {
        remote.delete(id)
        updateCache { cache.delete(id) }
    }

    suspend fun work(id: Long): Result<RemoteWorkDto> = operation { remote.work(id) }

    suspend fun submissions(workId: Long): Result<List<SubmissionDto>> = operation {
        remote.submissions(workId)
    }

    suspend fun submit(submission: SubmissionDto): Result<SubmissionDto> = operation {
        remote.submit(submission)
    }

    suspend fun review(id: Long, submission: SubmissionDto): Result<SubmissionDto> = operation {
        remote.review(id, submission)
    }

    suspend fun uploadPhoto(studentId: Long, path: String): Result<PhotoResponseDto> = operation {
        withContext(Dispatchers.IO) { remote.uploadPhoto(studentId, path) }
    }

    private suspend fun updateCache(write: () -> Unit) {
        // Una falla de caché no revierte una escritura ya confirmada por el servidor.
        operation { withContext(Dispatchers.IO) { write() } }
    }

    private suspend fun <T> operation(work: suspend () -> T): Result<T> = try {
        Result.success(work())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
