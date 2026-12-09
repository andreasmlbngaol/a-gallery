package id.andreasmbngaol.agallery.data.mapper

import id.andreasmbngaol.agallery.data.local.prefs.AppSettingsDto
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.DEFAULT_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MAX_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_ALBUM_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.MIN_GRID_COLUMNS
import id.andreasmbngaol.agallery.domain.model.settings.ComponentStyle
import id.andreasmbngaol.agallery.domain.model.settings.EdgeEffectMode
import id.andreasmbngaol.agallery.domain.model.settings.GallerySortOrder
import id.andreasmbngaol.agallery.domain.model.settings.NavigationLayout
import id.andreasmbngaol.agallery.domain.model.settings.PerformanceMode
import id.andreasmbngaol.agallery.domain.model.ai.RemovalQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun `legacy edge effect names migrate to current modes`() {
        assertEquals(
            EdgeEffectMode.BLURRY,
            AppSettingsDto(edgeEffectMode = "FROSTED").toDomain().edgeEffectMode,
        )
        assertEquals(
            EdgeEffectMode.DARKEN,
            AppSettingsDto(edgeEffectMode = "GRADIENT").toDomain().edgeEffectMode,
        )
        assertEquals(
            EdgeEffectMode.OFF,
            AppSettingsDto(edgeEffectMode = "OFF").toDomain().edgeEffectMode,
        )
    }

    @Test
    fun `unknown enum names fall back to defaults`() {
        val settings = AppSettingsDto(
            edgeEffectMode = "SPARKLY",
            componentStyle = "NEON",
            navigationLayout = "DRAWER",
            sortOrder = "OLDEST_FIRST",
            performanceMode = "TURBO",
            liftQuality = "ULTRA",
        ).toDomain()

        assertNull(settings.edgeEffectMode)
        assertNull(settings.componentStyle)
        assertEquals(NavigationLayout.AUTO, settings.navigationLayout)
        assertEquals(GallerySortOrder.DateDesc, settings.sortOrder)
        assertEquals(PerformanceMode.BALANCED, settings.performanceMode)
        assertEquals(RemovalQuality.ECO, settings.liftQuality)
    }

    @Test
    fun `valid enum names are preserved`() {
        val settings = AppSettingsDto(
            componentStyle = ComponentStyle.GLASS.name,
            sortOrder = GallerySortOrder.DateAsc.name,
            performanceMode = PerformanceMode.HIGH.name,
            liftQuality = RemovalQuality.HIGH.name,
        ).toDomain()

        assertEquals(ComponentStyle.GLASS, settings.componentStyle)
        assertEquals(GallerySortOrder.DateAsc, settings.sortOrder)
        assertEquals(PerformanceMode.HIGH, settings.performanceMode)
        assertEquals(RemovalQuality.HIGH, settings.liftQuality)
    }
}
