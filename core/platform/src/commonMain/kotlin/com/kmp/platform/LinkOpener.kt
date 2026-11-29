package com.kmp.platform

/**
 * Opens a URL in the user's browser.
 *
 * This is the one way an app should hand a link to the user. It is not an
 * in-app browser and it does not track anything: the user leaves the app,
 * the browser takes over, and the app never learns whether the page was
 * useful.
 *
 * A URL that cannot be opened — a malformed one, or a device with no
 * browser — is a no-op rather than a crash. A link is a courtesy, and
 * failing to show it should never take the app down.
 *
 * Only `http` and `https` URLs are opened. Anything else is ignored: an
 * app that opens arbitrary URL schemes from untrusted input is a path to
 * surprising behaviour, and no legitimate support link needs one.
 */
expect fun openUrl(url: String)

/**
 * Whether the URL is one the app is willing to hand to the browser.
 *
 * This lives in shared code so that both platforms agree on what is
 * allowed. If the rule were written twice, the two could drift, and a
 * link that opens on one platform but not the other is a bug that is
 * easy to miss.
 */
internal fun isWebUrl(url: String): Boolean {
    val scheme = url.substringBefore("://", missingDelimiterValue = "").lowercase()
    return scheme == "http" || scheme == "https"
}
