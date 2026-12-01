
/*
 * Subscriber.java
 *
 * Represents a user subscribed to email notifications
 * for severe weather alerts and campus construction
 * updates. Stores email addresses, notification
 * preferences, verification status, and registration
 * timestamps in the PostgreSQL database. Also stores 
 * hashed verification and unsubscribe tokens.
 *
 * References:
 * Jakarta Persistence Documentation:
 * https://jakarta.ee/specifications/persistence/
 *
 * Spring Data JPA Documentation:
 * https://docs.spring.io/spring-data/jpa/reference/
 *
 * AI Assistance:
 * OpenAI ChatGPT was used to assist with configuring database
 * mappings, managing registration timestamps, the JPA
 * entity, and subscription preferences.
 */


package edu.usi.backend;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

// Database entity
@Entity
@Table(name = "subscribers")
public class Subscriber {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private boolean weatherAlerts;

    @Column(nullable = false)
    private boolean constructionAlerts;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // Required by JPA
    protected Subscriber() {}

    // Creates a new subscriber
    public Subscriber(String email, boolean weatherAlerts, boolean constructionAlerts) {
        this.email = email;
        this.weatherAlerts = weatherAlerts;
        this.constructionAlerts = constructionAlerts;
    }

    // Records when the subscriber was created
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    // Stores a hash of the email verification token
    @Column(length = 64)
    private String verificationTokenHash;

    // Tracks when the verification link expires
    private Instant verificationExpiresAt;

    // Tracks the last verification email sent
    private Instant verificationSentAt;

    // Stores a hash of the unsubscribe token
    @Column(length = 64)
    private String unsubscribeTokenHash;


    // Returns the subscriber's email address
    public String getEmail() {
        return email;
    }

    // Returns whether the email is verified
    public boolean isVerified() {
        return verified;
    }

    // Returns when the last verification email was sent
    public Instant getVerificationSentAt() {
        return verificationSentAt;
    }

    // Stores the verification token and its expiration
    public void setVerificationDetails(String tokenHash, Instant expiresAt, Instant sentAt) {
        this.verificationTokenHash = tokenHash;
        this.verificationExpiresAt = expiresAt;
        this.verificationSentAt = sentAt;
    }

    // Stores the unsubscribe token hash
    public void setUnsubscribeTokenHash(String tokenHash) {
        this.unsubscribeTokenHash = tokenHash;
    }

    // Checks whether a verification link has expired
    public boolean isVerificationExpired() {
        return verificationExpiresAt == null || !Instant.now().isBefore(verificationExpiresAt);
    }

    // Marks the subscription as verified
    public void markVerified() {
        this.verified = true;
        this.verificationTokenHash = null;
        this.verificationExpiresAt = null;
    }

    // Returns the subscriber's database ID
    public Long getId() {
        return id;
    }

    // Returns the subscriber's weather notification preference
    public boolean isWeatherAlerts() {
        return weatherAlerts;
    }

    // Returns the subscriber's construction notification preference
    public boolean isConstructionAlerts() {
        return constructionAlerts;
    }
}
