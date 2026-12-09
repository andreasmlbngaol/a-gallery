package id.andreasmbngaol.agallery.domain.model.ai

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelSuitabilityEvaluatorTest {

    private fun spec(tier: ModelTier, peakBytes: Long): AiModelSpec =
        mockk {
            every { this@mockk.tier } returns tier
            every { this@mockk.estimatedPeakMemoryBytes } returns peakBytes
        }

    private fun capability(
        totalRamBytes: Long = 8 * GB,
        availRamBytes: Long = 4 * GB,
        lowRam: Boolean = false,
        cpuScore: Double = 1.0,
    ) = DeviceCapability(
        totalRamBytes = totalRamBytes,
        availRamBytes = availRamBytes,
        isLowRamMemory = lowRam,
        cpuScore = cpuScore,
    )

    private fun rating(tier: ModelTier, peak: Long, cap: DeviceCapability) =
        ModelSuitabilityEvaluator.evaluate(spec(tier, peak), cap).rating

    @Test
    fun `unknown peak memory is always good`() {
        assertEquals(
            ModelSuitability.Rating.GOOD,
            rating(ModelTier.HIGH_QUALITY, 0L, capability(totalRamBytes = 1, availRamBytes = 1, lowRam = true, cpuScore = 0.0)),
        )
    }

    @Test
    fun `peak above safe fraction of total ram is insufficient`() {
        // 6 GB peak on an 8 GB device: safe budget is 55% of 8 GB = 4.4 GB.
        assertEquals(
            ModelSuitability.Rating.INSUFFICIENT_MEMORY,
            rating(ModelTier.BALANCED, 6 * GB, capability()),
        )
    }

    @Test
    fun `peak within safe fraction but above available ram is slow`() {
        assertEquals(
            ModelSuitability.Rating.SLOW,
            rating(ModelTier.BALANCED, 2 * GB, capability(availRamBytes = GB)),
        )
    }

    @Test
    fun `high quality tier on low ram device is insufficient regardless of peak`() {
        assertEquals(
            ModelSuitability.Rating.INSUFFICIENT_MEMORY,
            rating(ModelTier.HIGH_QUALITY, 100L, capability(lowRam = true)),
        )
        // Balanced/light tiers are not blocked by the low-ram rule.
        assertEquals(
            ModelSuitability.Rating.GOOD,
            rating(ModelTier.BALANCED, 100L, capability(lowRam = true)),
        )
    }

    @Test
    fun `slow cpu flags non-light tiers as slow at the boundary`() {
        assertEquals(
            ModelSuitability.Rating.SLOW,
            rating(ModelTier.BALANCED, 100L, capability(cpuScore = 0.7)),
        )
        assertEquals(
            ModelSuitability.Rating.GOOD,
            rating(ModelTier.BALANCED, 100L, capability(cpuScore = 0.71)),
        )
    }

    @Test
    fun `light tier is never cpu-slow`() {
        assertEquals(
            ModelSuitability.Rating.GOOD,
            rating(ModelTier.LIGHT, 100L, capability(cpuScore = 0.0)),
        )
    }

    @Test
    fun `comfortable model on a strong device is good`() {
        assertEquals(
            ModelSuitability.Rating.GOOD,
            rating(ModelTier.HIGH_QUALITY, 512 * MB, capability(totalRamBytes = 12 * GB, availRamBytes = 8 * GB, cpuScore = 1.4)),
        )
    }

    private companion object {
        const val MB = 1_000_000L
        const val GB = 1_000_000_000L
    }
}
