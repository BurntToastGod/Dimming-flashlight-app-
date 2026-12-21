package com.lumen.flashlight.domain

import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

data class TorchState(
    val hasFlash: Boolean = false,
    val isOn: Boolean = false,
    val supportsStrength: Boolean = false,
    val maxStrength: Int = 1,
    val strength: Int = 1,
    val error: TorchError? = null,
) {
    val brightnessPercent: Int
        get() = if (supportsStrength) {
            StrengthLevels.toPercent(strength, maxStrength)
        } else {
            100
        }
}

enum class TorchError {
    CAMERA_PERMISSION,
    CAMERA_BUSY,
    CAMERA_UNAVAILABLE,
    CAMERA_ACCESS,
}

enum class TorchTransition {
    NONE,
    ACTIVATED,
    DEACTIVATED,
}

fun torchTransition(previouslyOn: Boolean, currentlyOn: Boolean): TorchTransition = when {
    !previouslyOn && currentlyOn -> TorchTransition.ACTIVATED
    previouslyOn && !currentlyOn -> TorchTransition.DEACTIVATED
    else -> TorchTransition.NONE
}

data class StrengthCapability(
    val supported: Boolean,
    val maximumLevel: Int,
)

object StrengthLevels {
    fun detect(apiLevel: Int, maximumLevel: Int?): StrengthCapability {
        val max = maximumLevel ?: 1
        return StrengthCapability(
            supported = apiLevel >= 33 && max > 1,
            maximumLevel = max.coerceAtLeast(1),
        )
    }

    fun fromPercent(percent: Int, maximumLevel: Int): Int {
        val max = maximumLevel.coerceAtLeast(1)
        val clamped = percent.coerceIn(1, 100)
        return (1 + ((clamped - 1) * (max - 1) / 99f).roundToInt()).coerceIn(1, max)
    }

    fun toPercent(level: Int, maximumLevel: Int): Int {
        val max = maximumLevel.coerceAtLeast(1)
        if (max == 1) return 100
        return (1 + ((level.coerceIn(1, max) - 1) * 99f / (max - 1)).roundToInt())
            .coerceIn(1, 100)
    }
}

data class SosSegment(val isOn: Boolean, val durationMillis: Long)

object SignalPatterns {
    private const val SHORT = 250L
    private const val LONG = 750L
    private const val GAP = 250L
    private const val LETTER_GAP = 750L
    const val REPEAT_PAUSE = 1_000L

    val sos: List<SosSegment> = buildList {
        listOf(
            listOf(SHORT, SHORT, SHORT),
            listOf(LONG, LONG, LONG),
            listOf(SHORT, SHORT, SHORT),
        ).forEach { letter ->
            letter.forEachIndexed { index, duration ->
                add(SosSegment(true, duration))
                if (index < letter.lastIndex) add(SosSegment(false, GAP))
            }
            add(SosSegment(false, LETTER_GAP))
        }
    }

    suspend fun repeatSos(
        setTorch: suspend (Boolean) -> Boolean,
        pause: suspend (Long) -> Unit = { delay(it) },
    ) {
        try {
            while (currentCoroutineContext().isActive) {
                for (segment in sos) {
                    if (!setTorch(segment.isOn)) return
                    pause(segment.durationMillis)
                }
                setTorch(false)
                pause(REPEAT_PAUSE)
            }
        } catch (exception: CancellationException) {
            throw exception
        } finally {
            withContext(NonCancellable) { setTorch(false) }
        }
    }
}

object StrobePattern {
    suspend fun repeat(
        frequency: () -> Int,
        setTorch: suspend (Boolean) -> Boolean,
        pause: suspend (Long) -> Unit = { delay(it) },
    ) {
        try {
            while (currentCoroutineContext().isActive) {
                val halfPeriod = (500L / frequency().coerceIn(1, 12)).coerceAtLeast(35L)
                if (!setTorch(true)) break
                pause(halfPeriod)
                if (!setTorch(false)) break
                pause(halfPeriod)
            }
        } catch (exception: CancellationException) {
            throw exception
        } finally {
            withContext(NonCancellable) { setTorch(false) }
        }
    }
}

enum class ScreenLightColor(val label: String, val hex: Long) {
    WHITE("Pure white", 0xFFFFFFFF),
    WARM_WHITE("Warm white", 0xFFFFE5B4),
    RED("Red", 0xFFFF3333),
    BLUE("Blue", 0xFF448AFF),
    GREEN("Green", 0xFF4CAF50),
    AMBER("Amber", 0xFFFFB300),
}

enum class SignalMode(val label: String) {
    NONE(""),
    STROBE("Strobe"),
    SOS("SOS"),
}

@kotlinx.serialization.Serializable
data class LumenPreset(
    val name: String,
    val brightnessPercent: Int,
    val screenColor: String,
    val strobeFrequency: Int,
)
