package edu.bluemoon.apartments.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import edu.bluemoon.apartments.data.ResidentNotificationDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResidentNotificationService {
    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy");

    private final ResidentNotificationDao notificationDao;

    public ResidentNotificationService(
            ResidentNotificationDao notificationDao) {
        this.notificationDao = notificationDao;
    }

    @Transactional
    public void paymentReceived(
            long residentId,
            BigDecimal amount,
            LocalDate paymentMonth,
            String confirmationNumber) {
        String title = "Payment received";
        String message = "Your payment of $"
                + amount.toPlainString()
                + " for "
                + paymentMonth.format(MONTH_FORMAT)
                + " was recorded. Confirmation: "
                + confirmationNumber
                + ".";

        notificationDao.addForResident(
                residentId,
                title,
                message,
                "payment_confirmed",
                false);
    }

    @Transactional
    public void maintenanceUpdated(
            long requestId,
            String status,
            String note) {
        notificationDao.addMaintenanceUpdate(requestId, status, note);
    }

    @Transactional
    public void announcementPublished(String title, String message) {
        notificationDao.broadcastToActiveResidents(
                "New announcement: " + title,
                message,
                "announcement",
                true);
    }

    @Transactional
    public void communityNewsPublished(String title, String summary) {
        notificationDao.broadcastToActiveResidents(
                "Community news: " + title,
                summary,
                "community_news",
                false);
    }

    @Transactional
    public int createUpcomingRentReminders(LocalDate dueDate) {
        return notificationDao.createUpcomingRentReminders(dueDate);
    }
}