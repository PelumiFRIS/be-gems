package com.fris.begems.notification.email;

/**
 * Email to a single recipient, published as an application event and sent after commit.
 * {@code html} is an optional richer rendering of {@code text}, for providers/clients that support it.
 */
public record EmailMessage(String toAddress, String toName, String subject, String text, String html) {
}
