// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.bokeh

/**
 * The `User-Agent` Chrome sends on this device, byte for byte: the portal tunes its pages to the browser it
 * recognizes.
 *
 * Measured in Chrome 145 on Android 17 (emulator, phone and tablet window):
 * - phone: `Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/145.0.0.0 Mobile Safari/537.36`
 * - tablet: `Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/145.0.0.0 Safari/537.36`
 *
 * This is Chrome's reduced User-Agent: only the major version follows the browser. The platform (`Android 10; K`),
 * the minor version (`.0.0.0`) and the WebKit tokens are frozen by Chrome: re-measure them if Chrome changes the format.
 */
object ChromeUserAgent {
    /** Chrome's major version when the device's WebView can't be read. */
    const val FALLBACK_MAJOR_VERSION = 145

    fun string(isTablet: Boolean, majorVersion: Int): String {
        val mobile = if (isTablet) "" else "Mobile "
        return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$majorVersion.0.0.0 ${mobile}Safari/537.36"
    }

    /** The major version in a Chrome or WebView version name (`145.0.7632.218`), or `null` if it isn't one. */
    fun majorVersion(versionName: String?): Int? = versionName?.substringBefore('.')?.toIntOrNull()?.takeIf { it > 0 }
}
