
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
 * and generating verification and unsubscribe links.s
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
}
