
/*
 * NotificationLogRepository.java
 *
 * Provides database access for previously submitted
 * weather and construction notification emails using
 * Spring Data JPA to check whether a specific
 * notification has already been submitted to a subscriber.
 *
 * References:
 * https://docs.spring.io/spring-data/jpa/reference/
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with implementing the
 * repository interface.
 */


package edu.usi.backend;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    // Checks whether an email was already sent for a notice
    boolean existsByEventKeyAndRecipientEmail(
        String eventKey,
        String recipientEmail
    );
}
