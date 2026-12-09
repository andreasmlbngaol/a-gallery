package id.andreasmbngaol.agallery.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the app's baseline profile by exercising the hot paths:
 * cold start, gallery grid scroll (both directions), opening a photo in the
 * viewer, swiping pages, returning, and switching to the Albums tab. The
 * generated profile is written into the app module by the
 * `generateReleaseBaselineProfile` Gradle task and shipped in the APK.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = "id.andreasmbngaol.agallery",
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForIdle()

            // Scroll the gallery grid down and back up, then open a photo.
            val grid = device.findObject(By.scrollable(true))
            if (grid != null) {
                repeat(3) {
                    grid.swipe(Direction.UP, 0.85f)
                    device.waitForIdle()
                }
                grid.swipe(Direction.DOWN, 0.85f)
                device.waitForIdle()

                // Tap the first cell (top-left area below the top bar).
                device.click(device.displayWidth / 5, device.displayHeight / 4)
                device.waitForIdle()

                // Swipe through a few viewer pages.
                repeat(2) {
                    device.swipe(
                        device.displayWidth * 3 / 4,
                        device.displayHeight / 2,
                        device.displayWidth / 4,
                        device.displayHeight / 2,
                        10,
                    )
                    device.waitForIdle()
                }
                pressBack()
                device.waitForIdle()
            }
        }
    }
}
