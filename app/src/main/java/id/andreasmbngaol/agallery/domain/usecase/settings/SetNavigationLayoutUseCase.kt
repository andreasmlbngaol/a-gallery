package id.andreasmbngaol.agallery.domain.usecase.settings

import id.andreasmbngaol.agallery.domain.model.settings.NavigationLayout
import id.andreasmbngaol.agallery.domain.repository.SettingsRepository

/** Persists the chosen root navigation style (auto / bottom bar / rail). */
class SetNavigationLayoutUseCase(
    private val repository: SettingsRepository,
) {
    suspend operator fun invoke(layout: NavigationLayout) =
        repository.setNavigationLayout(layout)
}
