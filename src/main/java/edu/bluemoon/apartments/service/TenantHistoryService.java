package edu.bluemoon.apartments.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

import edu.bluemoon.apartments.data.TenantHistoryDao;
import edu.bluemoon.apartments.data.TenantHistoryEvent;
import edu.bluemoon.apartments.data.TenantHistoryResident;
import org.springframework.stereotype.Service;

@Service
public class TenantHistoryService {
    private final TenantHistoryDao tenantHistoryDao;

    public TenantHistoryService(TenantHistoryDao tenantHistoryDao) {
        this.tenantHistoryDao = tenantHistoryDao;
    }

    public List<TenantHistoryResident> residents() {
        return tenantHistoryDao.findAllResidents();
    }

    public Optional<TenantHistoryResident> resident(long residentId) {
        return tenantHistoryDao.findResident(residentId);
    }

    public List<TenantHistoryEvent> events(long residentId) {
        return tenantHistoryDao.findEvents(residentId);
    }

    public List<TenantHistoryEvent> filterEvents(
            List<TenantHistoryEvent> events,
            String category,
            String search
    ) {
        String selectedCategory = category == null
                ? "all"
                : category.trim();

        String searchText = search == null
                ? ""
                : search.trim().toLowerCase();

        return events.stream()
                .filter(event -> selectedCategory.isBlank()
                        || "all".equalsIgnoreCase(selectedCategory)
                        || event.category().equalsIgnoreCase(selectedCategory))
                .filter(event -> searchText.isBlank()
                        || contains(event.category(), searchText)
                        || contains(event.eventName(), searchText)
                        || contains(event.details(), searchText)
                        || (event.amount() != null
                                && event.amount().toPlainString().contains(searchText)))
                .sorted(Comparator.comparing(
                        TenantHistoryEvent::eventAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .toList();
    }

    public List<String> categories(List<TenantHistoryEvent> events) {
        return events.stream()
                .map(TenantHistoryEvent::category)
                .filter(category -> category != null && !category.isBlank())
                .collect(
                        () -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER),
                        TreeSet::add,
                        TreeSet::addAll
                )
                .stream()
                .toList();
    }

    public long countCategory(List<TenantHistoryEvent> events, String category) {
        return events.stream()
                .filter(event -> event.category().equalsIgnoreCase(category))
                .count();
    }

    public BigDecimal confirmedPaymentsTotal(List<TenantHistoryEvent> events) {
        return events.stream()
                .filter(event -> "Rent Payment".equalsIgnoreCase(event.category()))
                .filter(event -> event.eventName() != null
                        && event.eventName().equalsIgnoreCase("Payment confirmed"))
                .map(TenantHistoryEvent::amount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean contains(String value, String searchText) {
        return value != null && value.toLowerCase().contains(searchText);
    }
}