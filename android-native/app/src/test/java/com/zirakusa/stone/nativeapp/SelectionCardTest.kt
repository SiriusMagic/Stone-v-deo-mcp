package com.zirakusa.stone.nativeapp

import android.graphics.Region
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zirakusa.stone.nativeapp.feature.library.components.HuggingCornerShape
import com.zirakusa.stone.nativeapp.feature.library.components.SelectableCard
import com.zirakusa.stone.nativeapp.feature.library.components.SelectionHug
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette
import com.zirakusa.stone.nativeapp.ui.theme.StoneTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** La miniatura marcada abraza el check con su propia esquina (sin arcos sueltos), en la cuadrícula y en la lista. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SelectionCardTest {
    @get:Rule val compose = createComposeRule()

    @Test fun theCheckSitsInACarvedCornerAndTheCardKeepsItsBody() {
        val outline = HuggingCornerShape(16.dp).createOutline(Size(264f, 148f), LayoutDirection.Ltr, Density(1f))
        assertTrue(outline is Outline.Generic)
        val region = Region().apply {
            setPath((outline as Outline.Generic).path.asAndroidPath(), Region(0, 0, 264, 148))
        }
        val center = (SelectionHug.Center.value).toInt()
        assertFalse("el check queda fuera de la miniatura", region.contains(center, center))
        assertFalse(region.contains(2, 2))
        assertTrue(region.contains(132, 74))
        assertTrue(region.contains(2, 130))
        assertTrue(region.contains(250, 4))
    }

    @Test fun aTileTooLowForTheNotchStaysRounded() {
        val outline = HuggingCornerShape(16.dp).createOutline(Size(84f, 47f), LayoutDirection.Ltr, Density(1f))
        assertTrue(outline is Outline.Rounded)
    }

    /** En la lista el check va a la medida de la miniatura: cabe en la densa (84 dp) y en la normal (132 dp). */
    @Test fun theListThumbnailsAlsoHugTheirSmallCheck() {
        val cases = listOf(Size(84f, 47f) to SelectionHug.ListCompact, Size(132f, 74f) to SelectionHug.Row)
        for ((size, hug) in cases) {
            val outline = HuggingCornerShape(10.dp, hug).createOutline(size, LayoutDirection.Ltr, Density(1f))
            assertTrue("$size", outline is Outline.Generic)
            val region = Region().apply {
                setPath((outline as Outline.Generic).path.asAndroidPath(), Region(0, 0, size.width.toInt(), size.height.toInt()))
            }
            val center = hug.center.value.toInt()
            assertFalse("el check queda fuera de la miniatura $size", region.contains(center, center))
            assertTrue(region.contains(size.width.toInt() - 6, size.height.toInt() / 2))
        }
    }

    @Test fun checkedVideosScreenshot() {
        val tile = Color(0xFF17161D)
        compose.setContent { StoneTheme { Surface(color = StonePalette.Background) {
            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SelectableCard(true, 16.dp, false, Modifier.width(180.dp).aspectRatio(16f / 9f), background = tile) { Box(Modifier) }
                    SelectableCard(false, 16.dp, false, Modifier.width(180.dp).aspectRatio(16f / 9f), background = tile) { Box(Modifier) }
                }
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SelectableCard(true, 10.dp, false, Modifier.width(132.dp).aspectRatio(16f / 9f), background = tile,
                        hug = SelectionHug.Row, edgeWidth = 1.2.dp) { Box(Modifier) }
                    SelectableCard(true, 10.dp, false, Modifier.width(84.dp).aspectRatio(16f / 9f), background = tile,
                        hug = SelectionHug.ListCompact, edgeWidth = 1.2.dp) { Box(Modifier) }
                    SelectableCard(false, 16.dp, false, Modifier.width(84.dp).aspectRatio(16f / 9f), background = tile,
                        hug = SelectionHug.ListCompact, edgeWidth = 1.2.dp) { Box(Modifier) }
                }
            }
        } } }
        onView(isRoot()).captureRoboImage("build/screenshots/stone-video-selection.png")
    }
}
