package cl.duoc.m.data.remote

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

class RetrofitInstanceTest {
    @Test
    fun exposesConfiguredServices() {
        ApiConfig.MPAZ_BASE_URL shouldBe "http://10.0.2.2:8080/"
        ApiConfig.EXTERNAL_BASE_URL shouldBe "https://jsonplaceholder.typicode.com/"

        RetrofitInstance.mpazApi shouldNotBe null
        RetrofitInstance.externalApi shouldNotBe null
    }
}
