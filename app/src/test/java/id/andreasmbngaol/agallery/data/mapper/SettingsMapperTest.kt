package id.andreasmbngaol.agallery.data.mapper

import id.andreasmbngaol.agallery.data.local.prefs.AppSettingsDto
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_TRASH_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_TRASH_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_GRID_COLUMNS
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsMapperTest {
    @Test
    fun `missing column settings fall back to defaults`() {
        val settings = AppSettingsDto().toDomain()

        assertEquals(DEFAULT_GRID_COLUMNS, settings.gridColumns)
        assertEquals(DEFAULT_ALBUM_GRID_COLUMNS, settings.albumGridColumns)
        assertEquals(DEFAULT_TRASH_GRID_COLUMNS, settings.trashGridColumns)
    }

    @Test
    fun `out of range column settings are clamped`() {
        val settings = AppSettingsDto(
            gridColumns = MAX_GRID_COLUMNS + 5,
            albumGridColumns = MIN_ALBUM_GRID_COLUMNS - 1,
            trashGridColumns = MAX_TRASH_GRID_COLUMNS + 1,
        ).toDomain()

        assertEquals(MAX_GRID_COLUMNS, settings.gridColumns)
        assertEquals(MIN_ALBUM_GRID_COLUMNS, settings.albumGridColumns)
        assertEquals(MAX_TRASH_GRID_COLUMNS, settings.trashGridColumns)
    }

    @Test
    fun `in range column settings are preserved`() {
        val settings = AppSettingsDto(
            gridColumns = MIN_GRID_COLUMNS,
            albumGridColumns = MAX_ALBUM_GRID_COLUMNS,
            trashGridColumns = MAX_TRASH_GRID_COLUMNS,
        ).toDomain()

        assertEquals(MIN_GRID_COLUMNS, settings.gridColumns)
        assertEquals(MAX_ALBUM_GRID_COLUMNS, settings.albumGridColumns)
        assertEquals(MAX_TRASH_GRID_COLUMNS, settings.trashGridColumns)
    }
}
