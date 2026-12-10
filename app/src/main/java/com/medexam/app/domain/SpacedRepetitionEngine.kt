package com.medexam.app.domain

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * SM-2 Spaced Repetition Algorithm tailored for high-retention postgraduate medical revision.
 */
object SpacedRepetitionEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MIN_EASE_FACTOR = 1.3f

    data class SrsUpdateResult(
        val nextEaseFactor: Float,
        val nextIntervalDays: Int,
        val nextRepetitions: Int,
        val nextDueAtMillis: Long,
        val label: String
    )

    fun computeNext(
        easeFactor: Float,
        intervalDays: Int,
        repetitions: Int,
        rating: SrsRating,
        nowMillis: Long = System.currentTimeMillis()
    ): SrsUpdateResult {
        val currentEase = max(MIN_EASE_FACTOR, easeFactor)

        return when (rating) {
            SrsRating.AGAIN -> {
                // Re-learn within the same day (10 minutes)
                SrsUpdateResult(
                    nextEaseFactor = max(MIN_EASE_FACTOR, currentEase - 0.20f),
                    nextIntervalDays = 0,
                    nextRepetitions = 0,
                    nextDueAtMillis = nowMillis + 10L * 60L * 1000L,
                    label = "<1d"
                )
            }
            SrsRating.HARD -> {
                val nextInterval = when {
                    repetitions == 0 -> 1
                    intervalDays <= 1 -> 2
                    else -> max(2, (intervalDays * 1.2f).roundToInt())
                }
                SrsUpdateResult(
                    nextEaseFactor = max(MIN_EASE_FACTOR, currentEase - 0.15f),
                    nextIntervalDays = nextInterval,
                    nextRepetitions = max(1, repetitions),
                    nextDueAtMillis = nowMillis + nextInterval * DAY_MS,
                    label = "${nextInterval}d"
                )
            }
            SrsRating.GOOD -> {
                val nextReps = repetitions + 1
                val nextInterval = when (nextReps) {
                    1 -> 1
                    2 -> 5
                    else -> max(intervalDays + 1, (intervalDays * currentEase).roundToInt())
                }
                SrsUpdateResult(
                    nextEaseFactor = currentEase,
                    nextIntervalDays = nextInterval,
                    nextRepetitions = nextReps,
                    nextDueAtMillis = nowMillis + nextInterval * DAY_MS,
                    label = "${nextInterval}d"
                )
            }
            SrsRating.EASY -> {
                val nextReps = repetitions + 1
                val nextInterval = when (nextReps) {
                    1 -> 4
                    2 -> 12
                    else -> max(intervalDays + 2, (intervalDays * currentEase * 1.3f).roundToInt())
                }
                SrsUpdateResult(
                    nextEaseFactor = currentEase + 0.15f,
                    nextIntervalDays = nextInterval,
                    nextRepetitions = nextReps,
                    nextDueAtMillis = nowMillis + nextInterval * DAY_MS,
                    label = "${nextInterval}d"
                )
            }
        }
    }

    fun previewIntervalLabels(
        easeFactor: Float,
        intervalDays: Int,
        repetitions: Int
    ): Map<SrsRating, String> {
        return SrsRating.entries.associateWith { rating ->
            computeNext(easeFactor, intervalDays, repetitions, rating).label
        }
    }
}
