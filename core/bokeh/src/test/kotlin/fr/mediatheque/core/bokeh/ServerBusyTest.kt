// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.bokeh

import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Cookie
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * An overloaded portal: its database turns connections away and prints MySQL's message as the whole page, with a 200
 * status. A read is tried once more, a form never; and images go out with the portal's cookies.
 */
class ServerBusyTest {
    private val server = MockWebServer()
    private val requests = AtomicInteger()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    private fun client() = PortalHttpClient(baseUrl = server.url("/"), busyRetryDelay = Duration.ZERO)

    private fun route(handler: (RecordedRequest, Int) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = handler(request, requests.incrementAndGet())
        }
    }

    private fun page(body: String, code: Int = 200) =
        MockResponse.Builder().code(code).addHeader("Content-Type", "text/html; charset=utf-8").body(body).build()

    private val tooManyConnections = "SQLSTATE[HY000] [1040] Too many connections"

    @Test
    fun anOverloadedPortalIsRetriedOnceThenReported() = runTest {
        route { _, _ -> page(tooManyConnections) }
        val error = runCatching { client().string(Endpoint.ACCOUNT) }.exceptionOrNull()
        assertEquals(BokehError.ServerBusy, error)
        assertEquals(2, requests.get())
    }

    @Test
    fun theRetryGetsTheAnswerOnceTheSpikeIsOver() = runTest {
        route { _, count -> if (count == 1) page(tooManyConnections) else page("""{"account":{}}""") }
        assertEquals("""{"account":{}}""", client().string(Endpoint.ACCOUNT))
    }

    @Test
    fun aFormIsNotRetried() = runTest {
        route { _, _ -> page(tooManyConnections) }
        val error = runCatching { client().string(Endpoint.login("0012345", "secret", "token")) }.exceptionOrNull()
        assertEquals(BokehError.ServerBusy, error)
        assertEquals(1, requests.get())
    }

    @Test
    fun throttlingStatusesCountAsOverloaded() = runTest {
        route { _, count -> page("", code = if (count == 1) 429 else 503) }
        val error = runCatching { client().string(Endpoint.ACCOUNT) }.exceptionOrNull()
        assertEquals(BokehError.ServerBusy, error)
    }

    @Test
    fun aLongPageMentioningTheMessageIsNotOverloaded() {
        val page = "<html>" + "x".repeat(2000) + "Too many connections</html>"
        assertFalse(BokehError.isServerBusy(200, page.encodeToByteArray()))
        assertTrue(BokehError.isServerBusy(200, tooManyConnections.encodeToByteArray()))
    }

    @Test
    fun imagesShareThePortalCookiesAndUserAgent() {
        route { _, _ -> page("") }
        val client = client()
        val url = server.url("/")
        client.imageClient.cookieJar.saveFromResponse(
            url,
            listOf(Cookie.Builder().name("bunkerweb_clearance").value("ok").domain(url.host).path("/").build())
        )
        client.imageClient.newCall(Request.Builder().url(server.url("/cover.jpg")).build()).execute().close()

        val recorded = server.takeRequest()
        assertTrue(recorded.headers["Cookie"].orEmpty().contains("bunkerweb_clearance=ok"))
        assertEquals(client.userAgent, recorded.headers["User-Agent"])
        // The portal client sees the same cookie: images and pages share one session.
        assertTrue(client.sessionCookies().any { it.name == "bunkerweb_clearance" })
    }
}
