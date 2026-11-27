package cl.duoc.m.repository

import cl.duoc.m.data.remote.dto.PhotoResponseDto
import cl.duoc.m.data.remote.dto.RemoteWorkDto

data class SyncResult(
    val works: List<RemoteWorkDto>,
    val offline: Boolean,
    val error: String? = null
)

class SyncRepository(
    private val remote: RemoteWorkRepository,
    private val cache: RemoteWorkStore
) {
    suspend fun refresh(): SyncResult = try {
        val works = remote.works()
        cache.saveAll(works)
        SyncResult(works, offline = false)
    } catch (error: Exception) {
        val cached = cache.all()
        SyncResult(
            works = cached,
            offline = true,
            error = error.message ?: "No pudimos conectar con el microservicio"
        )
    }

    suspend fun create(work: RemoteWorkDto): Result<RemoteWorkDto> = runCatching {
        remote.create(work).also { cache.save(it) }
    }

    suspend fun update(id: Long, work: RemoteWorkDto): Result<RemoteWorkDto> = runCatching {
        remote.update(id, work).also { cache.save(it) }
    }

    suspend fun delete(id: Long): Result<Unit> = runCatching {
        remote.delete(id)
        cache.delete(id)
    }

    suspend fun uploadPhoto(studentId: Long, path: String): Result<PhotoResponseDto> = runCatching {
        remote.uploadPhoto(studentId, path)
    }

    fun cached(): List<RemoteWorkDto> = cache.all()
}
