package com.khalil.kilimosmart.features.omnichannel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class AfricasTalkingSmsGateway implements SmsGatewayProvider {

    @Value("${africastalking.username:sandbox}")
    private String atUsername;

    @Value("${africastalking.api-key:}")
    private String atApiKey;

    private final HttpClient httpClient;

    public AfricasTalkingSmsGateway() {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    }

    @Override
    public String getChannelName() {
        return "SMS (Africa's Talking)";
    }

    @Override
    public String dispatchSms(String normalizedPhoneE164, String message) {
        if (atApiKey == null || atApiKey.isBlank()) {
            return "SIMULATED_SANDBOX_DELIVERED";
        }
        try {
            String endpoint = "sandbox".equalsIgnoreCase(atUsername)
                    ? "https://api.sandbox.africastalking.com/version1/messaging"
                    : "https://api.africastalking.com/version1/messaging";

            String form = "username=" + URLEncoder.encode(atUsername, StandardCharsets.UTF_8)
                    + "&to=" + URLEncoder.encode(normalizedPhoneE164, StandardCharsets.UTF_8)
                    + "&message=" + URLEncoder.encode(message, StandardCharsets.UTF_8);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("apiKey", atApiKey.trim())
                    .timeout(Duration.ofSeconds(8))
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.statusCode() < 300
                    ? "AFRICAS_TALKING_SENT (" + resp.statusCode() + ")"
                    : "AFRICAS_TALKING_FALLBACK (" + resp.statusCode() + ")";
        } catch (Exception e) {
            return "SANDBOX_LOCAL_LOGGED (" + e.getClass().getSimpleName() + ")";
        }
    }
}
