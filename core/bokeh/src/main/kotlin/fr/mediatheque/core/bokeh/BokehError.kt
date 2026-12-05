// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.bokeh

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Errors reported by the Bokeh portal or by the transport. */
sealed class BokehError(message: String) : Exception(message) {
    /**
     * The web session expired or was never opened
     * (`Autorisation non spécifiée` / `Jeton d'autorisation invalide`).
     */
    data object Unauthorized : BokehError("Session expired")

    /** Business error returned by the JSON API (`{"error", "message"}`). */
    data class Api(val code: String, val detail: String) : BokehError("$code: $detail")

    /** Unexpected HTTP response (5xx, 404...). */
    data class Http(val status: Int) : BokehError("HTTP $status")

    /** The received content no longer matches the expected format. */
    data class UnexpectedFormat(val detail: String) : BokehError(detail)

    /** The BunkerWeb anti-bot challenge in front of the portal could not be solved. */
    data object ChallengeFailed : BokehError("Anti-bot challenge not solved")

    /**
     * The portal is overloaded: its database turns connections away (`Too many connections`, sent with a 200 status)
     * or the server answers 429/503. Worth retrying a little later.
     */
    data object ServerBusy : BokehError("Portal overloaded")

    companion object {
        private val unauthorizedMessages = setOf("Autorisation non spécifiée", "Jeton d'autorisation invalide")

        /** Messages MySQL sends when it has no connection left, which the portal prints as the whole page. */
        private val serverBusyMarkers = listOf("Too many connections", "max_user_connections")

        /** A real page or JSON answer is longer: only short bodies are looked at, to avoid false positives. */
        private const val SERVER_BUSY_MAX_BODY = 1024

        /** Whether the response says the portal is overloaded rather than giving an answer. */
        fun isServerBusy(status: Int, body: ByteArray): Boolean {
            if (status == 429 || status == 503) return true
            if (body.size >= SERVER_BUSY_MAX_BODY) return false
            val text = body.decodeToString()
            return serverBusyMarkers.any { it in text }
        }

        /** Bokeh error contained in a JSON body, or `null` if it is not one. */
        fun fromJson(body: String): BokehError? {
            val json = try {
                Json.parseToJsonElement(body) as? JsonObject
            } catch (_: SerializationException) {
                null
            } ?: return null
            val error = (json["error"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
            val message = (json["message"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: error
            return if (message in unauthorizedMessages) Unauthorized else Api(error, message)
        }
    }
}
