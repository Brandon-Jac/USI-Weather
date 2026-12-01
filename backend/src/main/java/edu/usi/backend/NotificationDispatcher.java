
/*
 * NotificationDispatcher.java
 *
 * Manages the delivery of automatic weather and
 * construction notification emails to subscribers.
 * It also uses EmailService to submit notification 
 * emails through Resend and records successful submissions 
 * in the notification history database.
 *
 * References:
 * https://docs.spring.io/spring-framework/reference/core/beans.html
 * https://docs.spring.io/spring-data/jpa/reference/
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with implementing subscriber
 * filtering, email dispatching, and notification logging.
 */


package edu.usi.backend;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationDispatcher {
    private static final Logger logger = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final SubscriberRepository subscriberRepository;
    private final NotificationLogRepository logRepository;
    private final EmailService emailService;
    private final UnsubscribeLinkService unsubscribeLinkService;

    public NotificationDispatcher(SubscriberRepository subscriberRepository,
            NotificationLogRepository logRepository, EmailService emailService,
            UnsubscribeLinkService unsubscribeLinkService) {

        this.subscriberRepository = subscriberRepository;
        this.logRepository = logRepository;
        this.emailService = emailService;
        this.unsubscribeLinkService = unsubscribeLinkService;
    }

    // Sends notices to verified subscribers with matching preferences
    public void deliver(List<NotificationNotice> notices) {

        for (NotificationNotice notice : notices) {
            List<Subscriber> subscribers;

            if (notice.category().equals("WEATHER")) {
                subscribers = subscriberRepository.findByVerifiedTrueAndWeatherAlertsTrue();
            } else if (notice.category().equals("CONSTRUCTION")) {
                subscribers = subscriberRepository.findByVerifiedTrueAndConstructionAlertsTrue();
            } else {
                continue;
            }

            String eventKey = notice.eventKey();

            for (Subscriber subscriber : subscribers) {

                // Skip notifications that are already sent
                if (logRepository.existsByEventKeyAndRecipientEmail(
                        eventKey, subscriber.getEmail())) {
                    continue;
                }

                try {
                    String unsubscribeUrl = unsubscribeLinkService.createUrl(subscriber);

                    // Submit the email to Resend
                    emailService.sendNotificationEmail(
                        subscriber,
                        notice,
                        unsubscribeUrl
                    );

                    // Record API submissions in PostgreSQL
                    logRepository.saveAndFlush(
                        new NotificationLog(
                            eventKey,
                            subscriber.getEmail(),
                            notice.category()
                        )
                    );

                    logger.info(
                        "Submitted {} notification for subscriber {}",
                        notice.category(),
                        subscriber.getId()
                    );

                } catch (Exception ex) {
                    // Continue processing other subscribers if one fails
                    logger.error(
                        "Could not send {} notification to subscriber {}",
                        notice.category(),
                        subscriber.getId(),
                        ex
                    );
                }
            }
        }
    }
}
