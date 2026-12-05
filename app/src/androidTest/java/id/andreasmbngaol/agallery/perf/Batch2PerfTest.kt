package id.andreasmbngaol.agallery.perf

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.SingletonImageLoader
import id.andreasmbngaol.agallery.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/**
 * Benchmark for batch 2 (Coil `ImageLoader` construction).
 *
 * Coil builds the ImageLoader lazily, on the thread that requests the first
 * image — i.e. the main thread during the first composition. Before the
 * optimisation that construction ran `runBlocking { settings.first() }`, which
 * read and parsed the DataStore file synchronously.
 *
 * Run this class ALONE so the call below is really the first access in the
 * process; then read the result with `adb logcat -s Batch2Perf`.
 */
@RunWith(AndroidJUnit4::class)
class Batch2PerfTest {

    @Test
    fun imageLoaderFirstAccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val start = SystemClock.elapsedRealtime()
        val loader = SingletonImageLoader.get(context)
        val elapsed = SystemClock.elapsedRealtime() - start

        Log.i(TAG, "PERF|batch2|imageLoaderFirstAccess|ms=$elapsed")
        assertNotNull("SingletonImageLoader.get returned null", loader)
    }

    /**
     * Cost of the exact work the old `newImageLoader()` did synchronously:
     * the first read of the settings DataStore in a fresh process.
     *
     * Run this method ALONE and on the PRE-batch build (whose `onCreate` does
     * not touch DataStore), otherwise the value is already warm.
     */
    @Test
    fun settingsColdRead_duration() {
        runBlocking {
            val repository = GlobalContext.get().get<SettingsRepository>()

            val start = SystemClock.elapsedRealtime()
            repository.settings.first()
            val elapsed = SystemClock.elapsedRealtime() - start

            Log.i(TAG, "PERF|batch2|settingsColdRead|ms=$elapsed")
        }
    }

    private companion object {
        const val TAG = "Batch2Perf"
    }
}
