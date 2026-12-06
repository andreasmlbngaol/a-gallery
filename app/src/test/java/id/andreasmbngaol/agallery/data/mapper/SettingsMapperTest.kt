package id.andreasmbngaol.agallery.data.mapper

import id.andreasmbngaol.agallery.data.local.prefs.AppSettingsDto
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.NavigationLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsMapperTest {
    @Test
    fun `missing column settings fall back to defaults`() {
        val settings = AppSettingsDto().toDomain()

        assertEquals(DEFAULT_GRID_COLUMNS, settings.gridColumns)
        assertEquals(DEFAULT_ALBUM_GRID_COLUMNS, settings.albumGridColumns)
        assertEquals(NavigationLayout.AUTO, settings.navigationLayout)
    }

    @Test
    fun `out of range column settings are clamped`() {
        val settings = AppSettingsDto(
            gridColumns = MAX_GRID_COLUMNS + 5,
            albumGridColumns = MIN_ALBUM_GRID_COLUMNS - 1,
        ).toDomain()

        assertEquals(MAX_GRID_COLUMNS, settings.gridColumns)
        assertEquals(MIN_ALBUM_GRID_COLUMNS, settings.albumGridColumns)
    }

    @Test
    fun `in range column settings are preserved`() {
        val settings = AppSettingsDto(
            gridColumns = MIN_GRID_COLUMNS,
            albumGridColumns = MAX_ALBUM_GRID_COLUMNS,
            navigationLayout = NavigationLayout.NAV_RAIL.name,
        ).toDomain()

        assertEquals(MIN_GRID_COLUMNS, settings.gridColumns)
        assertEquals(MAX_ALBUM_GRID_COLUMNS, settings.albumGridColumns)
        assertEquals(NavigationLayout.NAV_RAIL, settings.navigationLayout)
    }
}
