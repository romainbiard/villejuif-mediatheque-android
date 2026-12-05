// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.data

import fr.mediatheque.core.bokeh.BokehError
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ServerBusyAndSharingTest {
    @Test
    fun theScreenSaysTheSiteIsOverloaded() {
        assertEquals(LoadError.ServerBusy, LoadError.from(BokehError.ServerBusy))
        assertNotEquals(LoadError.SiteUnavailable, LoadError.from(BokehError.ServerBusy))
    }

    @Test
    fun simultaneousCallersShareOneRequest() = runTest {
        val calls = AtomicInteger()
        val release = CompletableDeferred<Unit>()
        val shared = SharedRequest<Int>()
        val operation: suspend () -> Int = {
            calls.incrementAndGet()
            release.await()
            42
        }

        val first = async { shared.value(operation) }
        val second = async { shared.value(operation) }
        yield()
        release.complete(Unit)

        assertEquals(listOf(42, 42), listOf(first, second).awaitAll())
        assertEquals(1, calls.get())
        // Nothing is kept: the next call fetches again.
        assertEquals(42, shared.value(operation))
        assertEquals(2, calls.get())
    }
}
