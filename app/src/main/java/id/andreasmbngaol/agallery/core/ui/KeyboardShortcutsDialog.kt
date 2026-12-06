package id.andreasmbngaol.agallery.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.andreasmbngaol.agallery.R

private data class ShortcutRow(
    val labelRes: Int,
    val keys: String,
)

private data class ShortcutGroup(
    val titleRes: Int,
    val rows: List<ShortcutRow>,
)

private val groups = listOf(
    ShortcutGroup(
        R.string.shortcut_group_general,
        listOf(
            ShortcutRow(R.string.tab_gallery, "Ctrl+1"),
            ShortcutRow(R.string.tab_albums, "Ctrl+2"),
            ShortcutRow(R.string.tab_tools, "Ctrl+3"),
            ShortcutRow(R.string.tab_settings, "Ctrl+4"),
            ShortcutRow(R.string.shortcut_next_tab, "Ctrl+Tab"),
            ShortcutRow(R.string.shortcut_previous_tab, "Ctrl+Shift+Tab"),
            ShortcutRow(R.string.shortcut_show_shortcuts, "F1 / Ctrl+/"),
        ),
    ),
    ShortcutGroup(
        R.string.tab_gallery,
        listOf(
            ShortcutRow(R.string.shortcut_move_focus, "← ↑ → ↓"),
            ShortcutRow(R.string.shortcut_open, "Enter / Space"),
            ShortcutRow(R.string.action_select_all, "Ctrl+A"),
            ShortcutRow(R.string.action_favorite, "F"),
            ShortcutRow(R.string.action_details, "I"),
            ShortcutRow(R.string.action_move_to_trash, "Delete"),
            ShortcutRow(R.string.action_change_sort_order, "S"),
            ShortcutRow(R.string.shortcut_refresh, "R"),
            ShortcutRow(R.string.shortcut_page_down, "PageDown"),
            ShortcutRow(R.string.shortcut_page_up, "PageUp"),
            ShortcutRow(R.string.shortcut_first, "Home"),
            ShortcutRow(R.string.shortcut_last, "End"),
            ShortcutRow(R.string.action_back, "Esc"),
        ),
    ),
    ShortcutGroup(
        R.string.tab_albums,
        listOf(
            ShortcutRow(R.string.shortcut_move_focus, "← ↑ → ↓"),
            ShortcutRow(R.string.shortcut_open, "Enter / Space"),
            ShortcutRow(R.string.shortcut_preview_album, "P"),
            ShortcutRow(R.string.action_back, "Esc"),
        ),
    ),
    ShortcutGroup(
        R.string.shortcut_group_viewer,
        listOf(
            ShortcutRow(R.string.shortcut_previous_photo, "← / PageUp"),
            ShortcutRow(R.string.shortcut_next_photo, "→ / PageDown"),
            ShortcutRow(R.string.shortcut_first, "Home"),
            ShortcutRow(R.string.shortcut_last, "End"),
            ShortcutRow(R.string.shortcut_toggle_controls, "Space"),
            ShortcutRow(R.string.action_favorite, "F"),
            ShortcutRow(R.string.action_details, "I"),
            ShortcutRow(R.string.action_move_to_trash, "Delete"),
            ShortcutRow(R.string.action_back, "Esc"),
        ),
    ),
    ShortcutGroup(
        R.string.trash_title,
        listOf(
            ShortcutRow(R.string.action_select_all, "Ctrl+A"),
            ShortcutRow(R.string.action_restore, "R"),
            ShortcutRow(R.string.action_delete, "Delete"),
            ShortcutRow(R.string.action_back, "Esc"),
        ),
    ),
)

/**
 * In-app keyboard shortcut reference. The system shortcut sheet (Meta + /) is
 * not available on every desktop build, so this dialog is also reachable with
 * F1 or Ctrl+/ and from Settings.
 */
@Composable
fun KeyboardShortcutsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        title = { Text(text = stringResource(R.string.settings_keyboard_shortcuts_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                groups.forEachIndexed { index, group ->
                    if (index > 0) Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(group.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(6.dp))
                    group.rows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(row.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = row.keys,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        modifier = Modifier.widthIn(max = 560.dp),
    )
}
