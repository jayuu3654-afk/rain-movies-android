package com.rainmovies.core

/**
 * Standard error categories across data providers, local storage, and playback.
 */
sealed interface AppError {
    val message: String

    data class Network(override val message: String, val code: Int? = null) : AppError
    data class Offline(override val message: String = "No internet connection") : AppError
    data class Timeout(override val message: String = "Request timed out") : AppError
    data class NotFound(override val message: String = "Content not found") : AppError
    data class Parse(override val message: String = "Failed to parse response") : AppError
    data class Storage(override val message: String = "Local storage error") : AppError
    data class Unknown(override val message: String = "Something went wrong", val cause: Throwable? = null) : AppError
}

/**
 * Functional result wrapper for repositories and provider calls.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    fun getOrNull(): T? = (this as? Success)?.data
    fun errorOrNull(): AppError? = (this as? Failure)?.error
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}

/**
 * Canonical 4-state UI contract required on every RainMoviesAndroid screen.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T, val isRefreshing: Boolean = false) : UiState<T>
    data class Empty(val title: String, val message: String = "", val actionLabel: String? = null) : UiState<Nothing>
    data class Error(val error: AppError, val canRetry: Boolean = true) : UiState<Nothing>
}
