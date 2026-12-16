package com.fris.begems.notification.email;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Resend's email API (https://resend.com/docs/api-reference/emails/send-email) — an HTTP API,
 * so it works on Render's free tier, which blocks outbound SMTP ports. */
public class ResendEmailSender implements EmailSender {

    private static final String DEFAULT_BASE_URL = "https://api.resend.com";

    private final RestClient restClient;
    private final String fromAddress;
    private final String fromName;

    public ResendEmailSender(String apiKey, String fromAddress, String fromName) {
        this(DEFAULT_BASE_URL, apiKey, fromAddress, fromName);
    }

    ResendEmailSender(String baseUrl, String apiKey, String fromAddress, String fromName) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    @Override
    public void send(EmailMessage message) {
        Map<String, Object> payload = new HashMap<>(Map.of(
                "from", fromName + " <" + fromAddress + ">",
                "to", List.of(message.toAddress()),
                "subject", message.subject(),
                "text", message.text()));
        if (message.html() != null) {
            payload.put("html", message.html());
        }
        restClient.post()
                .uri("/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}
