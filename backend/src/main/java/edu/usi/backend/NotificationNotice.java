
/*
 * NotificationNotice.java
 *
 * Provides a common data structure for weather and campus
 * construction notifications in the USI Weather App.
 *
 * References:
 * https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/security/MessageDigest.html
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with implementing SHA-256 event keys
 * and organizing shared notification data.
 */


package edu.usi.backend;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

// Email notification representation
public record NotificationNotice(
        String category,
        String sourceId,
        String version,
        String title,
        String details,
        String sourceUrl) {
    
    // Unique identifier for a notice
    public String eventKey() {

        String value = category + "|" + sourceId + "|" + version;

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
