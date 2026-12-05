// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

/**
 * Shares one in-flight request between the callers that ask for the same thing at the same time, instead of sending
 * it twice: the account home, its sync and the wide window's columns can ask for the loans at the same moment. Nothing
 * is kept once it finishes: the next call fetches again.
 *
 * The request runs in its own scope, so a caller that goes away doesn't cancel it for the others.
 */
internal class SharedRequest<T>(private val scope: CoroutineScope = CoroutineScope(SupervisorJob())) {
    private val lock = Any()
    private var inFlight: Deferred<T>? = null

    suspend fun value(operation: suspend () -> T): T {
        val request = synchronized(lock) {
            inFlight ?: scope.async(start = CoroutineStart.LAZY) { operation() }.also { started ->
                inFlight = started
                started.invokeOnCompletion { synchronized(lock) { if (inFlight === started) inFlight = null } }
                started.start()
            }
        }
        return request.await()
    }
}
