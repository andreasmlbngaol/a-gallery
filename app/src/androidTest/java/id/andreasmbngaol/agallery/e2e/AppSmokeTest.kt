package id.andreasmbngaol.agallery.e2e

import android.content.Context
import android.view.KeyEvent
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import id.andreasmbngaol.agallery.MainActivity
import id.andreasmbngaol.agallery.R
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end smoke flows over the real app on an emulator with seeded
 * photos: launch + grid, tab navigation, viewer open/swipe/favorite/details,
 * keyboard shortcuts, QR generator entry, trash entry, and settings.
 */
@RunWith(AndroidJUnit4::class)
class AppSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun str(resId: Int): String =
        ApplicationProvider.getApplicationContext<Context>().getString(resId)

    private fun waitFor(timeoutMs: Long = 15_000, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = timeoutMs) { condition() }
    }

    private fun waitForText(resId: Int) {
        val text = str(resId)
        waitFor { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForContentDescription(desc: String) {
        waitFor {
            composeRule.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun seedDesc(index: Int) = "${TestSetup.SEED_PREFIX}${"%02d".format(index)}.jpg"

    /** Tap a bottom-bar/rail tab by its Role.Tab node (the screen title shows the same text). */
    private fun tapTab(resId: Int) {
        composeRule.onAllNodesWithText(str(resId))
            .filterToOne(
                SemanticsMatcher("isTab") {
                    SemanticsProperties.Role in it.config &&
                        it.config[SemanticsProperties.Role] == Role.Tab
                },
            )
            .performClick()
    }

    @Test
    fun launchShowsGalleryGridWithSeededPhotos() {
        waitForText(R.string.tab_gallery)
        waitForContentDescription(seedDesc(0))
        composeRule.onNodeWithContentDescription(seedDesc(0)).assertExists()
        composeRule.onNodeWithContentDescription(seedDesc(11)).assertExists()
    }

    @Test
    fun tabBarSwitchesSections() {
        tapTab(R.string.tab_albums)
        waitForText(R.string.albums_pinned)

        tapTab(R.string.tab_tools)
        waitForText(R.string.tool_qr_generator_title)

        tapTab(R.string.tab_settings)
        waitForText(R.string.settings_section_layout)

        tapTab(R.string.tab_gallery)
        waitForContentDescription(seedDesc(0))
    }

    @Test
    fun viewerOpensSwipesFavoritesAndReturns() {
        waitForContentDescription(seedDesc(0))
        composeRule.onNodeWithContentDescription(seedDesc(0)).performClick()

        // Viewer chrome: favorite action is announced by its label.
        waitForContentDescription(str(R.string.action_add_to_favorites))
        composeRule.onNodeWithContentDescription(str(R.string.action_add_to_favorites)).performClick()
        composeRule.waitForIdle()
        // Toggling flips the announced action to "remove from favorites".
        waitForContentDescription(str(R.string.action_remove_from_favorites))

        // Swipe to the next photo; viewer stays alive and the next photo
        // (not favorited) announces the "add" action again.
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(str(R.string.action_add_to_favorites)).assertExists()

        // Details sheet via the top-bar info button.
        composeRule.onNodeWithContentDescription(str(R.string.action_details)).performClick()
        waitForText(R.string.action_details)
        device.pressBack()
        composeRule.waitForIdle()

        // Back from viewer returns to the grid.
        device.pressBack()
        waitForContentDescription(seedDesc(0))
    }

    @Test
    fun viewerKeyboardShortcutsNavigateAndOpenDetails() {
        waitForContentDescription(seedDesc(1))
        composeRule.onNodeWithContentDescription(seedDesc(1)).performClick()
        waitForContentDescription(str(R.string.action_add_to_favorites))

        device.pressKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(str(R.string.action_remove_from_favorites)).assertExists()

        device.pressKeyCode(KeyEvent.KEYCODE_I)
        waitForText(R.string.action_details)
        device.pressBack()
        device.pressBack()
    }

    @Test
    fun f1OpensKeyboardShortcutsDialog() {
        waitForText(R.string.tab_gallery)
        device.pressKeyCode(KeyEvent.KEYCODE_F1)
        waitForText(R.string.shortcut_group_general)
        device.pressBack()
    }

    @Test
    fun qrGeneratorOpensFromTools() {
        waitForText(R.string.tab_tools)
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        waitForText(R.string.tool_qr_generator_title)
        // The pager animates to the Tools page; poll until the card is
        // actually on screen before tapping it.
        waitFor {
            runCatching {
                composeRule.onNodeWithText(str(R.string.tool_qr_generator_title)).assertIsDisplayed()
            }.isSuccess
        }
        composeRule.onNodeWithText(str(R.string.tool_qr_generator_title)).performClick()

        waitForText(R.string.qr_field_content_label)
        device.pressBack()
    }

    @Test
    fun trashOpensFromAlbums() {
        tapTab(R.string.tab_albums)
        waitForText(R.string.albums_pinned)

        // Scroll the albums grid until the Trash card appears, then open it.
        val trashText = str(R.string.trash_title)
        var found = false
        repeat(8) {
            if (composeRule.onAllNodesWithText(trashText).fetchSemanticsNodes().isNotEmpty()) {
                found = true
                return@repeat
            }
            composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }
        check(found) { "Trash album card never appeared" }

        composeRule.onNodeWithText(trashText).performClick()
        waitForText(R.string.trash_empty)
        device.pressBack()
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun grantAndSeed() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            TestSetup.grantAllPermissions(context)
            TestSetup.ensureSeeded(context)
        }
    }
}
