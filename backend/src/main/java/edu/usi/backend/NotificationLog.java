/*
 * NotificationLog.java
 *
 * Stores records of weather and construction notification emails
 * submitted by the USI Weather App.
 *
 * References:
 * https://docs.spring.io/spring-data/jpa/reference/
 * https://jakarta.ee/specifications/persistence/
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with the JPA entity,
 * database constraints, and notification tracking.
 */

package edu.usi.backend;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "notification_logs",
    // Prevent duplicate records for the same event and recipient
    uniqueConstraints = @UniqueConstraint(
        name = "uq_notification_event_email",
        columnNames = {"event_key", "recipient_email"}
    )
)
public class NotificationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_key", nullable = false, length = 64)
    private String eventKey;

    @Column(name = "recipient_email", nullable = false, length = 320)
    private String recipientEmail;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private Instant sentAt;

    // Required by JPA when loading records from the database
    protected NotificationLog() {
    }

    // Creates a notification record after successful email submission
    public NotificationLog(
            String eventKey,
            String recipientEmail,
            String category) {

        this.eventKey = eventKey;
        this.recipientEmail = recipientEmail;
        this.category = category;
        this.sentAt = Instant.now();
    }
}
