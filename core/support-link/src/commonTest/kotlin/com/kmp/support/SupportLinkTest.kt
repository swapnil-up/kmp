package com.kmp.support

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The support link itself.
 *
 * The URL is a build-time property, so a mistake in it is not a crash —
 * it is a link that goes nowhere, or a link that goes somewhere the
 * developer did not intend. These tests check the shape of the value
 * rather than its exact contents, so they hold whichever payment provider
 * is configured.
 */
class SupportLinkTest {

    @Test
    fun `the url is one the app is willing to open`() {
        // The app refuses anything that is not http or https, so a
        // support URL that is anything else would silently do nothing.
        assertTrue(
            SupportLink.url.startsWith("https://") || SupportLink.url.startsWith("http://"),
            "the support URL must be an http or https URL, but was '${SupportLink.url}'",
        )
    }

    @Test
    fun `the url names a host`() {
        val host = SupportLink.url
            .substringAfter("://")
            .substringBefore('/')
            .substringBefore('?')
        assertTrue(host.isNotBlank(), "the support URL must name a host")
        assertTrue(host.contains('.'), "the support URL host must look like a domain, but was '$host'")
    }

    @Test
    fun `the copy is not empty`() {
        // An empty heading or label renders as a card with nothing in it,
        // which looks like a bug rather than a link.
        assertTrue(SupportLink.title.isNotBlank())
        assertTrue(SupportLink.message.isNotBlank())
        assertTrue(SupportLink.actionLabel.isNotBlank())
    }
}
