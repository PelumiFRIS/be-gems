package com.fris.begems.notification.email;

/** Wraps a plain-text email body in a branded HTML shell, for inboxes that render HTML. */
public final class EmailTemplate {

    private static final String NAVY = "#113f6d";
    private static final String NAVY_DARK = "#0a2b4d";
    private static final String GOLD = "#c49b36";
    private static final String TEXT = "#17212e";
    private static final String TEXT_MUTED = "#5c6b7f";
    private static final String BORDER = "#e1e5ec";
    private static final String BACKGROUND = "#f5f6f9";

    private EmailTemplate() {
    }

    /** {@code body} is the message before the "Best regards" sign-off — this template supplies its own footer. */
    public static String render(String heading, String body) {
        StringBuilder content = new StringBuilder();
        for (String paragraph : body.split("\n\n")) {
            String trimmed = paragraph.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                content.append(button(trimmed));
            } else {
                content.append(paragraphTag(trimmed));
            }
        }
        return """
                <!DOCTYPE html>
                <html>
                  <body style="margin:0;padding:32px 16px;background:%s;font-family:-apple-system,Segoe UI,Roboto,Helvetica,Arial,sans-serif;">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid %s;">
                      <tr>
                        <td style="background:linear-gradient(135deg,%s,%s);padding:28px 32px;">
                          <div style="color:#ffffff;font-size:12px;font-weight:600;letter-spacing:.08em;text-transform:uppercase;opacity:.8;margin-bottom:8px;">BE-GEMS</div>
                          <div style="color:#ffffff;font-size:20px;font-weight:600;">%s</div>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:32px;color:%s;font-size:15px;line-height:1.6;">
                          %s
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:18px 32px;border-top:1px solid %s;color:%s;font-size:12px;">
                          This is an automated message from BE-GEMS; please do not reply.
                        </td>
                      </tr>
                    </table>
                  </body>
                </html>
                """.formatted(BACKGROUND, BORDER, NAVY, NAVY_DARK, escape(heading), TEXT, content, BORDER, TEXT_MUTED);
    }

    private static String button(String url) {
        String label = url.endsWith("/login") ? "Sign in to BE-GEMS" : "Open in BE-GEMS";
        String safeUrl = escapeAttribute(url);
        return """
                <div style="margin:4px 0 20px;">
                  <a href="%s" style="display:inline-block;background:%s;color:#17212e;font-weight:600;text-decoration:none;padding:12px 24px;border-radius:8px;font-size:14px;">%s</a>
                </div>
                """.formatted(safeUrl, GOLD, label);
    }

    private static String paragraphTag(String text) {
        return "<p style=\"margin:0 0 16px;\">" + escape(text).replace("\n", "<br/>") + "</p>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String escapeAttribute(String url) {
        return escape(url).replace("\"", "&quot;");
    }
}
