package com.kmp.support

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kmp.platform.openUrl
import com.kmp.theme.SupportDevCard

/**
 * The support link, in one place.
 *
 * Every app shows the same card with the same words and the same
 * destination. The URL is a build-time property, so the payment provider
 * can be changed without touching code, but the wording is here rather
 * than in each app so that no app ends up asking for money in a different
 * voice.
 *
 * The link is a courtesy. It is never shown as a modal, never interrupts
 * what the user is doing, and never blocks a feature behind a donation.
 */
object SupportLink {

    /**
     * Where the link goes.
     *
     * Generated from the `kmp.supportUrl` Gradle property.
     */
    const val url: String = SUPPORT_URL

    /**
     * The heading of the card.
     */
    const val title: String = "Enjoying the app?"

    /**
     * The explanation under the heading.
     *
     * It names no app, because the same card is shown by every app in
     * the family and a card that says "LocalScribe" inside StrideZen
     * would be a bug. An app that wants to name itself passes its own
     * message.
     */
    const val message: String =
        "This app is free and open source. If it is useful to you, " +
            "supporting development keeps it that way."

    /**
     * What the link says it does.
     */
    const val actionLabel: String = "Support development"
}

/**
 * The card an app puts at the bottom of its settings screen.
 *
 * This is a thin wrapper over `SupportDevCard` from `core:ui-theme` that
 * supplies the shared wording and opens the link. An app can use it
 * directly, or use `SupportDevCard` itself when it wants to say something
 * different.
 *
 * @param message The explanation to show. Each app names itself here,
 *   because the shared wording cannot.
 */
@Composable
fun SupportLinkCard(
    modifier: Modifier = Modifier,
    message: String = SupportLink.message,
) {
    SupportDevCard(
        title = SupportLink.title,
        message = message,
        actionLabel = SupportLink.actionLabel,
        onClick = { openUrl(SupportLink.url) },
        modifier = modifier,
    )
}
