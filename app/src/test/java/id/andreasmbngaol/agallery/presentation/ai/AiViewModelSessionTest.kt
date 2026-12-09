package id.andreasmbngaol.agallery.presentation.ai

import id.andreasmbngaol.agallery.core.ai.DeviceBenchmark
import id.andreasmbngaol.agallery.domain.model.ai.AiFeature
import id.andreasmbngaol.agallery.domain.model.ai.AiModelId
import id.andreasmbngaol.agallery.domain.model.ai.AutoEnhanceOptions
import id.andreasmbngaol.agallery.domain.model.ai.DeviceCapability
import id.andreasmbngaol.agallery.domain.model.ai.FaceDetectionResult
import id.andreasmbngaol.agallery.domain.model.ai.InstalledModel
import id.andreasmbngaol.agallery.domain.model.ai.ModelCatalog
import id.andreasmbngaol.agallery.domain.model.ai.ModelStatus
import id.andreasmbngaol.agallery.domain.model.settings.AppSettings
import id.andreasmbngaol.agallery.domain.usecase.ai.DetectFacesUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.EnhancePhotoUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.ObserveModelStatusUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.RemoveBackgroundUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.RestoreFacesUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.SaveAutoEnhanceResultUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.SaveBackgroundResultUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.SaveFaceRestoreResultUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.SavePhotoEnhanceResultUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.SaveUpscaleResultUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.AutoEnhanceUseCase
import id.andreasmbngaol.agallery.domain.usecase.ai.UpscaleImageUseCase
import id.andreasmbngaol.agallery.domain.usecase.settings.GetSettingsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Batch 6 regression coverage: every AI tool ViewModel is a single retained
 * instance; [startSession] binds a new photo (resetting state) and keeps the
 * session when the same photo is re-bound.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModelSessionTest {

    private val dispatcher = StandardTestDispatcher()

    private val observeModelStatus: ObserveModelStatusUseCase = mockk()
    private val getSettings: GetSettingsUseCase = mockk()
    private val deviceBenchmark: DeviceBenchmark = mockk()

    // Fake specs with unknown peak memory: the ViewModel then skips its
    // Dispatchers.Default suitability probe, keeping the test scheduler in
    // full control (the probe path itself is covered by the evaluator tests).
    private val fakeSpecA = AiModelId("fake-a")
    private val fakeSpecB = AiModelId("fake-b")
    private val bgSpecs = listOf(fakeSpecA, fakeSpecB)
    private val strongDevice = DeviceCapability(
        totalRamBytes = 16_000_000_000L,
        availRamBytes = 8_000_000_000L,
        isLowRamMemory = false,
        cpuScore = 1.2,
    )

    private fun installedStatus(id: AiModelId) = ModelStatus(
        spec = mockk(relaxed = true) {
            every { this@mockk.id } returns id
            every { this@mockk.estimatedPeakMemoryBytes } returns 0L
        },
        installed = InstalledModel(id, "/data/models/$id.onnx", 1L, 0L),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { getSettings.invoke() } returns flowOf(AppSettings())
        every { observeModelStatus.invoke(any()) } returns flowOf(
            bgSpecs.map { installedStatus(it) },
        )
        every { deviceBenchmark.measure() } returns strongDevice
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun <T> kotlinx.coroutines.test.TestScope.collectInBackground(state: StateFlow<T>) {
        backgroundScope.launch { state.collect {} }
    }

    // ------------------------------------------------------------------
    // BackgroundRemover: full lifecycle (run -> result -> reset on new photo)
    // ------------------------------------------------------------------

    @Test
    fun `background remover binds and resets per session`() = runTest(dispatcher) {
        val vm = BackgroundRemoverViewModel(
            observeModelStatus = observeModelStatus,
            getSettings = getSettings,
            removeBackground = mockk<RemoveBackgroundUseCase>(relaxed = true),
            saveResult = mockk<SaveBackgroundResultUseCase>(relaxed = true),
            deviceBenchmark = deviceBenchmark,
        )
        collectInBackground(vm.uiState)

        vm.startSession("content://a", "a.jpg")
        advanceUntilIdle()
        assertEquals("content://a", vm.uiState.value.sourceUri)
        assertEquals("a.jpg", vm.uiState.value.sourceDisplayName)
        assertEquals(fakeSpecA, vm.uiState.value.selectedModelId)

        // Picking another model is remembered within the session...
        vm.selectModel(fakeSpecB)
        advanceUntilIdle()
        assertEquals(fakeSpecB, vm.uiState.value.selectedModelId)

        // ...but binding a NEW photo resets the selection to the default.
        // (The inference run itself drives android.os.SystemClock/Debug from
        // Dispatchers.Default and is exercised on-device, not on the JVM.)
        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        assertEquals("content://b", vm.uiState.value.sourceUri)
        assertEquals("b.jpg", vm.uiState.value.sourceDisplayName)
        assertEquals(fakeSpecA, vm.uiState.value.selectedModelId)
        assertNull(vm.uiState.value.resultPath)

        // Re-binding the SAME photo keeps session state.
        vm.selectModel(fakeSpecB)
        advanceUntilIdle()
        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        assertEquals(fakeSpecB, vm.uiState.value.selectedModelId)
    }

    // ------------------------------------------------------------------
    // FaceRestore: detection re-runs per new photo, not per instance
    // ------------------------------------------------------------------

    @Test
    fun `face restore re-detects faces for each new photo`() = runTest(dispatcher) {
        val detectFaces: DetectFacesUseCase = mockk()
        coEvery { detectFaces.invoke(any()) } returns FaceDetectionResult.EMPTY

        val vm = FaceRestoreViewModel(
            observeModelStatus = observeModelStatus,
            getSettings = getSettings,
            detectFacesUseCase = detectFaces,
            restoreFaces = mockk<RestoreFacesUseCase>(relaxed = true),
            saveResult = mockk<SaveFaceRestoreResultUseCase>(relaxed = true),
            deviceBenchmark = deviceBenchmark,
        )
        collectInBackground(vm.uiState)

        vm.startSession("content://a", "a.jpg")
        advanceUntilIdle()
        assertEquals("content://a", vm.uiState.value.sourceUri)
        assertTrue(vm.uiState.value.detectionDone)

        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        assertEquals("content://b", vm.uiState.value.sourceUri)
        coVerify(exactly = 1) { detectFaces.invoke("content://a") }
        coVerify(exactly = 1) { detectFaces.invoke("content://b") }

        // Same photo again: no re-detection.
        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        coVerify(exactly = 1) { detectFaces.invoke("content://b") }
    }

    // ------------------------------------------------------------------
    // AutoEnhance: options reset for a new photo
    // ------------------------------------------------------------------

    @Test
    fun `auto enhance resets options for a new photo`() = runTest(dispatcher) {
        val vm = AutoEnhanceViewModel(
            observeModelStatus = observeModelStatus,
            getSettings = getSettings,
            autoEnhance = mockk<AutoEnhanceUseCase>(relaxed = true),
            saveResult = mockk<SaveAutoEnhanceResultUseCase>(relaxed = true),
            deviceBenchmark = deviceBenchmark,
        )
        collectInBackground(vm.uiState)

        vm.startSession("content://a", "a.jpg")
        advanceUntilIdle()
        vm.setFaceRestore(false)
        advanceUntilIdle()
        assertEquals(false, vm.uiState.value.runFaceRestore)

        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        assertEquals("content://b", vm.uiState.value.sourceUri)
        assertEquals(
            AutoEnhanceOptions().runFaceRestore,
            vm.uiState.value.runFaceRestore,
        )
        assertNull(vm.uiState.value.finalPath)
    }

    // ------------------------------------------------------------------
    // Upscale + Enhance: source binding per session
    // ------------------------------------------------------------------

    @Test
    fun `upscale binds source per session`() = runTest(dispatcher) {
        val vm = ImageUpscaleViewModel(
            observeModelStatus = observeModelStatus,
            getSettings = getSettings,
            upscaleImage = mockk<UpscaleImageUseCase>(relaxed = true),
            saveResult = mockk<SaveUpscaleResultUseCase>(relaxed = true),
            deviceBenchmark = deviceBenchmark,
        )
        collectInBackground(vm.uiState)

        assertEquals("", vm.uiState.value.sourceUri)
        vm.startSession("content://a", "a.jpg")
        advanceUntilIdle()
        assertEquals("content://a", vm.uiState.value.sourceUri)
        assertEquals("a.jpg", vm.uiState.value.sourceDisplayName)

        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        assertEquals("content://b", vm.uiState.value.sourceUri)
        assertNull(vm.uiState.value.resultPath)
        assertEquals(false, vm.uiState.value.processing)
    }

    @Test
    fun `photo enhance binds source per session`() = runTest(dispatcher) {
        val vm = PhotoEnhanceViewModel(
            observeModelStatus = observeModelStatus,
            getSettings = getSettings,
            enhancePhoto = mockk<EnhancePhotoUseCase>(relaxed = true),
            saveResult = mockk<SavePhotoEnhanceResultUseCase>(relaxed = true),
            deviceBenchmark = deviceBenchmark,
        )
        collectInBackground(vm.uiState)

        assertEquals("", vm.uiState.value.sourceUri)
        vm.startSession("content://a", "a.jpg")
        advanceUntilIdle()
        assertEquals("content://a", vm.uiState.value.sourceUri)
        assertEquals("a.jpg", vm.uiState.value.sourceDisplayName)

        vm.startSession("content://b", "b.jpg")
        advanceUntilIdle()
        assertEquals("content://b", vm.uiState.value.sourceUri)
        assertNull(vm.uiState.value.resultPath)
        assertEquals(false, vm.uiState.value.processing)
    }
}
