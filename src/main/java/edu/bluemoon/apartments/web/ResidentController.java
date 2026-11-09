package edu.bluemoon.apartments.web;

import java.math.BigDecimal;
import java.time.YearMonth;

import edu.bluemoon.apartments.service.BillingChargeService;
import edu.bluemoon.apartments.service.HomeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ResidentController {
    private final HomeService homeService;
    private final BillingChargeService billingChargeService;

    public ResidentController(
            HomeService homeService,
            BillingChargeService billingChargeService) {
        this.homeService = homeService;
        this.billingChargeService = billingChargeService;
    }

    @GetMapping("/resident")
    public String dashboard(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();

        model.addAttribute("userName", userName);
        model.addAttribute("vehicles", homeService.residentVehicles(residentId));
        model.addAttribute("announcements", homeService.announcements());
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute("lease", homeService.activeLease(residentId).orElse(null));
        model.addAttribute("payments", homeService.residentPayments(residentId));
        model.addAttribute(
                "maintenanceRequests",
                homeService.residentMaintenanceRequests(residentId));
        model.addAttribute("pets", homeService.residentPets(residentId));
        model.addAttribute(
                "profile",
                homeService.residentProfile(residentId).orElse(null));

        return "resident-dashboard";
    }

    @GetMapping("/resident/payments")
    public String payments(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();
        YearMonth billingMonth = YearMonth.now();

        var lease = homeService.activeLease(residentId).orElse(null);
        var charges = billingChargeService.chargesForMonth(
                billingMonth.atDay(1));

        BigDecimal additionalChargesTotal = charges.stream()
                .map(charge -> charge.amount() == null
                        ? BigDecimal.ZERO
                        : charge.amount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal baseRent = lease == null || lease.getMonthlyRent() == null
                ? BigDecimal.ZERO
                : lease.getMonthlyRent();

        BigDecimal monthlyBillTotal = baseRent.add(additionalChargesTotal);

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute("lease", lease);
        model.addAttribute("payments", homeService.residentPayments(residentId));

        model.addAttribute("billingMonth", billingMonth.toString());
        model.addAttribute("billingCharges", charges);
        model.addAttribute("additionalChargesTotal", additionalChargesTotal);
        model.addAttribute("monthlyBillTotal", monthlyBillTotal);

        return "resident-payments";
    }

    @GetMapping("/resident/maintenance")
    public String maintenance(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute(
                "maintenanceRequests",
                homeService.residentMaintenanceRequests(residentId));

        return "resident-maintenance";
    }

    @GetMapping("/resident/announcements")
    public String announcements(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(id.longValue()).orElse(null));
        model.addAttribute("announcements", homeService.announcements());

        return "resident-announcements";
    }

    @GetMapping("/resident/community")
    public String communityNews(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(id.longValue()).orElse(null));
        model.addAttribute("communityNews", homeService.communityNews());

        return "resident-community";
    }

    @GetMapping("/resident/notifications")
    public String notifications(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute(
                "notifications",
                homeService.residentNotifications(residentId));

        return "resident-notifications";
    }

    @GetMapping("/resident/profile")
    public String profile(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute(
                "lease",
                homeService.activeLease(residentId).orElse(null));
        model.addAttribute(
                "profile",
                homeService.residentProfile(residentId).orElse(null));

        return "resident-profile";
    }

    @GetMapping("/resident/security")
    public String security(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute(
                "loginEvents",
                homeService.residentLoginEvents(residentId));

        return "resident-security";
    }

    @GetMapping("/resident/lease")
    public String lease(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        long residentId = id.longValue();

        model.addAttribute("userName", userName);
        model.addAttribute(
                "apartment",
                homeService.residentApartment(residentId).orElse(null));
        model.addAttribute(
                "lease",
                homeService.activeLease(residentId).orElse(null));

        return "resident-lease";
    }

    @PostMapping("/resident/maintenance")
    public String submitMaintenanceRequest(
            HttpSession session,
            @RequestParam String category,
            @RequestParam(required = false, defaultValue = "") String locationDetail,
            @RequestParam String description,
            @RequestParam String urgency) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)
                || !"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/login";
        }

        homeService.submitMaintenanceRequest(
                id.longValue(),
                category,
                locationDetail,
                description,
                urgency);

        return "redirect:/resident/maintenance";
    }
}