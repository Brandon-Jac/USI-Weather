
/*
 * ConstructionNotificationService.java
 *
 * Retrieves campus construction notices for the
 * USI Weather App's automatic email notification system.
 *
 * References:
 * https://geojson.org/
 * https://docs.spring.io/spring-framework/reference/core/resources.html
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with extracting construction 
 * notice information and preparing notices for automatic 
 * email notifications.
 */


package edu.usi.backend;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ConstructionNotificationService {
    private final JsonMapper mapper;
    private final Resource noticeFile = new ClassPathResource("construction-notices.json");

    public ConstructionNotificationService(JsonMapper mapper) {
        this.mapper = mapper;
    }

    // Reads construction notices from the local GeoJSON file
    public List<NotificationNotice> getNotices() throws IOException {

        List<NotificationNotice> notices = new ArrayList<>();

        try (InputStream input = noticeFile.getInputStream()) {

            JsonNode root = mapper.readTree(input);
            JsonNode features = root.path("features");

            if (!features.isArray()) {
                throw new IllegalStateException(
                    "Construction data must contain a features array"
                );
            }

            for (JsonNode feature : features) {
                JsonNode properties = feature.path("properties");

                // *Place holder for what might be added to map feature*
                String id = properties.path("id").asText(feature.path("id").asText(""));
                String title = properties.path("title").asText("Campus Construction Notice");
                String description = properties.path("description").asText("");
                String updated = properties.path("updatedAt").asText("");
                String status = properties.path("status").asText("");

                // Ignore notices without stable identifiers
                if (id.isBlank() || updated.isBlank()) {
                    continue;
                }

                // Ignore completed projects
                if (status.equalsIgnoreCase("completed")) {
                    continue;
                }

                String version = updated + "|" + title + "|" + description + "|" + status;

                notices.add(new NotificationNotice(
                    "CONSTRUCTION",
                    id,
                    version,
                    title,
                    description,
                    ""
                ));
            }
        }

        return notices;
    }
}
