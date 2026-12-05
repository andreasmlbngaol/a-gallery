package id.andreasmbngaol.agallery.perf

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.andreasmbngaol.agallery.presentation.gallery.GalleryViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/**
 * Benchmark for batch 7 (album-detail ViewModel scoping).
 *
 * Nav3 has no per-entry ViewModelStore, so `koinViewModel(key = ...)` stores the
 * VM in the Activity's store for the whole session. This reproduces that store
 * with [ViewModelProvider] and counts how many [GalleryViewModel] instances
 * survive after "opening" [ALBUMS] different albums under each keying scheme:
 *
 * - before: `key = "album_$albumKey"` -> one VM per album;
 * - after: `key = "album_detail"`     -> one VM reused for every album.
 *
 * Read the result with `adb logcat -s Batch7Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch7PerfTest {

    private val store = ViewModelStore()

    @After
    fun tearDown() {
        store.clear()
    }

    @Test
    fun albumDetailViewModelRetention() {
        val provider = provider()

        val perAlbum = (1..ALBUMS).map { i ->
            provider["album_album_$i", GalleryViewModel::class.java]
        }
        val oldInstances = perAlbum.distinctBy { System.identityHashCode(it) }.size
        store.clear()

        val shared = (1..ALBUMS).map {
            provider["album_detail", GalleryViewModel::class.java]
        }
        val newInstances = shared.distinctBy { System.identityHashCode(it) }.size

        perf(
            "albumDetailViewModel",
            "albumsOpened" to ALBUMS,
            "oldInstances" to oldInstances,
            "newInstances" to newInstances,
        )
        assertEquals("old scheme keeps one VM per album", ALBUMS, oldInstances)
        assertEquals("fixed key reuses one VM", 1, newInstances)
    }

    private fun provider(): ViewModelProvider {
        val koin = GlobalContext.get()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                koin.get<GalleryViewModel>() as T
        }
        return ViewModelProvider.create(store, factory)
    }

    private fun perf(name: String, vararg pairs: Pair<String, Any>) {
        val payload = pairs.joinToString("|") { (k, v) -> "$k=$v" }
        Log.i(TAG, "PERF|batch7|$name|$payload")
    }

    private companion object {
        const val TAG = "Batch7Perf"
        const val ALBUMS = 20
    }
}
