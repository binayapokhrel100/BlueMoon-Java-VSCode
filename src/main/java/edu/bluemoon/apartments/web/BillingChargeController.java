package edu.bluemoon.apartments.web;

import java.math.BigDecimal;
import java.time.YearMonth;

import edu.bluemoon.apartments.service.BillingChargeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/billing/charges")
public class BillingChargeController {
    private final BillingChargeService billingChargeService;

    public BillingChargeController(BillingChargeService billingChargeService) {
        this.billingChargeService = billingChargeService;
    }

    @GetMapping
    public String showCharges(
            @RequestParam(required = false) String month,
            HttpSession session,
            Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        YearMonth selectedMonth = parseMonth(month);

        model.addAttribute("month", selectedMonth.toString());
        model.addAttribute(
                "charges",
                billingChargeService.chargesForMonth(selectedMonth.atDay(1)));

        return "admin-billing-charges";
    }

    @PostMapping("/save")
    public String saveCharge(
            @RequestParam String month,
            @RequestParam String chargeKey,
            @RequestParam BigDecimal amount,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        YearMonth selectedMonth = parseMonth(month);

        try {
            billingChargeService.updateAmount(
                    selectedMonth.atDay(1),
                    chargeKey,
                    amount);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Charge amount saved.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());
        }

        return "redirect:/admin/billing/charges?month=" + selectedMonth;
    }

    private boolean isAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");
        String role = String.valueOf(userRole);

        return userId instanceof Number
                && ("admin".equalsIgnoreCase(role)
                        || "super_admin".equalsIgnoreCase(role));
    }

    private YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now();
        }

        try {
            return YearMonth.parse(month);
        } catch (RuntimeException exception) {
            return YearMonth.now();
        }
    }
}