package com.kmp.platform

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The rule for which URLs the app will hand to the browser.
 *
 * The check is shared so that Android and iOS agree. These tests pin the
 * behaviour rather than the implementation: what matters is that an
 * `https` link opens and that a link to some other app does not.
 */
class LinkOpenerTest {

    @Test
    fun `http and https urls are allowed`() {
        assertTrue(isWebUrl("https://example.com"))
        assertTrue(isWebUrl("http://example.com"))
        assertTrue(isWebUrl("https://ko-fi.com/someone"))
    }

    @Test
    fun `the scheme check ignores case`() {
        assertTrue(isWebUrl("HTTPS://example.com"))
        assertTrue(isWebUrl("HtTp://example.com"))
    }

    @Test
    fun `other schemes are refused`() {
        // A URL that opens another app is not something the app should
        // hand to the system on the user's behalf.
        assertFalse(isWebUrl("intent://scan#Intent;scheme=zxing;end"))
        assertFalse(isWebUrl("mailto:someone@example.com"))
        assertFalse(isWebUrl("tel:+1234567890"))
        assertFalse(isWebUrl("market://details?id=com.example"))
        assertFalse(isWebUrl("file:///etc/passwd"))
        assertFalse(isWebUrl("javascript:alert(1)"))
    }

    @Test
    fun `a url with no scheme is refused`() {
        assertFalse(isWebUrl(""))
        assertFalse(isWebUrl("example.com"))
        assertFalse(isWebUrl("://example.com"))
        assertFalse(isWebUrl("https:/example.com"))
    }

    @Test
    fun `a url whose scheme is only a prefix is refused`() {
        // "httpsomething://" is a different scheme, not https.
        assertFalse(isWebUrl("httpsomething://example.com"))
        assertFalse(isWebUrl("httpx://example.com"))
    }

    @Test
    fun `the scheme is taken from the part before the first delimiter`() {
        // The scheme is what comes before the first "://", not anything
        // later in the URL. This one is an https URL with a userinfo
        // section, so it is allowed.
        assertTrue(isWebUrl("https://user@evil.com/http://example.com"))
    }
}
