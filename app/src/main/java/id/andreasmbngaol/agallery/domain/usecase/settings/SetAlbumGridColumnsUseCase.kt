package id.andreasmbngaol.agallery.domain.usecase.settings

import id.andreasmbngaol.agallery.domain.repository.SettingsRepository

/** Persists the chosen album tile column count. */
class SetAlbumGridColumnsUseCase(
    private val repository: SettingsRepository,
) {
    suspend operator fun invoke(columns: Int) =
        repository.setAlbumGridColumns(columns)
}
