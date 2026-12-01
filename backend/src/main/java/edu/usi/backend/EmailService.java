
/*
 * EmailService.java
 *
 * Purpose:
 * Handles outgoing emails for the USI Weather App using the
 * Resend email delivery API. It sends subscription verification emails 
 * containing secure confirmation and unsubscribe links using Spring's
 * RestClient to communicate with Resend over HTTPS.
 *
 * References:
 * https://resend.com/docs/api-reference/emails/send-email
 * https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with integrating the Resend API
 * and generating verification and unsubscribe links.
 */


package edu.usi.backend;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class EmailService {
    private final RestClient client;
    private final String fromEmail;

    public EmailService(
            @Value("${resend.api-key}") String apiKey,
            @Value("${resend.from-email}") String fromEmail) {

        this.fromEmail = fromEmail;

        // Communication with the Resend email API
        this.client = RestClient.builder()
            .baseUrl("https://api.resend.com")
            .defaultHeader("Authorization", "Bearer " + apiKey)
            .build();
    }

    // Sends a confirmation email to a new subscriber
    public void sendVerificationEmail(String email, String verificationUrl, String unsubscribeUrl) {

        String message =
            "Thank you for signing up for USI Weather alerts.\n\n"
            + "Please confirm your subscription using this link:\n"
            + verificationUrl
            + "\n\nThis confirmation link expires in 1 hour.\n\n"
            + "To cancel your subscription request, visit:\n"
            + unsubscribeUrl
            + "\n\nIf you did not request these emails, "
            + "you can ignore this message.";

        client.post()
            .uri("/emails")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of(
                "from", fromEmail,
                "to", List.of(email),
                "subject", "Confirm Your USI Weather Subscription",
                "text", message
            ))
            .retrieve()
            .toBodilessEntity();
    }

    // Sends an automatic weather or construction notification
    public void sendNotificationEmail(Subscriber subscriber, NotificationNotice notice, String unsubscribeUrl) {

        String category = notice.category().equals("WEATHER")
            ? "Weather"
            : "Construction";

        String subject = "USI " + category + " Alert: " + notice.title();

        // Limit the message length for notification emails
        String details = notice.details();
        if (details.length() > 3000) {
            details = details.substring(0, 3000) + "...";
        }

        String message =
            "USI Weather App Notification\n\n"
            + notice.title() + "\n\n"
            + details + "\n\n"
            + (notice.sourceUrl().isBlank()
                ? ""
                : "More information: " + notice.sourceUrl() + "\n\n")
            + "To unsubscribe from notifications, visit:\n"
            + unsubscribeUrl + "\n\n"
            + "This is an automated message from the USI Weather App. "
            + "For emergencies, follow official NWS and university guidance.";

        // Reusing key to help Resend avoid duplicate requests
        String idempotencyKey = "usi-" + notice.eventKey() + "-" + subscriber.getId();

        client.post()
            .uri("/emails")
            .header("Idempotency-Key", idempotencyKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of(
                "from", fromEmail,
                "to", List.of(subscriber.getEmail()),
                "subject", subject,
                "text", message,
                "headers", Map.of(
                    "List-Unsubscribe", "<" + unsubscribeUrl + ">"
                )
            ))
            .retrieve()
            .toBodilessEntity();
    }
}