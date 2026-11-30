package com.grittech.pathfit.data

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.functions.FirebaseFunctionsException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Turns SDK exceptions into short, actionable copy. Raw exception text (host names, gRPC codes,
 * stack-style messages) is never shown to the user; it is logged by callers instead.
 */
object FriendlyErrors {
    const val OFFLINE = "No internet connection. Check your network and try again."
    const val TIMEOUT = "The connection timed out. Check your network and try again."
    const val SERVER = "Something went wrong on our side. Please try again shortly."
    const val GENERIC = "Something went wrong. Please try again."
    const val SESSION = "Your session has expired. Please sign in again."

    /** Sentinel: the user dismissed the Google account chooser. Not an error to display. */
    const val CANCELLED = "__cancelled__"

    fun forSignIn(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> CANCELLED
        is NoCredentialException ->
            "No Google account found on this device. Add one in Settings, then try again."
        is GetCredentialProviderConfigurationException, is GetCredentialUnsupportedException ->
            "Google sign-in isn't available on this device. Update Google Play services and try again."
        is GetCredentialInterruptedException -> "Sign-in was interrupted. Please try again."
        is GetCredentialException -> if (isNetwork(error)) OFFLINE else "We couldn't reach Google. Please try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
        is FirebaseAuthException -> "We couldn't verify your Google account. Please try again."
        else -> forRequest(error)
    }

    fun forRequest(error: Throwable): String {
        if (isNetwork(error)) return if (error is SocketTimeoutException) TIMEOUT else OFFLINE
        if (error is FirebaseFunctionsException) {
            return when (error.code) {
                FirebaseFunctionsException.Code.UNAVAILABLE -> OFFLINE
                FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> TIMEOUT
                FirebaseFunctionsException.Code.UNAUTHENTICATED -> SESSION
                FirebaseFunctionsException.Code.PERMISSION_DENIED -> "You don't have permission to do that."
                FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED ->
                    "Too many requests. Please wait a moment and try again."
                FirebaseFunctionsException.Code.INTERNAL,
                FirebaseFunctionsException.Code.UNKNOWN,
                FirebaseFunctionsException.Code.DATA_LOSS -> SERVER
                else -> error.message?.takeIf(::isUserSafe) ?: GENERIC
            }
        }
        return GENERIC
    }

    private fun isNetwork(error: Throwable): Boolean {
        var cause: Throwable? = error
        var depth = 0
        while (cause != null && depth < 6) {
            if (cause is FirebaseNetworkException || cause is UnknownHostException ||
                cause is SocketTimeoutException || cause is IOException
            ) return true
            cause = cause.cause
            depth++
        }
        return false
    }

    /** Server validation text is fine to show only when it reads like a sentence, not a trace. */
    private fun isUserSafe(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty() || t.length > 140) return false
        val technical = listOf("exception", "error:", "stack", "null", "http", "grpc", "firebase", "://", "ENTITLEMENT_")
        return technical.none { t.contains(it, ignoreCase = true) } && t.any { it == ' ' }
    }
}
