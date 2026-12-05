// Médiathèque
// SPDX-License-Identifier: MIT
// See LICENSE in the project root for the full license text and copyright notice.

package fr.mediatheque.core.data

import android.content.Context
import androidx.webkit.WebViewCompat
import fr.mediatheque.core.bokeh.ChromeUserAgent

/**
 * Chrome's User-Agent on this device: the tablet form from 600 dp, as Chrome decides, and the major version of the
 * system WebView, which ships with Chrome and follows its versions.
 */
internal fun chromeUserAgent(context: Context): String {
    val isTablet = context.resources.configuration.smallestScreenWidthDp >= TABLET_MIN_WIDTH_DP
    val webView = WebViewCompat.getCurrentWebViewPackage(context)?.versionName
    val majorVersion = ChromeUserAgent.majorVersion(webView) ?: ChromeUserAgent.FALLBACK_MAJOR_VERSION
    return ChromeUserAgent.string(isTablet, majorVersion)
}

private const val TABLET_MIN_WIDTH_DP = 600
