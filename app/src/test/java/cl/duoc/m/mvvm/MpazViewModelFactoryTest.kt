package cl.duoc.m.mvvm

import androidx.test.core.app.ApplicationProvider
import cl.duoc.m.mvvm.viewmodel.MpazViewModel
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MpazViewModelFactoryTest {
    @Test
    fun factoryCreatesViewModelWithAndroidDependencies() {
        val factory = MpazViewModel.factory(ApplicationProvider.getApplicationContext())

        val viewModel = factory.create(MpazViewModel::class.java)

        viewModel.state.value.remoteWorks shouldBe emptyList()
    }
}
