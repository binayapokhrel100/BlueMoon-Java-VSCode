package edu.bluemoon.apartments.service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import edu.bluemoon.apartments.data.AdminPaymentDao;
import edu.bluemoon.apartments.data.AdminPaymentRecord;
import edu.bluemoon.apartments.data.AdminPaymentSummary;
import org.springframework.stereotype.Service;

@Service
public class AdminPaymentService {
    private static final ZoneId PROPERTY_TIME_ZONE =
            ZoneId.of("America/Chicago");

    private final AdminPaymentDao adminPaymentDao;

    public AdminPaymentService(AdminPaymentDao adminPaymentDao) {
        this.adminPaymentDao = adminPaymentDao;
    }

    public AdminPaymentSummary summaryForCurrentMonth() {
        YearMonth currentMonth = YearMonth.now(PROPERTY_TIME_ZONE);

        LocalDateTime monthStart = currentMonth
                .atDay(1)
                .atStartOfDay();

        LocalDateTime nextMonthStart = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay();

        return adminPaymentDao.findSummary(monthStart, nextMonthStart);
    }

    public List<AdminPaymentRecord> recentPayments(
            String search,
            String status) {
        String cleanedSearch = search == null ? "" : search.trim();
        String cleanedStatus = status == null ? "all" : status.trim();

        return adminPaymentDao.findRecentPayments().stream()
                .filter(payment -> matchesSearch(payment, cleanedSearch))
                .filter(payment -> matchesStatus(payment, cleanedStatus))
                .toList();
    }

    public String currentMonthLabel() {
        return YearMonth.now(PROPERTY_TIME_ZONE)
                .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US));
    }

    private boolean matchesSearch(
            AdminPaymentRecord payment,
            String search) {
        if (search.isBlank()) {
            return true;
        }

        String query = search.toLowerCase(Locale.ROOT);

        return contains(payment.residentName(), query)
                || contains(payment.residentEmail(), query)
                || contains(payment.confirmationNumber(), query)
                || contains(payment.paymentMethod(), query);
    }

    private boolean matchesStatus(
            AdminPaymentRecord payment,
            String selectedStatus) {
        if (selectedStatus.isBlank()
                || "all".equalsIgnoreCase(selectedStatus)) {
            return true;
        }

        return payment.status() != null
                && payment.status().equalsIgnoreCase(selectedStatus);
    }

    private boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query);
    }
}