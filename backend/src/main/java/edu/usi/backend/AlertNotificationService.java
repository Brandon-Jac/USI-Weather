
/*
 * AlertNotificationService.java
 *
 * Retrieves active NWS weather alerts for
 * the University of Southern Indiana campus.
 * Processes all active alerts and converts them 
 * into NotificationNotice records for email delivery.
 *
 * References:
 * https://www.weather.gov/documentation/services-web-api
 * https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with converting weather
 * alerts into notifications for the email system.
 */


package edu.usi.backend;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

@Service
public class AlertNotificationService {
    private final RestClient client;

    public AlertNotificationService() {

        // Uses the same USI location as the weather endpoints
        this.client = RestClient.builder()
            .baseUrl("https://api.weather.gov")
            .defaultHeader(
                "User-Agent",
                "USIWeatherApp/1.0 (hpmoffatt@eagles.usi.edu)"
            )
            .defaultHeader("Accept", "application/geo+json")
            .build();
    }

    // Retrieves seevre weather alerts for the USI campus
    public List<NotificationNotice> getNotices() {

        JsonNode response = client.get()
            .uri("/alerts/active?point=37.9625,-87.6775")
            .retrieve()
            .body(JsonNode.class);

        if (response == null || !response.path("features").isArray()) {
            throw new IllegalStateException(
                "Invalid response from the NWS alerts API"
            );
        }

        List<NotificationNotice> notices = new ArrayList<>();

        for (JsonNode feature : response.path("features")) {
            JsonNode properties = feature.path("properties");

            String severity = properties.path("severity").asText("");
            String id = properties.path("id").asText(feature.path("id").asText(""));

            if (id.isBlank()) {
                continue;
            }

            String title = properties.path("headline").asText("");
            if (title.isBlank()) {
                title = properties.path("event").asText("Weather Alert");
            }

            String description = properties.path("description").asText("");
            String instructions = properties.path("instruction").asText("");

            // Include the alert's revisions
            String version = properties.path("sent").asText("")
                + "|" + severity
                + "|" + title
                + "|" + description
                + "|" + instructions;

            notices.add(new NotificationNotice(
                "WEATHER",
                id,
                version,
                title,
                description + "\n\n" + instructions,
                "https://www.weather.gov/"
            ));
        }

        return notices;
    }
}
