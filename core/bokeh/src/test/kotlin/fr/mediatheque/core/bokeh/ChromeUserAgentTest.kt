// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.bokeh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The strings Chrome 145 sent on Android 17, read on the emulator: the app must send the same, byte for byte. */
class ChromeUserAgentTest {
    @Test
    fun phoneMatchesChrome() {
        assertEquals(
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/145.0.0.0 Mobile Safari/537.36",
            ChromeUserAgent.string(isTablet = false, majorVersion = 145)
        )
    }

    @Test
    fun tabletMatchesChrome() {
        assertEquals(
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/145.0.0.0 Safari/537.36",
            ChromeUserAgent.string(isTablet = true, majorVersion = 145)
        )
    }

    @Test
    fun onlyTheMajorVersionFollowsTheBrowser() {
        assertEquals(146, ChromeUserAgent.majorVersion("146.0.7680.12"))
        assertTrue(ChromeUserAgent.string(isTablet = false, majorVersion = 146).contains("Chrome/146.0.0.0 Mobile"))
        assertNull(ChromeUserAgent.majorVersion(null))
        assertNull(ChromeUserAgent.majorVersion("beta"))
    }

    @Test
    fun thePortalClientSendsChromesByDefault() {
        assertEquals(ChromeUserAgent.string(isTablet = false, ChromeUserAgent.FALLBACK_MAJOR_VERSION), PortalHttpClient.DEFAULT_USER_AGENT)
    }
}
