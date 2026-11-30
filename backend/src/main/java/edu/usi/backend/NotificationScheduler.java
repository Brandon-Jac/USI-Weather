
/*
 * NotificationScheduler.java
 *
 * Automates the process of checking for new or updated
 * weather alerts and campus construction notices.
 * Uses Spring Boot scheduling to  retrieve notifications 
 * and forward them to the NotificationDispatcher for email delivery.
 *
 * References:
 * https://docs.spring.io/spring-framework/reference/integration/scheduling.html
 *
 * AI Assistance:
 * OpenAI ChatGPT assisted with implementing scheduled notification 
 * checks and scheduling settings.
 */


package edu.usi.backend;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class NotificationScheduler {
    private static final Logger logger = LoggerFactory.getLogger(NotificationScheduler.class);

    private final AlertNotificationService alertService;
    private final ConstructionNotificationService constructionService;
    private final NotificationDispatcher dispatcher;
    private final boolean enabled;

    public NotificationScheduler(AlertNotificationService alertService,
            ConstructionNotificationService constructionService,
            NotificationDispatcher dispatcher,
            @Value("${notifications.enabled:false}") boolean enabled) {

        this.alertService = alertService;
        this.constructionService = constructionService;
        this.dispatcher = dispatcher;
        this.enabled = enabled;
    }

    // Periodically checks for new or changed notifications
    @Scheduled(fixedDelayString = "${notifications.poll-ms:300000}",
        initialDelayString = "${notifications.initial-delay-ms:60000}"
    )
    public void checkNotifications() {
        // Prevent automatic sending until explicitly enabled
        if (!enabled) {
            return;
        }
        // Check NWS weather alerts
        try {
            dispatcher.deliver(alertService.getNotices());
        } catch (Exception ex) {
            logger.error("Weather notification check failed", ex);
        }

        // Check campus construction notices
        try {
            dispatcher.deliver(constructionService.getNotices());
        } catch (Exception ex) {
            logger.error("Construction notification check failed", ex);
        }
    }
}
