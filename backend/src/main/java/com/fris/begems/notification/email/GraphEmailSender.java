package com.fris.begems.notification.email;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Sends mail through Microsoft Graph's HTTP API using a Microsoft 365 mailbox the caller already
 * owns, authenticating via OAuth2 client-credentials. This is an HTTPS call, so — unlike SMTP to
 * the same mailbox — it works on Render's free tier, which blocks outbound SMTP ports. */
public class GraphEmailSender implements EmailSender {

    private final RestClient tokenClient;
    private final RestClient graphClient;
    private final String clientId;
    private final String clientSecret;
    private final String senderAddress;

    private volatile String cachedToken;
    private volatile Instant tokenExpiresAt = Instant.EPOCH;

    public GraphEmailSender(String tenantId, String clientId, String clientSecret, String senderAddress) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.tokenClient = RestClient.builder()
                .baseUrl("https://login.microsoftonline.com/" + tenantId + "/oauth2/v2.0/token")
                .requestFactory(requestFactory)
                .build();
        this.graphClient = RestClient.builder()
                .baseUrl("https://graph.microsoft.com/v1.0")
                .requestFactory(requestFactory)
                .build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.senderAddress = senderAddress;
    }

    @Override
    public void send(EmailMessage message) {
        Map<String, Object> body = Map.of(
                "message", Map.of(
                        "subject", message.subject(),
                        "body", Map.of(
                                "contentType", message.html() != null ? "HTML" : "Text",
                                "content", message.html() != null ? message.html() : message.text()),
                        "toRecipients", List.of(Map.of(
                                "emailAddress", Map.of("address", message.toAddress())))),
                "saveToSentItems", false);
        graphClient.post()
                .uri("/users/{sender}/sendMail", senderAddress)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + accessToken())
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private synchronized String accessToken() {
        if (cachedToken == null || Instant.now().isAfter(tokenExpiresAt)) {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);
            form.add("scope", "https://graph.microsoft.com/.default");
            form.add("grant_type", "client_credentials");
            TokenResponse response = tokenClient.post()
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
            cachedToken = response.accessToken();
            tokenExpiresAt = Instant.now().plusSeconds(response.expiresIn() - 60);
        }
        return cachedToken;
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn) {
    }
}
