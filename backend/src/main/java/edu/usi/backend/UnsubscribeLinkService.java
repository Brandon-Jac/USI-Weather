
/*
 * UnsubscribeLinkService.java
 *
 * Generates and validates secure unsubscribe links
 * for automatic notification emails using HMAC-SHA256 to create 
 * signed unsubscribe tokens.
 *
 * References:
 * https://docs.oracle.com/en/java/javase/21/docs/api/java.base/javax/crypto/Mac.html
 * https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/security/MessageDigest.html
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with implementing signed
 * unsubscribe links ans HMAC-SHA256 token generation.
 */

package edu.usi.backend;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UnsubscribeLinkService {
    private final SubscriberRepository subscriberRepository;
    private final byte[] secret;
    private final String frontendUrl;

    public UnsubscribeLinkService(
            SubscriberRepository subscriberRepository,
            @Value("${notifications.unsubscribe-secret}") String secret,
            @Value("${app.frontend-url}") String frontendUrl) {

        if (secret.length() < 32) {
            throw new IllegalArgumentException(
                "Unsubscribe secret must contain at least 32 characters"
            );
        }

        this.subscriberRepository = subscriberRepository;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    // Creates a signed unsubscribe link for notification emails
    public String createUrl(Subscriber subscriber) {

        String id = subscriber.getId().toString();
        String signature = sign(subscriber);

        return frontendUrl + "/unsubscribe?token=" + id + "." + signature;
    }

    // Validates a signed link and retrieves its subscriber
    public Subscriber findSubscriber(String token) {

        if (token == null || !token.matches("[0-9]+\\.[A-Za-z0-9_-]{43}")) {
            throw invalidLink();
        }

        String[] parts = token.split("\\.", 2);

        long id;
        try {
            id = Long.parseLong(parts[0]);
        } catch (NumberFormatException ex) {
            throw invalidLink();
        }

        Subscriber subscriber = subscriberRepository.findById(id).orElseThrow(this::invalidLink);
        byte[] expected = sign(subscriber).getBytes(StandardCharsets.US_ASCII);
        byte[] supplied = parts[1].getBytes(StandardCharsets.US_ASCII);

        if (!MessageDigest.isEqual(expected, supplied)) {
            throw invalidLink();
        }

        return subscriber;
    }

    // Signs a subscriber ID and email using HMAC-SHA256
    private String sign(Subscriber subscriber) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(secret, "HmacSHA256"));

            String payload = subscriber.getId()
                + ":"
                + subscriber.getEmail().toLowerCase(Locale.ROOT);

            byte[] signature = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));

            return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(signature);

        } catch (Exception ex) {
            throw new IllegalStateException(
                "Could not generate unsubscribe signature",
                ex
            );
        }
    }

    private ResponseStatusException invalidLink() {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Invalid unsubscribe link"
        );
    }
}
