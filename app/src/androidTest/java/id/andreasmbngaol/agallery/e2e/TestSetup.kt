package id.andreasmbngaol.agallery.e2e

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice

/**
 * Shared setup for instrumented suites: runtime permissions (the app gates
 * on media + all-files access) and a deterministic set of seeded photos in
 * DCIM/Camera so grid/viewer/repository tests do not depend on whatever the
 * emulator happens to contain.
 */
object TestSetup {

    const val SEED_PREFIX = "agallery_test_"
    const val SEED_COUNT = 12

    fun grantAllPermissions(context: Context) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val pkg = context.packageName
        listOf(
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            android.Manifest.permission.READ_EXTERNAL_STORAGE,
        ).forEach { perm ->
            runCatching { instrumentation.uiAutomation.grantRuntimePermission(pkg, perm) }
        }
        runCatching {
            UiDevice.getInstance(instrumentation)
                .executeShellCommand("appops set --uid $pkg MANAGE_EXTERNAL_STORAGE allow")
        }
    }

    /** Inserts [count] synthetic JPEGs into DCIM/Camera (idempotent). */
    fun ensureSeeded(context: Context, count: Int = SEED_COUNT) {
        val resolver = context.contentResolver
        val existing = resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
            arrayOf("$SEED_PREFIX%"),
            null,
        )?.use { it.count } ?: 0
        if (existing >= count) return

        for (i in existing until count) {
            val name = "$SEED_PREFIX${"%02d".format(i)}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("failed to insert seed $name")
            val bitmap = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.rgb(80 + i * 12, 120, 180 - i * 8))
            canvas.drawCircle(160f, 120f, 60f, Paint().apply { color = android.graphics.Color.WHITE })
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            } ?: error("failed to open output for $name")
            bitmap.recycle()
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }
}
