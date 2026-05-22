package com.nazrul.nextrack.core.common.result

sealed interface NexResult<out T> {
    data class Success<T>(val data: T) : NexResult<T>
    data class Error(val exception: Throwable) : NexResult<Nothing>
    data object Loading : NexResult<Nothing>
}

sealed class NexException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class DatabaseException(message: String, cause: Throwable? = null) : NexException(message, cause)
    class ValidationException(message: String) : NexException(message)
    class InsufficientFundsException(val available: Double, val required: Double) : 
        NexException("Insufficient funds: required $required but only $available available")
    class NotFoundException(message: String) : NexException(message)
    class ReAuthRequiredException : NexException("Re-authentication required")
}