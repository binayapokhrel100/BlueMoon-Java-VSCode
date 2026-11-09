package edu.bluemoon.apartments.service;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RentDueNotificationScheduler {
    private static final ZoneId PROPERTY_TIME_ZONE =
            ZoneId.of("America/Chicago");

    private final ResidentNotificationService notificationService;

    public RentDueNotificationScheduler(
            ResidentNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * Checks daily at 9:00 AM Central.
     * Rent is assumed due on the first of each month, so reminders
     * are created five days before the due date.
     */
    @Scheduled(cron = "0 0 9 * * *", zone = "America/Chicago")
    public void sendRentDueReminders() {
        LocalDate dueDate = LocalDate.now(PROPERTY_TIME_ZONE).plusDays(5);

        if (dueDate.getDayOfMonth() == 1) {
            notificationService.createUpcomingRentReminders(dueDate);
        }
    }
}