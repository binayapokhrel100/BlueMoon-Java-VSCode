package edu.bluemoon.apartments.web;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import edu.bluemoon.apartments.data.Payment;
import edu.bluemoon.apartments.data.PaymentDao;
import edu.bluemoon.apartments.data.PaymentMethod;
import edu.bluemoon.apartments.data.PaymentMethodDao;
import edu.bluemoon.apartments.service.BillingChargeService;
import edu.bluemoon.apartments.service.HomeService;
import edu.bluemoon.apartments.service.ResidentNotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/resident/api/payments")
public class ResidentPaymentApiController {
    private static final Set<String> CARD_BRANDS = Set.of(
            "Visa",
            "Mastercard",
            "American Express",
            "Discover",
            "Card");

    private static final Set<String> PAYMENT_TYPES = Set.of(
            "credit_card",
            "debit_card",
            "checking_account");

    private static final BigDecimal CREDIT_CARD_FEE_RATE =
            new BigDecimal("0.03");

    private static final BigDecimal LATE_PAYMENT_FEE =
            new BigDecimal("100.00");

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private final PaymentMethodDao paymentMethodDao;
    private final PaymentDao paymentDao;
    private final HomeService homeService;
    private final ResidentNotificationService notificationService;
    private final BillingChargeService billingChargeService;

    public ResidentPaymentApiController(
            PaymentMethodDao paymentMethodDao,
            PaymentDao paymentDao,
            HomeService homeService,
            ResidentNotificationService notificationService,
            BillingChargeService billingChargeService) {
        this.paymentMethodDao = paymentMethodDao;
        this.paymentDao = paymentDao;
        this.homeService = homeService;
        this.notificationService = notificationService;
        this.billingChargeService = billingChargeService;
    }

    @GetMapping("/methods")
    public ResponseEntity<?> methods(HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        return ResponseEntity.ok(
                paymentMethodDao.findForResident(residentId));
    }

    @PostMapping("/methods")
    public ResponseEntity<?> addMethod(
            @RequestBody AddMethodRequest request,
            HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        if (request == null) {
            return invalidMethodDetails();
        }

        // Requests from the older form default to credit card.
        String methodType = request.methodType() == null
                || request.methodType().isBlank()
                ? "credit_card"
                : request.methodType().trim().toLowerCase(Locale.ROOT);

        if (!PAYMENT_TYPES.contains(methodType)
                || request.lastFour() == null
                || !request.lastFour().matches("\\d{4}")) {
            return invalidMethodDetails();
        }

        boolean checkingAccount =
                "checking_account".equals(methodType);

        String savedMethodName;

        if (checkingAccount) {
            savedMethodName = "Checking Account";
        } else {
            if (request.cardBrand() == null
                    || !CARD_BRANDS.contains(request.cardBrand())
                    || !validCardExpiration(
                            request.expiryMonth(),
                            request.expiryYear())) {
                return invalidMethodDetails();
            }

            savedMethodName = request.cardBrand();
        }

        PaymentMethod saved = paymentMethodDao.addForResident(
                residentId,
                methodType,
                savedMethodName,
                request.lastFour(),
                request.expiryMonth(),
                request.expiryYear(),
                request.defaultMethod());

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/methods/{methodId}/default")
    public ResponseEntity<?> setDefault(
            @PathVariable long methodId,
            HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        if (!paymentMethodDao.setDefault(residentId, methodId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/methods/{methodId}")
    public ResponseEntity<?> deleteMethod(
            @PathVariable long methodId,
            HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        if (!paymentMethodDao.delete(residentId, methodId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/autopay")
    public ResponseEntity<?> setAutopay(
            @RequestBody AutopayRequest request,
            HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        if (request == null || request.enabled() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Choose whether demo autopay is enabled."));
        }

        if (request.enabled()
                && paymentMethodDao
                        .findDefaultForResident(residentId)
                        .isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Add a payment method and set it as default first."));
        }

        paymentDao.setDemoAutopay(residentId, request.enabled());

        return ResponseEntity.ok(Map.of(
                "enabled",
                request.enabled()));
    }

    @GetMapping("/autopay")
    public ResponseEntity<?> getAutopay(HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        return ResponseEntity.ok(Map.of(
                "enabled",
                paymentDao.isDemoAutopayEnabled(residentId)));
    }

    @PostMapping("/demo-charge")
    public ResponseEntity<?> demoCharge(
            @RequestBody DemoChargeRequest request,
            HttpSession session) {
        Long residentId = residentId(session);

        if (residentId == null) {
            return unauthorized();
        }

        if (request == null
                || request.amount() == null
                || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Payment amount must be greater than zero."));
        }

        var lease = homeService.activeLease(residentId).orElse(null);

        if (lease == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "No active lease was found for this account."));
        }

        PaymentMethod method = paymentMethodDao
                .findForResident(residentId, request.methodId())
                .orElse(null);

        if (method == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Choose one of your saved payment methods."));
        }

        LocalDate paymentMonth = YearMonth.now().atDay(1);
        YearMonth currentMonth = YearMonth.from(paymentMonth);

        BigDecimal additionalCharges = billingChargeService
                .chargesForResidentMonth(paymentMonth, residentId)
                .stream()
                .map(charge -> charge.amount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal monthlyBillTotal = lease.getMonthlyRent()
                .add(additionalCharges);

        BigDecimal paidThisMonth = paymentDao
                .findForResident(residentId)
                .stream()
                .filter(payment -> isSuccessfulPayment(payment))
                .filter(payment -> payment.getPaymentMonth() != null)
                .filter(payment -> currentMonth.equals(
                        YearMonth.from(payment.getPaymentMonth())))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingBill = monthlyBillTotal
                .subtract(paidThisMonth)
                .max(BigDecimal.ZERO);

        BigDecimal lateFee = remainingBill.compareTo(BigDecimal.ZERO) > 0
                && LocalDate.now().getDayOfMonth() > 3
                ? LATE_PAYMENT_FEE
                : BigDecimal.ZERO;

        BigDecimal maximumPayment = remainingBill.add(lateFee);

        if (maximumPayment.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "There is no outstanding balance for this month."));
        }

        if (request.amount().compareTo(maximumPayment) > 0) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error",
                    "The payment cannot exceed the current balance of $"
                            + maximumPayment.setScale(2, RoundingMode.HALF_UP)
                            + "."));
        }

        BigDecimal processingFee =
                calculateProcessingFee(method, request.amount());

        BigDecimal totalCharged = request.amount()
                .add(processingFee)
                .setScale(2, RoundingMode.HALF_UP);

        String confirmation = "BM-DEMO-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);

        String paymentMethodLabel =
                paymentMethodLabel(method);

        paymentDao.recordDemoPayment(
                residentId,
                lease.getId(),
                request.amount(),
                processingFee,
                paymentMethodLabel,
                confirmation,
                paymentMonth);

        notificationService.paymentReceived(
                residentId,
                totalCharged,
                paymentMonth,
                confirmation);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "status", "confirmed",
                "confirmationNumber", confirmation,
                "paymentAmount", request.amount(),
                "processingFee", processingFee,
                "totalCharged", totalCharged,
                "message", "Demo payment saved. No card was charged."));
    }

    private BigDecimal calculateProcessingFee(
            PaymentMethod method,
            BigDecimal paymentAmount) {
        String methodType = method.methodType() == null
                ? "credit_card"
                : method.methodType().toLowerCase(Locale.ROOT);

        if ("credit_card".equals(methodType)) {
            return paymentAmount
                    .multiply(CREDIT_CARD_FEE_RATE)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // Debit card and checking account payments have no fee.
        return ZERO;
    }

    private String paymentMethodLabel(PaymentMethod method) {
        String methodType = method.methodType() == null
                ? "credit_card"
                : method.methodType().toLowerCase(Locale.ROOT);

        if ("checking_account".equals(methodType)) {
            return "Checking account •••• " + method.lastFour();
        }

        String label = "debit_card".equals(methodType)
                ? "Debit card"
                : "Credit card";

        return label + " " + method.cardBrand()
                + " •••• " + method.lastFour();
    }

    private boolean isSuccessfulPayment(Payment payment) {
        if (payment.getStatus() == null) {
            return false;
        }

        return "confirmed".equalsIgnoreCase(payment.getStatus())
                || "demo_confirmed".equalsIgnoreCase(payment.getStatus());
    }

    private boolean validCardExpiration(
            Integer expiryMonth,
            Integer expiryYear) {
        if (expiryMonth == null
                || expiryYear == null
                || expiryMonth < 1
                || expiryMonth > 12
                || expiryYear < LocalDate.now().getYear()
                || expiryYear > LocalDate.now().getYear() + 20) {
            return false;
        }

        return expiryYear > LocalDate.now().getYear()
                || expiryMonth >= LocalDate.now().getMonthValue();
    }

    private ResponseEntity<?> invalidMethodDetails() {
        return ResponseEntity.badRequest()
                .body(Map.of(
                        "error",
                        "Enter valid demo payment method details."));
    }

    private Long residentId(HttpSession session) {
        Object id = session.getAttribute("userId");
        Object role = session.getAttribute("userRole");

        if (!(id instanceof Number number)
                || !"resident".equalsIgnoreCase(String.valueOf(role))) {
            return null;
        }

        return number.longValue();
    }

    private ResponseEntity<Map<String, String>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of(
                        "error",
                        "Please sign in with a resident account."));
    }

    public record AddMethodRequest(
            String methodType,
            String cardBrand,
            String lastFour,
            Integer expiryMonth,
            Integer expiryYear,
            boolean defaultMethod) {
    }

    public record DemoChargeRequest(
            long methodId,
            BigDecimal amount) {
    }

    public record AutopayRequest(Boolean enabled) {
    }
}