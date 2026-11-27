package cl.duoc.m.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import cl.duoc.m.data.remote.dto.RemoteWorkDto
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemoteWorkCacheTest {
    private lateinit var context: Context
    private lateinit var cache: RemoteWorkCache

    private val first = RemoteWorkDto(
        id = 1,
        teacherId = 2,
        course = "2 Basico A",
        subject = "Lenguaje",
        title = "Primero",
        instructions = "Responde",
        dueDate = "2026-12-01",
        etiqueta = "demo"
    )

    private val second = first.copy(
        id = 2,
        title = "Segundo",
        dueDate = "2026-11-01",
        etiqueta = "otra"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("mpaz_remote_cache_account_2.db")
        cache = RemoteWorkCache(context, 2)
    }

    @After
    fun tearDown() {
        cache.close()
        context.deleteDatabase("mpaz_remote_cache_account_2.db")
    }

    @Test
    fun savesReadsAndDeletesWorks() {
        cache.save(first)
        cache.save(second)

        val works = cache.all()

        works shouldHaveSize 2
        works.first().id shouldBe 2
        works.first().title shouldBe "Segundo"
        works.first().etiqueta shouldBe "otra"

        cache.delete(2)
        cache.all() shouldHaveSize 1
        cache.all().first().id shouldBe 1
    }

    @Test
    fun replacesExistingWorkAndIgnoresMissingId() {
        cache.save(first)
        cache.save(first.copy(title = "Actualizado"))
        cache.save(first.copy(id = null, title = "Sin id"))

        val works = cache.all()

        works shouldHaveSize 1
        works.first().title shouldBe "Actualizado"
    }

    @Test
    fun savesAllAndReplacesCurrentCache() {
        cache.save(first)

        cache.saveAll(listOf(second))

        cache.all() shouldHaveSize 1
        cache.all().first().id shouldBe 2
    }

    @Test
    fun upgradeDropsAndRecreatesTable() {
        cache.save(first)

        cache.onUpgrade(cache.writableDatabase, 1, 2)

        cache.all().shouldBeEmpty()
    }

    @Test
    fun keepsCachedRowsSeparateAcrossAccounts() {
        cache.save(first)
        context.deleteDatabase("mpaz_remote_cache_account_3.db")
        RemoteWorkCache(context, 3).use { studentCache ->
            studentCache.all().shouldBeEmpty()
            studentCache.save(second)
            cache.all() shouldBe listOf(first)
        }
        context.deleteDatabase("mpaz_remote_cache_account_3.db")
    }
}
