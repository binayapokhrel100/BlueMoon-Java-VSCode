package edu.bluemoon.apartments.service;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import edu.bluemoon.apartments.data.Lease;

@Service
public class ResidentAssistantService {
    private static final int MAX_QUESTION_LENGTH = 500;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);

    private final HomeService homeService;

    public ResidentAssistantService(HomeService homeService) {
        this.homeService = homeService;
    }

    public String answer(long residentId, String residentName, String question) {
        if (question == null || question.isBlank()) {
            return "Type a question about your Blue Moon account and I’ll help.";
        }

        if (question.length() > MAX_QUESTION_LENGTH) {
            return "Please keep your question to 500 characters or fewer.";
        }

        String q = normalize(question);
        String firstName = firstName(residentName);

        // Check specific intents before broad ones such as "rent" or "payment".
        if (containsAny(q, "help", "what can you do", "what can i ask")) {
            return """
                    I can look up your lease and rent, recorded payments, maintenance requests, \
                    published announcements, and community news. I can’t make payments, change \
                    your account, or confirm information the app doesn’t record.""";
        }

        if (isGreeting(q)) {
            return "Hi, " + firstName
                    + "! Ask me about your lease, rent, payments, maintenance, or community updates.";
        }

        if (containsAny(q, "password", "sign in", "login", "log in", "security settings")) {
            return "For password and login information, open Security in the resident portal. "
                    + "I can’t see or disclose passwords.";
        }

        if (containsAny(q, "owe", "balance", "overdue", "late fee", "due date",
                "when is rent due", "when is my rent due", "rent due")) {
            return balanceAnswer(residentId);
        }

        if (containsAny(q, "pay rent", "make a payment", "submit a payment",
                "how do i pay", "can i pay rent", "pay my rent")) {
            return "I can’t process payments. Open Payments in the portal to review your "
                    + "recorded payments and available payment options.";
        }

        if (containsAny(q, "payment", "payments", "paid", "receipt", "transaction")) {
            return paymentAnswer(residentId);
        }

        if (containsAny(q, "maintenance", "repair", "technician", "work order",
                "something broken", "fix my", "plumbing", "electrical", "appliance")) {
            return maintenanceAnswer(residentId);
        }

        if (containsAny(q, "announcement", "announcements", "notice", "notices")) {
            return announcementsAnswer();
        }

        if (containsAny(q, "community news", "neighborhood", "nearby",
                "local event", "local events")) {
            return communityNewsAnswer();
        }

        if (containsAny(q, "lease", "rent", "deposit", "apartment", "unit")) {
            return leaseAnswer(residentId);
        }

        if (containsAny(q, "pet", "pets", "vehicle", "vehicles", "profile",
                "contact information", "emergency contact")) {
            return "I can’t look up those profile details yet. Open Profile in the portal "
                    + "to review the information on file.";
        }

        return "I’m not sure which account topic you mean. Try asking about your rent, lease "
                + "end date, latest payment, maintenance status, announcements, or community news.";
    }

    private String balanceAnswer(long residentId) {
        Lease lease = homeService.activeLease(residentId).orElse(null);
        String rent = lease == null
                ? ""
                : " Your active lease lists monthly rent as " + money(read(lease, "monthlyRent")) + ".";

        return "I can’t confirm your current amount due, outstanding balance, late fees, or exact "
                + "rent due date because those details aren’t available in the records I can access."
                + rent
                + " Check Payments or contact property management for the authoritative amount.";
    }

    private String leaseAnswer(long residentId) {
        Lease lease = homeService.activeLease(residentId).orElse(null);

        if (lease == null) {
            return "I couldn’t find an active lease for your account. Please contact property management.";
        }

        Object apartment = homeService.residentApartment(residentId).orElse(null);
        String unit = apartment == null ? "not listed"
                : text(read(apartment, "unitNumber"), "not listed");

        return "Your active lease for apartment " + unit
                + " runs from " + date(read(lease, "startDate"))
                + " to " + date(read(lease, "endDate"))
                + ". Monthly rent is " + money(read(lease, "monthlyRent"))
                + ", and the recorded security deposit is "
                + money(read(lease, "securityDeposit"))
                + ". Open My Lease for more details.";
    }

    private String paymentAnswer(long residentId) {
        List<?> payments = homeService.residentPayments(residentId);

        if (payments == null || payments.isEmpty()) {
            return "I couldn’t find a recorded payment for your account. Open Payments to review your history.";
        }

        Object latest = payments.get(0);
        return "Your latest recorded payment is " + money(read(latest, "amount"))
                + " for " + date(read(latest, "paymentMonth"))
                + ". Its recorded status is " + text(read(latest, "status"), "not recorded")
                + ". Open Payments to view your full history.";
    }

    private String maintenanceAnswer(long residentId) {
        List<?> requests = homeService.residentMaintenanceRequests(residentId);

        if (requests == null || requests.isEmpty()) {
            return "There are no maintenance requests recorded for your account. "
                    + "Open Maintenance to submit a request.";
        }

        StringBuilder reply = new StringBuilder("Your recent maintenance requests:\n");
        int limit = Math.min(requests.size(), 3);

        for (int i = 0; i < limit; i++) {
            Object request = requests.get(i);
            if (i > 0) {
                reply.append('\n');
            }

            reply.append("• ")
                    .append(text(read(request, "requestNumber"), "Request"))
                    .append(" — ")
                    .append(text(read(request, "category"), "Maintenance"))
                    .append(": ")
                    .append(text(read(request, "status"), "Status unavailable"));
        }

        reply.append("\nOpen Maintenance for details or to submit a request.");
        return reply.toString();
    }

    private String announcementsAnswer() {
        List<?> announcements = homeService.announcements();

        if (announcements == null || announcements.isEmpty()) {
            return "There are no published announcements right now.";
        }

        StringBuilder reply = new StringBuilder("Here are the latest announcements:\n");
        int limit = Math.min(announcements.size(), 3);

        for (int i = 0; i < limit; i++) {
            Object announcement = announcements.get(i);
            if (i > 0) {
                reply.append('\n');
            }

            reply.append("• ")
                    .append(text(read(announcement, "title"), "Announcement"))
                    .append(": ")
                    .append(text(read(announcement, "message"), "No details available"));
        }

        reply.append("\nOpen Announcements to see all updates.");
        return reply.toString();
    }

    private String communityNewsAnswer() {
        List<?> news = homeService.communityNews();

        if (news == null || news.isEmpty()) {
            return "There are no active community news items right now.";
        }

        StringBuilder reply = new StringBuilder("Here is the latest community news:\n");
        int limit = Math.min(news.size(), 3);

        for (int i = 0; i < limit; i++) {
            Object item = news.get(i);
            if (i > 0) {
                reply.append('\n');
            }

            reply.append("• ")
                    .append(text(read(item, "title"), "Community update"))
                    .append(": ")
                    .append(text(read(item, "summary"), "No details available"));
        }

        reply.append("\nOpen Community News to see all items.");
        return reply.toString();
    }

    private static String normalize(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replaceAll("[’']", "")
                .replaceAll("[^a-z0-9]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private static boolean containsAny(String question, String... phrases) {
        for (String phrase : phrases) {
            String normalizedPhrase = normalize(phrase);
            String paddedQuestion = " " + question + " ";
            if (paddedQuestion.contains(" " + normalizedPhrase + " ")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isGreeting(String question) {
        return Pattern.compile("^(hi|hello|hey|good morning|good afternoon|good evening)(\\b|\\s).*?$")
                .matcher(question)
                .matches()
                || question.equals("hi")
                || question.equals("hello")
                || question.equals("hey");
    }

    private static String firstName(String name) {
        if (name == null || name.isBlank()) {
            return "there";
        }

        return name.trim().split("\\s+", 2)[0];
    }

    private static String money(Object value) {
        if (value == null) {
            return "not available";
        }

        try {
            BigDecimal amount = value instanceof BigDecimal decimal
                    ? decimal
                    : new BigDecimal(value.toString());
            return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
        } catch (NumberFormatException exception) {
            return "not available";
        }
    }

    private static String date(Object value) {
        if (value == null) {
            return "not recorded";
        }

        if (value instanceof LocalDate localDate) {
            return localDate.format(DATE_FORMAT);
        }

        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toLocalDate().format(DATE_FORMAT);
        }

        String raw = value.toString();
        try {
            return LocalDate.parse(raw.substring(0, 10)).format(DATE_FORMAT);
        } catch (DateTimeParseException | IndexOutOfBoundsException exception) {
            return raw;
        }
    }

    private static String text(Object value, String fallback) {
        if (value == null || value.toString().isBlank()) {
            return fallback;
        }
        return value.toString();
    }

    /*
     * Supports both Java record accessors (monthlyRent()) and JavaBean
     * getters (getMonthlyRent()) so the assistant can read either model style.
     */
    private static Object read(Object target, String property) {
        if (target == null) {
            return null;
        }

        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);

        for (String methodName : List.of(property, "get" + suffix, "is" + suffix)) {
            try {
                Method method = target.getClass().getMethod(methodName);
                return method.invoke(target);
            } catch (ReflectiveOperationException ignored) {
                // Try the next accessor style.
            }
        }

        return null;
    }
}