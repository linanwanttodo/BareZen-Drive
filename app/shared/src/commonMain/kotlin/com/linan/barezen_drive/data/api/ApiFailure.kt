package com.linan.barezen_drive.data.api

import com.linan.barezen_drive.core.dto.ErrorCodes
import com.linan.barezen_drive.i18n.I18n

/**
 * Failure type carried by kotlin.Result from every repository/API call.
 * code is the server error envelope code (e.g. NAME_CONFLICT) when the server
 * answered with an HTTP error body, null otherwise. httpStatus is 0 for
 * network/serialization failures and the real status for HTTP errors.
 * [Unauthorized] is used when the refresh flow itself failed with 401/400.
 */
sealed class ApiFailure(message: String) : Exception(message) {
    abstract val code: String?
    abstract val httpStatus: Int

    class Network(message: String) : ApiFailure(message) {
        override val code: String? = null
        override val httpStatus: Int = 0
    }

    class Http(
        override val code: String?,
        message: String,
        override val httpStatus: Int,
    ) : ApiFailure(message)

    class Unauthorized(message: String = "Session expired") : ApiFailure(message) {
        override val code: String? = null
        override val httpStatus: Int = 401
    }
}

/**
 * User-facing text for a failed API call.
 *
 * The server writes its own error messages, and they are Chinese only; showing
 * them verbatim painted Chinese into the English interface. Well-known codes are
 * translated on the client - they are what the UI reacts to anyway - and the
 * server's own wording is kept as the fallback for the long tail (validation
 * messages carry details the client cannot reconstruct). [fallback] is the
 * screen's generic line for a failure with no message at all.
 */
fun Throwable.userMessage(fallback: String): String {
    val strings = I18n.strings
    val mapped = when (this) {
        is ApiFailure.Unauthorized -> strings.errorSessionExpired
        is ApiFailure.Http -> when (code) {
            ErrorCodes.INVALID_CREDENTIALS -> strings.errorInvalidCredentials
            ErrorCodes.USERNAME_TAKEN -> strings.errorUsernameTaken
            ErrorCodes.USERNAME_INVALID -> strings.errorUsernameInvalid
            ErrorCodes.PASSWORD_TOO_SHORT -> strings.errorPasswordTooShort
            ErrorCodes.REGISTRATION_DISABLED -> strings.errorRegistrationDisabled
            ErrorCodes.NOT_FOUND -> strings.errorNotFound
            ErrorCodes.NAME_CONFLICT -> strings.errorNameConflict
            ErrorCodes.FOLDER_INTO_DESCENDANT -> strings.errorFolderIntoDescendant
            ErrorCodes.FILE_TOO_LARGE -> strings.errorFileTooLarge
            ErrorCodes.RATE_LIMITED -> strings.errorRateLimited
            ErrorCodes.FORBIDDEN -> strings.errorForbidden
            ErrorCodes.TOKEN_INVALID, ErrorCodes.TOKEN_EXPIRED -> strings.errorSessionExpired
            ErrorCodes.INTERNAL_ERROR -> strings.errorServer
            else -> null
        }
        else -> null
    }
    return mapped ?: message?.takeIf { it.isNotBlank() } ?: fallback
}
