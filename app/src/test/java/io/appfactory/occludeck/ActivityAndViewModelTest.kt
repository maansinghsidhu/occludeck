package io.appfactory.occludeck

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.appfactory.occludeck.ui.screens.desk.DeskViewModel
import io.appfactory.occludeck.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w412dp-h1100dp-xhdpi")
class ActivityAndViewModelTest {
    @Test
    fun deskViewModel_importApkgWithUnreadableUriPopulatesStatusMessage() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer.inMemory(app)
        val viewModel = DeskViewModel(container)
        val stateJob = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.importApkg(app, Uri.parse("content://nonexistent.authority/bad.apkg"))
            awaitCondition {
                !viewModel.state.value.busy && !viewModel.state.value.statusMessage.isNullOrBlank()
            }
            assertFalse(viewModel.state.value.busy)
            assertTrue(!viewModel.state.value.statusMessage.isNullOrBlank())
        } finally {
            stateJob.cancel()
            container.scope.cancel()
            container.database.close()
        }
    }

    @Test
    fun settingsViewModel_importApkgWithUnreadableUriPopulatesStatusMessage() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer.inMemory(app)
        val viewModel = SettingsViewModel(container)
        val stateJob = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.importApkg(app, Uri.parse("content://nonexistent.authority/bad.apkg"))
            awaitCondition {
                !viewModel.state.value.busy && !viewModel.state.value.statusMessage.isNullOrBlank()
            }
            assertFalse(viewModel.state.value.busy)
            assertTrue(!viewModel.state.value.statusMessage.isNullOrBlank())
        } finally {
            stateJob.cancel()
            container.scope.cancel()
            container.database.close()
        }
    }

    @Test
    fun mainActivity_actionStudySurvivesSetupAndRecreate() {
        val app = ApplicationProvider.getApplicationContext<OccluDeckApplication>()
        val intent = Intent(app, MainActivity::class.java).apply { action = MainActivity.ACTION_STUDY }
        exerciseLaunchAndRecreate(app, intent)
    }

    @Test
    fun mainActivity_actionSendImageSurvivesSetupAndRecreate() {
        val app = ApplicationProvider.getApplicationContext<OccluDeckApplication>()
        val tempPng = File(app.cacheDir, "shared-diagram.png")
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        try {
            FileOutputStream(tempPng).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val intent =
                Intent(app, MainActivity::class.java).apply {
                    action = Intent.ACTION_SEND
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, Uri.fromFile(tempPng))
                }
            exerciseLaunchAndRecreate(app, intent)
        } finally {
            bmp.recycle()
            tempPng.delete()
        }
    }

    private fun exerciseLaunchAndRecreate(app: OccluDeckApplication, intent: Intent) {
        val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        try {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            awaitCondition { !app.container.seeding.value }
            controller.recreate()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertFalse(controller.get().isFinishing)
        } finally {
            controller.pause().stop().destroy()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            app.container.scope.cancel()
            app.container.database.close()
        }
    }

    private fun awaitCondition(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(15L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for condition", condition())
    }
}
