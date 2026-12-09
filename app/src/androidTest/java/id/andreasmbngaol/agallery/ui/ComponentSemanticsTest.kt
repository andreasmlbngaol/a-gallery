package id.andreasmbngaol.agallery.ui

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.andreasmbngaol.agallery.R
import id.andreasmbngaol.agallery.core.qr.QrEncoder
import id.andreasmbngaol.agallery.core.ui.KeyboardShortcutsDialog
import id.andreasmbngaol.agallery.core.ui.SegmentedGlassItem
import id.andreasmbngaol.agallery.core.ui.SegmentedGlassTrack
import id.andreasmbngaol.agallery.domain.model.qr.QrDotStyle
import id.andreasmbngaol.agallery.domain.model.settings.ComponentStyle
import id.andreasmbngaol.agallery.presentation.ai.BeforeAfterSlider
import id.andreasmbngaol.agallery.presentation.theme.AGalleryTheme
import id.andreasmbngaol.agallery.presentation.tools.qr.QrCodeView
import id.andreasmbngaol.agallery.presentation.viewer.GlassIconButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated component behavior: semantics, clicks, drags, and keyboard paths. */
@RunWith(AndroidJUnit4::class)
class ComponentSemanticsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun segmentedItemsInvokeCallbacksAndRespectDisabled() {
        var clicked: String? = null
        composeRule.setContent {
            AGalleryTheme {
                SegmentedGlassTrack {
                    SegmentedGlassItem(label = "Low", selected = false, onClick = { clicked = "Low" })
                    SegmentedGlassItem(label = "High", selected = true, onClick = { clicked = "High" })
                    SegmentedGlassItem(label = "Off", selected = false, onClick = { clicked = "Off" }, enabled = false)
                }
            }
        }

        composeRule.onNodeWithText("Low").assertExists().performClick()
        assertEquals("Low", clicked)

        composeRule.onNodeWithText("High").performClick()
        assertEquals("High", clicked)

        composeRule.onNodeWithText("Off").performClick()
        assertEquals("High", clicked) // disabled item must not fire
    }

    @Test
    fun glassIconButtonAnnouncesDescriptionAndClicks() {
        var clicks = 0
        composeRule.setContent {
            AGalleryTheme {
                val backdrop = rememberLayerBackdrop()
                GlassIconButton(
                    onClick = { clicks++ },
                    contentDescription = "Favorite star",
                    style = ComponentStyle.SOLID,
                    backdrop = backdrop,
                ) {
                    androidx.compose.material3.Text("★")
                }
            }
        }

        composeRule.onNodeWithContentDescription("Favorite star").assertExists().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun compareSliderDragAndArrowKeysMoveDivider() {
        composeRule.setContent {
            AGalleryTheme {
                BeforeAfterSlider(
                    beforeModel = null,
                    afterModel = null,
                    beforeLabel = "Before",
                    afterLabel = "After",
                    modifier = Modifier.size(360.dp),
                )
            }
        }

        composeRule.onNodeWithText("Before").assertExists()
        composeRule.onNodeWithText("After").assertExists()

        val progressMatcher = SemanticsMatcher("hasProgress") { node ->
            SemanticsProperties.ProgressBarRangeInfo in node.config
        }
        fun fraction(): Float =
            composeRule.onNode(progressMatcher).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current

        val initial = fraction()
        composeRule.onNode(progressMatcher).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertTrue("drag should move divider right: $initial -> ${fraction()}", fraction() > initial)

        val afterDrag = fraction()
        composeRule.onNode(progressMatcher).performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.onNode(progressMatcher).performKeyInput { pressKey(Key.DirectionLeft) }
        composeRule.waitForIdle()
        assertTrue("arrow left should move divider left: $afterDrag -> ${fraction()}", fraction() < afterDrag)
    }

    @Test
    fun qrCodeViewExposesPayloadAsContentDescription() {
        val payload = "hello-grid"
        composeRule.setContent {
            AGalleryTheme {
                QrCodeView(
                    matrix = QrEncoder.encode(payload)!!,
                    dotStyle = QrDotStyle.SQUARE,
                    darkColor = Color.Black,
                    lightColor = Color.White,
                    modifier = Modifier.size(200.dp),
                    contentDescription = payload,
                )
            }
        }

        composeRule.onNodeWithContentDescription(payload).assertExists()
    }

    @Test
    fun keyboardShortcutsDialogListsGroupsAndDismisses() {
        var dismissed = false
        composeRule.setContent {
            AGalleryTheme {
                KeyboardShortcutsDialog(onDismiss = { dismissed = true })
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.shortcut_group_general)).assertExists()
        composeRule.onNodeWithText(context.getString(android.R.string.ok)).performClick()
        assertTrue(dismissed)
    }
}
