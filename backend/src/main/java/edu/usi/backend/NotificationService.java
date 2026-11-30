
/*
 * NotificationService.java
 *
 * Handles email subscription features for the
 * USI Weather App. Processes subscription requests,
 * normalizes email addresses, validates notification
 * preferences, prevents duplicate registrations,
 * and saves new subscribers to the PostgreSQL database.
 * Generates secure random tokens for subscription management,
 * and valid verification requests activate subscriptions.
 *
 * References:
 * Spring Framework Transaction Documentation:
 * https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html
 *
 * Spring Data JPA Documentation:
 * https://docs.spring.io/spring-data/jpa/reference/
 *
 * AI Assistance:
 * OpenAI ChatGPT was used to assist with implementing
 * subscription registration, verification, secure 
 * token generation and hashing, and unsubscribe functionality.
 */


package edu.usi.backend;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UnsubscribeLinkService unsubscribeLinkService;
    private final SubscriberRepository subscriberRepository;
    private final EmailService emailService;
    private final String frontendUrl;

    public NotificationService(UnsubscribeLinkService unsubscribeLinkService, 
            SubscriberRepository subscriberRepository, EmailService emailService, 
            @Value("${app.frontend-url}") String frontendUrl) {
        
        this.unsubscribeLinkService = unsubscribeLinkService;
        this.subscriberRepository = subscriberRepository;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    // Registers new email subscriptions and sends verification
    @Transactional
    public void subscribe(SubscriptionRequest request) {

        // Change the email address to lowercase for uniform formatting
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        boolean weatherAlerts = Boolean.TRUE.equals(request.weatherAlerts());

        boolean constructionAlerts = Boolean.TRUE.equals(request.constructionAlerts());

        // Require at least one notification preference
        if (!weatherAlerts && !constructionAlerts) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Select at least one notification type"
            );
        }

        // Check whether the subscriber already exists
        Subscriber subscriber = subscriberRepository
            .findByEmailIgnoreCase(email)
            .orElseGet(() -> new Subscriber(
                email,
                weatherAlerts,
                constructionAlerts
            ));

        // Do not modify an already verified subscription
        if (subscriber.isVerified()) {
            return;
        }

        // Limit repeated verification emails to once every 10 minutes
        Instant now = Instant.now();
        Instant lastSent = subscriber.getVerificationSentAt();

        if (lastSent != null && now.isBefore(lastSent.plus(Duration.ofMinutes(10)))) {
            return;
        }

        // Generate random verification and unsubscribe tokens
        String verificationToken = generateToken();
        String unsubscribeToken = generateToken();

        // Store only the hashes and not the usable tokens
        subscriber.setVerificationDetails(
            hashToken(verificationToken),
            now.plus(Duration.ofHours(1)),
            now
        );

        subscriber.setUnsubscribeTokenHash(
            hashToken(unsubscribeToken)
        );

        // Save the pending subscription in PostgreSQL
        subscriberRepository.saveAndFlush(subscriber);

        // Generate links for the Angular confirmation pages
        String verificationUrl = frontendUrl + "/verify?token=" + verificationToken;

        String unsubscribeUrl = frontendUrl + "/unsubscribe?token=" + unsubscribeToken;

        // Send the subscriber their confirmation email
        emailService.sendVerificationEmail(
            email,
            verificationUrl,
            unsubscribeUrl
        );
    }

    // Verifies an email subscription using its token
    @Transactional
    public void verify(String token) {

        Subscriber subscriber = subscriberRepository
            .findByVerificationTokenHash(hashToken(validateToken(token)))
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired verification link"
            ));

        // Reject expired verification links
        if (subscriber.isVerificationExpired()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired verification link"
            );
        }

        // Activate the subscription
        subscriber.markVerified();
    }

    // Removes a subscription using its unsubscribe token
    @Transactional
    public void unsubscribe(String token) {
        // Support signed unsubscribe links from automatic notification emails
        if (token != null && token.contains(".")) {
            Subscriber subscriber = unsubscribeLinkService.findSubscriber(token);
            subscriberRepository.delete(subscriber);
            return;
        }

        Subscriber subscriber = subscriberRepository
            .findByUnsubscribeTokenHash(hashToken(validateToken(token)))
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid unsubscribe link"
            ));

        // Remove the subscription from PostgreSQL
        subscriberRepository.delete(subscriber);
    }

    // Creates a secure random token
    private String generateToken() {

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);
    }

    // Validates the format of an incoming token
    private String validateToken(String token) {

        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid subscription link"
            );
        }

        return token;
    }

    // Creates a SHA-256 hash for database lookup
    private String hashToken(String token) {

        try {
            MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                "SHA-256 is unavailable",
                ex
            );
        }
    }
}
