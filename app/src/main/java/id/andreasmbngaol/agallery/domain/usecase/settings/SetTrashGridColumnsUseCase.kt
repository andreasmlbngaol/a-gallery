package id.andreasmbngaol.agallery.domain.usecase.settings

import id.andreasmbngaol.agallery.domain.repository.SettingsRepository

/** Persists the chosen Trash tile column count. */
class SetTrashGridColumnsUseCase(
    private val repository: SettingsRepository,
) {
    suspend operator fun invoke(columns: Int) =
        repository.setTrashGridColumns(columns)
}
