package edu.bluemoon.apartments.web;

import java.util.List;

import edu.bluemoon.apartments.data.AdminPaymentRecord;
import edu.bluemoon.apartments.data.AdminPaymentSummary;
import edu.bluemoon.apartments.service.AdminPaymentService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminPaymentController {
    private final AdminPaymentService adminPaymentService;

    public AdminPaymentController(AdminPaymentService adminPaymentService) {
        this.adminPaymentService = adminPaymentService;
    }

    @GetMapping("/admin/payments")
    public String payments(
            HttpSession session,
            Model model,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "all") String status) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        AdminPaymentSummary summary =
                adminPaymentService.summaryForCurrentMonth();

        List<AdminPaymentRecord> payments =
                adminPaymentService.recentPayments(search, status);

        model.addAttribute("adminName", session.getAttribute("userName"));
        model.addAttribute("summary", summary);
        model.addAttribute("payments", payments);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("currentMonth", adminPaymentService.currentMonthLabel());

        return "admin-payments";
    }

    @GetMapping("/admin/payments/export.csv")
    public ResponseEntity<String> exportPaymentsCsv(
            HttpSession session,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "all") String status) {
        if (!isAdmin(session)) {
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, "/login")
                    .build();
        }

        List<AdminPaymentRecord> payments =
                adminPaymentService.recentPayments(search, status);

        StringBuilder csv = new StringBuilder();
        csv.append("Resident,Email,Amount,Billing Month,Payment Method,Status,")
                .append("Confirmation Number,Paid At (UTC)\r\n");

        for (AdminPaymentRecord payment : payments) {
            appendCsvRow(csv,
                    payment.residentName(),
                    payment.residentEmail(),
                    payment.amount() == null ? "" : payment.amount().toPlainString(),
                    payment.paymentMonth() == null ? "" : payment.paymentMonth().toString(),
                    payment.paymentMethod(),
                    payment.status(),
                    payment.confirmationNumber(),
                    payment.paidAt() == null ? "" : payment.paidAt().toString());
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"blue-moon-payment-records.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.toString());
    }

    private void appendCsvRow(StringBuilder csv, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }

            csv.append('"')
                    .append(values[i] == null
                            ? ""
                            : values[i].replace("\"", "\"\""))
                    .append('"');
        }
        csv.append("\r\n");
    }

    private boolean isAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");
        String role = String.valueOf(userRole);

        return userId instanceof Number
                && ("admin".equalsIgnoreCase(role)
                || "super_admin".equalsIgnoreCase(role));
    }
}