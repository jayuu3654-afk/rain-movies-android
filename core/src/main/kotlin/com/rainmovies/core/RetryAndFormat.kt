package com.rainmovies.core

import kotlinx.coroutines.delay
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Safe retry wrapper with exponential backoff for transient network failures.
 */
suspend fun <T> withRetry(
    attempts: Int = 2,
    initialDelayMs: Long = 350L,
    factor: Double = 2.0,
    block: suspend () -> T,
): AppResult<T> {
    var currentDelay = initialDelayMs
    var lastError: Throwable? = null
    repeat(attempts.coerceAtLeast(1)) { index ->
        try {
            return AppResult.Success(block())
        } catch (t: Throwable) {
            lastError = t
            if (index < attempts - 1 && isRetryable(t)) {
                delay(currentDelay)
                currentDelay = (currentDelay * factor).toLong()
            } else {
                return AppResult.Failure(t.toAppError())
            }
        }
    }
    return AppResult.Failure((lastError ?: IllegalStateException("Retry exhausted")).toAppError())
}

private fun isRetryable(t: Throwable): Boolean =
    t is SocketTimeoutException || t is IOException

fun Throwable.toAppError(): AppError = when (this) {
    is UnknownHostException -> AppError.Offline()
    is SocketTimeoutException -> AppError.Timeout()
    is IOException -> AppError.Network(message ?: "Network error")
    is IllegalArgumentException -> AppError.Parse(message ?: "Invalid data")
    else -> AppError.Unknown(message ?: "Unexpected error", this)
}

object FormatUtils {
    fun formatDurationMs(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%d:%02d", minutes, seconds)
        }
    }

    fun progressFraction(progressMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L || progressMs <= 0L) return 0f
        return (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun episodeCode(season: Int, episode: Int): String =
        String.format("S%02dE%02d", season.coerceAtLeast(1), episode.coerceAtLeast(1))
}
