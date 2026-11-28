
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
 */


package edu.usi.backend;

import org.springframework.data.jpa.repository.JpaRepository;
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

}
