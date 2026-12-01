
/*
 * SubscriberRepository.java
 *
 * Provides database access for email subscriptions
 * using Spring Data JPA. Supports saving and retrieving
 * subscriber records as well as verification and unsubscribe functionality.
 *
 * References:
 * Spring Data JPA Documentation:
 * https://docs.spring.io/spring-data/jpa/reference/
 *
 * Spring Data Repository Documentation:
 * https://docs.spring.io/spring-data/jpa/reference/repositories/
 * 
 * AI Assistance:
 * OpenAI ChatGPT assisted with implementing repository
 * query methods for subscription management.
 */


package edu.usi.backend;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriberRepository extends JpaRepository<Subscriber, Long> {
    // Checks whether an email is already registered
    boolean existsByEmailIgnoreCase(String email);

    // Finds a subscriber by email
    Optional<Subscriber> findByEmailIgnoreCase(String email);

    // Finds a subscriber using a verification token hash
    Optional<Subscriber> findByVerificationTokenHash(String tokenHash);

    // Finds a subscriber using an unsubscribe token hash
    Optional<Subscriber> findByUnsubscribeTokenHash(String tokenHash);

    // Finds verified subscribers who requested weather alerts
    List<Subscriber> findByVerifiedTrueAndWeatherAlertsTrue();

    // Finds verified subscribers who requested construction alerts
    List<Subscriber> findByVerifiedTrueAndConstructionAlertsTrue();
}
