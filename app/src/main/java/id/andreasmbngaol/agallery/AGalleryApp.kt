package id.andreasmbngaol.agallery

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import id.andreasmbngaol.agallery.core.ai.AccelerationConfig
import id.andreasmbngaol.agallery.core.ai.InferenceEngine
import id.andreasmbngaol.agallery.core.di.appModules
import id.andreasmbngaol.agallery.core.image.MediaStoreThumbnailFetcher
import id.andreasmbngaol.agallery.core.image.MediaStoreThumbnailKeyer
import id.andreasmbngaol.agallery.data.work.TrashPurgeWorker
import id.andreasmbngaol.agallery.domain.model.settings.PerformanceMode
import id.andreasmbngaol.agallery.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * The main [Application] class.
 *
 * Implements [SingletonImageLoader.Factory] so that EVERY Coil call (AsyncImage
 * in the grid, telephoto in the viewer) uses the same single ImageLoader — the
 * one that already has [VideoFrameDecoder] registered.
 */
class AGalleryApp : Application(), SingletonImageLoader.Factory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Memory-cache size resolved from the stored [PerformanceMode].
     *
     * Coil builds its ImageLoader on the main thread when the first image is
     * requested (during the first composition), so reading DataStore there with
     * `runBlocking` stalled the first frame. The value is preloaded off the main
     * thread in [onCreate] instead; until it lands, the BALANCED default is used.
     * A mode change already needs a restart to resize the cache, so this does not
     * change behaviour.
     */
    @Volatile
    private var memoryCachePercent: Double = DEFAULT_MEMORY_CACHE_PERCENT

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@AGalleryApp)
            modules(appModules)
        }
        appScope.launch {
            memoryCachePercent = runCatching {
                GlobalContext.get().get<SettingsRepository>()
                    .settings.first().performanceMode
            }.getOrDefault(PerformanceMode.BALANCED).toMemoryCachePercent()
        }
        // Self-heal: if the previous run crashed natively while building an
        // XNNPACK session, permanently fall back to the CPU provider on this
        // device. Must run before any inference (which only happens on user
        // action, so onCreate is safe).
        GlobalContext.get().get<AccelerationConfig>().recoverFromCrashIfNeeded()
        TrashPurgeWorker.schedule(this)
    }

    /**
     * Releases the AI inference engine's warm session cache when the system asks
     * us to trim memory. The cache keeps a model's weights resident between runs
     * so back-to-back Background Removal / Subject Lift gestures skip the ~300ms
     * session rebuild — but a big model (IS-Net ~200MB) should
     * not linger once the app is backgrounded (TRIM_MEMORY_UI_HIDDEN) or the
     * device is under pressure. releaseCache() is a no-op while a run is still in
     * flight. Wrapped in runCatching so trimming can never crash the app.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            runCatching { GlobalContext.get().get<InferenceEngine>().releaseCache() }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching { GlobalContext.get().get<InferenceEngine>().releaseCache() }
    }

    /**
     * The global Coil [ImageLoader]. [VideoFrameDecoder] MUST be registered so
     * video URIs (content://) can be decoded into a single frame to use as the
     * grid cover. Without it, video items fail to decode and render as an empty
     * (black/white) box, while photos keep working.
     *
     * ## Performance tuning
     * - The memory cache is capped at ~25% of the app's RAM: enough for smooth
     *   scrolling without triggering aggressive GC or overheating the device on
     *   galleries with thousands of photos.
     * - The disk cache is enabled so thumbnails don't have to be re-decoded on
     *   every app launch.
     * - The crossfade is shortened (150ms) to keep the animation feeling light.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(MediaStoreThumbnailFetcher.Factory(context.contentResolver))
                add(MediaStoreThumbnailKeyer())
                add(VideoFrameDecoder.Factory())
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, memoryCachePercent)
                    .build()
            }
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(150)
            .build()
    }

    /**
     * Maps the stored [PerformanceMode] to the fraction of RAM Coil may use for
     * its memory cache.
     */
    private fun PerformanceMode.toMemoryCachePercent(): Double = when (this) {
        PerformanceMode.LOW -> 0.20
        PerformanceMode.BALANCED -> 0.30
        PerformanceMode.HIGH -> 0.50
    }

    private companion object {
        /** BALANCED cache size; also used until the stored mode has loaded. */
        const val DEFAULT_MEMORY_CACHE_PERCENT = 0.30
    }
}
