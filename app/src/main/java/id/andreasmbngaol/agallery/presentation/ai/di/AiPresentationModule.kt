package id.andreasmbngaol.agallery.presentation.ai.di

import id.andreasmbngaol.agallery.presentation.ai.AiModelsViewModel
import id.andreasmbngaol.agallery.presentation.ai.AutoEnhanceViewModel
import id.andreasmbngaol.agallery.presentation.ai.BackgroundRemoverViewModel
import id.andreasmbngaol.agallery.presentation.ai.FaceRestoreViewModel
import id.andreasmbngaol.agallery.presentation.ai.ImageUpscaleViewModel
import id.andreasmbngaol.agallery.presentation.ai.PhotoEnhanceViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Koin module for the AI presentation layer.
 *
 * The per-photo tool ViewModels take no constructor parameters: each screen
 * resolves a single retained instance under a fixed key and binds the photo
 * via `startSession(uri, displayName)`, so sessions don't accumulate.
 */
val aiPresentationModule = module {
    viewModelOf(::AiModelsViewModel)
    viewModelOf(::BackgroundRemoverViewModel)
    viewModelOf(::ImageUpscaleViewModel)
    viewModelOf(::FaceRestoreViewModel)
    viewModelOf(::PhotoEnhanceViewModel)
    viewModelOf(::AutoEnhanceViewModel)
}
