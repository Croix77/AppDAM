package cl.duoc.m.repository

import cl.duoc.m.data.remote.dto.RemoteWorkDto
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class SyncRepositoryTest {
    private val work = RemoteWorkDto(
        id = 1,
        teacherId = 2,
        course = "2° Básico A",
        subject = "Lenguaje",
        title = "Trabajo remoto",
        instructions = "Responde",
        dueDate = "2026-12-01",
        etiqueta = "demo"
    )

    @Test
    fun refreshSavesRemoteWorksInCache() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val store = FakeStore()
        coEvery { remote.works() } returns listOf(work)

        val result = SyncRepository(remote, store).refresh()

        result.offline shouldBe false
        result.works shouldHaveSize 1
        store.all() shouldHaveSize 1
    }

    @Test
    fun refreshReturnsCachedWorksWhenOffline() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val store = FakeStore(listOf(work))
        coEvery { remote.works() } throws IOException("Sin red")

        val result = SyncRepository(remote, store).refresh()

        result.offline shouldBe true
        result.works shouldHaveSize 1
        result.error shouldBe "Sin red"
    }

    @Test
    fun createSavesWorkInCache() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val store = FakeStore()
        coEvery { remote.create(any()) } returns work

        val result = SyncRepository(remote, store).create(work)

        result.isSuccess shouldBe true
        store.all() shouldHaveSize 1
        coVerify { remote.create(work) }
    }

    @Test
    fun updateSavesWorkInCache() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val store = FakeStore()
        coEvery { remote.update(1, work) } returns work

        val result = SyncRepository(remote, store).update(1, work)

        result.isSuccess shouldBe true
        store.all() shouldHaveSize 1
    }

    @Test
    fun deleteRemovesWorkFromCache() = runTest {
        val remote = mockk<RemoteWorkRepository>(relaxed = true)
        val store = FakeStore(listOf(work))
        val repository = SyncRepository(remote, store)

        repository.delete(1).isSuccess shouldBe true

        store.all() shouldHaveSize 0
    }

    @Test
    fun rejectedAuthorizationDoesNotExposeCache() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val denied = RemoteApiException(401, "Credenciales inválidas")
        coEvery { remote.works() } throws denied
        val repository = SyncRepository(remote, FakeStore(listOf(work)))
        runCatching { repository.refresh() }.exceptionOrNull() shouldBe denied
    }

    @Test
    fun refreshUsesDefaultErrorWhenExceptionHasNoMessage() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val store = FakeStore(listOf(work))
        coEvery { remote.works() } throws IOException()

        val result = SyncRepository(remote, store).refresh()

        result.offline shouldBe true
        result.error shouldBe "No pudimos conectar con el microservicio"
    }

    @Test
    fun createAndDeleteExposeRemoteFailures() = runTest {
        val remote = mockk<RemoteWorkRepository>()
        val store = FakeStore(listOf(work))
        coEvery { remote.create(any()) } throws IOException("Sin red")
        coEvery { remote.delete(any()) } throws IOException("Sin red")
        val repository = SyncRepository(remote, store)

        repository.create(work).isFailure shouldBe true
        repository.delete(1).isFailure shouldBe true
    }

    private class FakeStore(initial: List<RemoteWorkDto> = emptyList()) : RemoteWorkStore {
        private val items = initial.toMutableList()

        override fun saveAll(works: List<RemoteWorkDto>) {
            items.clear()
            items.addAll(works)
        }

        override fun save(work: RemoteWorkDto) {
            items.removeAll { it.id == work.id }
            items.add(work)
        }

        override fun all(): List<RemoteWorkDto> = items.toList()

        override fun delete(id: Long) {
            items.removeAll { it.id == id }
        }
    }
}
