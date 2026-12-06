package id.andreasmbngaol.agallery

import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import id.andreasmbngaol.agallery.core.navigation.AGalleryNavDisplay
import id.andreasmbngaol.agallery.core.permission.MediaPermissionGate
import id.andreasmbngaol.agallery.presentation.theme.AGalleryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AGalleryTheme {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    MediaPermissionGate {
                        AGalleryNavDisplay()
                    }
                }
            }
        }
    }

    /**
     * Supplies the system shortcut sheet (Meta + / on desktop). Keep these in
     * sync with the key handlers in HomeTabsScreen, GalleryGridScreen,
     * AlbumsScreen, TrashScreen and PhotoViewerScreen.
     */
    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        category: Int,
    ) {
        val ctrl = KeyEvent.META_CTRL_ON
        val shift = KeyEvent.META_SHIFT_ON

        data += group(
            R.string.shortcut_group_navigation,
            shortcut(R.string.tab_gallery, KeyEvent.KEYCODE_1, ctrl),
            shortcut(R.string.tab_albums, KeyEvent.KEYCODE_2, ctrl),
            shortcut(R.string.tab_tools, KeyEvent.KEYCODE_3, ctrl),
            shortcut(R.string.tab_settings, KeyEvent.KEYCODE_4, ctrl),
            shortcut(R.string.shortcut_next_tab, KeyEvent.KEYCODE_TAB, ctrl),
            shortcut(R.string.shortcut_previous_tab, KeyEvent.KEYCODE_TAB, ctrl or shift),
        )
        data += group(
            R.string.tab_gallery,
            shortcut(R.string.shortcut_move_focus, KeyEvent.KEYCODE_DPAD_RIGHT, 0),
            shortcut(R.string.shortcut_open, KeyEvent.KEYCODE_ENTER, 0),
            shortcut(R.string.action_select, KeyEvent.KEYCODE_SPACE, 0),
            shortcut(R.string.action_select_all, KeyEvent.KEYCODE_A, ctrl),
            shortcut(R.string.action_favorite, KeyEvent.KEYCODE_F, 0),
            shortcut(R.string.action_details, KeyEvent.KEYCODE_I, 0),
            shortcut(R.string.action_move_to_trash, KeyEvent.KEYCODE_DEL, 0),
            shortcut(R.string.action_change_sort_order, KeyEvent.KEYCODE_S, 0),
            shortcut(R.string.shortcut_refresh, KeyEvent.KEYCODE_R, 0),
            shortcut(R.string.shortcut_page_down, KeyEvent.KEYCODE_PAGE_DOWN, 0),
            shortcut(R.string.shortcut_page_up, KeyEvent.KEYCODE_PAGE_UP, 0),
            shortcut(R.string.shortcut_first, KeyEvent.KEYCODE_MOVE_HOME, 0),
            shortcut(R.string.shortcut_last, KeyEvent.KEYCODE_MOVE_END, 0),
        )
        data += group(
            R.string.tab_albums,
            shortcut(R.string.shortcut_move_focus, KeyEvent.KEYCODE_DPAD_RIGHT, 0),
            shortcut(R.string.shortcut_open, KeyEvent.KEYCODE_ENTER, 0),
            shortcut(R.string.shortcut_preview_album, KeyEvent.KEYCODE_P, 0),
        )
        data += group(
            R.string.shortcut_group_viewer,
            shortcut(R.string.shortcut_previous_photo, KeyEvent.KEYCODE_DPAD_LEFT, 0),
            shortcut(R.string.shortcut_next_photo, KeyEvent.KEYCODE_DPAD_RIGHT, 0),
            shortcut(R.string.shortcut_first, KeyEvent.KEYCODE_MOVE_HOME, 0),
            shortcut(R.string.shortcut_last, KeyEvent.KEYCODE_MOVE_END, 0),
            shortcut(R.string.shortcut_toggle_controls, KeyEvent.KEYCODE_SPACE, 0),
            shortcut(R.string.action_favorite, KeyEvent.KEYCODE_F, 0),
            shortcut(R.string.action_details, KeyEvent.KEYCODE_I, 0),
            shortcut(R.string.action_move_to_trash, KeyEvent.KEYCODE_DEL, 0),
            shortcut(R.string.action_back, KeyEvent.KEYCODE_ESCAPE, 0),
        )
        data += group(
            R.string.trash_title,
            shortcut(R.string.action_select_all, KeyEvent.KEYCODE_A, ctrl),
            shortcut(R.string.action_restore, KeyEvent.KEYCODE_R, 0),
            shortcut(R.string.action_delete, KeyEvent.KEYCODE_DEL, 0),
            shortcut(R.string.action_back, KeyEvent.KEYCODE_ESCAPE, 0),
        )
    }

    private fun group(
        labelRes: Int,
        vararg items: KeyboardShortcutInfo,
    ) = KeyboardShortcutGroup(getString(labelRes), items.toList())

    private fun shortcut(
        labelRes: Int,
        keyCode: Int,
        modifiers: Int,
    ) = KeyboardShortcutInfo(getString(labelRes), keyCode, modifiers)
}
