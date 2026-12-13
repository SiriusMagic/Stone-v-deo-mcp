package com.zirakusa.stone.nativeapp

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zirakusa.stone.nativeapp.feature.library.LibraryScreen
import com.zirakusa.stone.nativeapp.feature.library.LibraryState
import com.zirakusa.stone.nativeapp.ui.components.StoneEmptyState
import com.zirakusa.stone.nativeapp.ui.components.StoneErrorState
import com.zirakusa.stone.nativeapp.ui.components.StoneFieldError
import com.zirakusa.stone.nativeapp.ui.components.StoneLoad
import com.zirakusa.stone.nativeapp.ui.components.StoneLoadContent
import com.zirakusa.stone.nativeapp.ui.components.StoneOfflineBanner
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette
import com.zirakusa.stone.nativeapp.ui.theme.StoneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** «Estados y errores» as a person sees them; images in app/build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatesScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun text(id: Int): String = ApplicationProvider.getApplicationContext<Context>().getString(id)
    private fun show(content: @Composable () -> Unit) = compose.setContent {
        StoneTheme { Surface(Modifier.fillMaxSize(), color = StonePalette.Background) { Column { content() } } }
    }
    private fun shot(name: String) { compose.waitForIdle(); onView(isRoot()).captureRoboImage("build/screenshots/$name.png") }

    @Test fun emptySaysWhatToDoAndItsButtonWorks() {
        var added = 0
        show { StoneEmptyState(Icons.Outlined.VideoLibrary, text(R.string.no_videos), text(R.string.empty_videos_hint),
            actionLabel = text(R.string.empty_add_videos)) { added++ } }
        compose.onNodeWithText(text(R.string.no_videos)).assertIsDisplayed()
        shot("stone-estado-vacio")
        compose.onNodeWithText(text(R.string.empty_add_videos)).performClick()
        assertEquals(1, added)
    }

    @Test fun errorAlwaysHasAWayOut() {
        var back = 0; var retry = 0
        show { StoneErrorState(onBack = { back++ }, onRetry = { retry++ }) }
        compose.onNodeWithText(text(R.string.state_error_title)).assertIsDisplayed()
        shot("stone-estado-error")
        compose.onNodeWithText(text(R.string.back)).performClick()
        compose.onNodeWithText(text(R.string.state_retry)).performClick()
        assertEquals(1, back); assertEquals(1, retry)
    }

    @Test fun fieldErrorShowsUnderTheField() {
        show {
            OutlinedTextField("#C5A", {}, isError = true, label = { Text(text(R.string.custom_hex)) })
            StoneFieldError(text(R.string.custom_hex_invalid))
        }
        compose.onNodeWithText(text(R.string.custom_hex_invalid)).assertIsDisplayed()
        shot("stone-estado-campo")
    }

    @Test fun offlineBannerOnlyWhenOffline() {
        show { StoneOfflineBanner(offline = true) }
        compose.onNodeWithText(text(R.string.state_offline)).assertIsDisplayed()
        shot("stone-estado-sin-conexion")
    }

    @Test fun onlineHidesTheBanner() {
        show { StoneOfflineBanner(offline = false) }
        compose.onNodeWithText(text(R.string.state_offline)).assertDoesNotExist()
    }

    @Test fun aFailedSearchSaysWhyAndOffersRetry() {
        var retry = 0
        show { StoneLoadContent(StoneLoad.Failed(text(R.string.lyrics_auto_offline)), onBack = {}, onRetry = { retry++ },
            empty = {}) { _: Unit -> } }
        compose.onNodeWithText(text(R.string.lyrics_auto_offline)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.state_retry)).performClick()
        assertEquals(1, retry)
    }

    @Test fun libraryShowsItsSilhouetteWhileTheIndexLoads() {
        compose.mainClock.autoAdvance = false
        show { LibraryScreen(LibraryState(loading = true), true, {}, { _, _ -> }, Modifier.fillMaxSize()) }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithContentDescription(text(R.string.state_loading)).assertExists()
        compose.onNodeWithText(text(R.string.no_videos)).assertDoesNotExist()
        onView(isRoot()).captureRoboImage("build/screenshots/stone-estado-cargando.png")
    }

    @Test fun aFailedFirstScanOffersRetryAndAnotherFolder() {
        var folders = 0; var retries = 0
        show { LibraryScreen(LibraryState(failed = true), true, { folders++ }, { _, _ -> }, Modifier.fillMaxSize(),
            onRetryScan = { retries++ }) }
        compose.onNodeWithText(text(R.string.scan_failed)).assertIsDisplayed()
        shot("stone-estado-escaneo-fallido")
        compose.onNodeWithText(text(R.string.state_retry)).performClick()
        compose.onNodeWithText(text(R.string.empty_add_videos)).performClick()
        assertEquals(1, retries); assertEquals(1, folders)
    }
}
