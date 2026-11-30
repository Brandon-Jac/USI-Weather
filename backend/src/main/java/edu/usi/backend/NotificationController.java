
/*
 * NotificationController.java
 *
 * Handles HTTP requests for email subscription
 * registration in the USI Weather App. Receives
 * email addresses and notification preferences
 * from the Angular frontend and passes them to
 * NotificationService for processing. Also provides
 * REST API endpoints for managing email subscriptions.
 *
 * References:
 * Spring Framework MVC Controller Documentation:
 * https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller.html
 *
 * Spring Framework Request Body Documentation:
 * https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestbody.html
 *
 * AI Assistance:
 * OpenAI ChatGPT was used to assist with dependency injection, input validation, 
 * and REST endpoint configuration.
 */


package edu.usi.backend;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "http://localhost:4200")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Receives new email subscription requests
    @PostMapping("/subscribe")
    public ResponseEntity<Map<String, String>> subscribe(
            @Valid @RequestBody SubscriptionRequest request) {

        notificationService.subscribe(request);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "message",
                "If eligible, a confirmation email will be sent."
            ));
    }

    // Confirms ownership of a subscriber's email address
    @PostMapping("/verify")
    public Map<String, String> verify(@RequestBody Map<String, String> request) {
        notificationService.verify(request.get("token"));

        return Map.of(
            "message",
            "Email subscription verified successfully."
        );
    }

    // Removes an email subscription
    @PostMapping("/unsubscribe")
    public Map<String, String> unsubscribe(@RequestBody Map<String, String> request) {

        notificationService.unsubscribe(request.get("token"));

        return Map.of(
            "message",
            "Email subscription removed successfully."
        );
    }
}
