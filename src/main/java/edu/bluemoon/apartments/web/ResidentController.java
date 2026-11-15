package edu.bluemoon.apartments.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import edu.bluemoon.apartments.data.ResidentPetDao;
import edu.bluemoon.apartments.service.BillingChargeService;
import edu.bluemoon.apartments.service.HomeService;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ResidentController {
    private final HomeService homeService;
    private final BillingChargeService billingChargeService;
    private final ResidentPetDao residentPetDao;

    public ResidentController(
            HomeService homeService,
            BillingChargeService billingChargeService,
            ResidentPetDao residentPetDao) {
        this.homeService = homeService;
        this.billingChargeService = billingChargeService;
        this.residentPetDao = residentPetDao;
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
        YearMonth billingMonth = YearMonth.now();

        var apartment = homeService.residentApartment(residentId).orElse(null);
        var lease = homeService.activeLease(residentId).orElse(null);
        var billingCharges = billingChargeService.chargesForResidentMonth(
                billingMonth.atDay(1),
                residentId);

        BigDecimal additionalChargesTotal = billingCharges.stream()
                .map(charge -> charge.amount() == null
                        ? BigDecimal.ZERO
                        : charge.amount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal baseRent = lease == null || lease.getMonthlyRent() == null
                ? BigDecimal.ZERO
                : lease.getMonthlyRent();

        BigDecimal monthlyBillTotal = baseRent.add(additionalChargesTotal);

        model.addAttribute("userName", userName);
        model.addAttribute("vehicles", homeService.residentVehicles(residentId));
        model.addAttribute("announcements", homeService.announcements());
        model.addAttribute("apartment", apartment);
        model.addAttribute("lease", lease);
        model.addAttribute("payments", homeService.residentPayments(residentId));
        model.addAttribute(
                "maintenanceRequests",
                homeService.residentMaintenanceRequests(residentId));
        model.addAttribute("pets", homeService.residentPets(residentId));
        model.addAttribute(
                "profile",
                homeService.residentProfile(residentId).orElse(null));

        model.addAttribute("billingMonth", billingMonth.toString());
        model.addAttribute("billingCharges", billingCharges);
        model.addAttribute("baseRent", baseRent);
        model.addAttribute("additionalChargesTotal", additionalChargesTotal);
        model.addAttribute("monthlyBillTotal", monthlyBillTotal);

        return "resident-dashboard";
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

    @PostMapping("/resident/maintenance/{requestId}/reopen")
    public String reopenMaintenanceRequest(
            HttpSession session,
            @PathVariable long requestId,
            RedirectAttributes redirectAttributes) {

        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)
                || !"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/login";
        }

        boolean reopened = homeService.reopenMaintenanceRequest(
                id.longValue(),
                requestId);

        if (reopened) {
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your maintenance request has been reopened.");
        } else {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This request could not be reopened. It may not be completed, "
                            + "or it may not belong to your account.");
        }

        return "redirect:/resident/maintenance";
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

    @PostMapping("/resident/pets")
    public String submitPetApplication(
            HttpSession session,
            @RequestParam String petName,
            @RequestParam String animalType,
            @RequestParam(required = false) String breed,
            @RequestParam(required = false) BigDecimal weightLbs,
            RedirectAttributes redirectAttributes) {

        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)
                || !"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/login";
        }

        var apartment = homeService.residentApartment(id.longValue()).orElse(null);

        if (apartment == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "A pet application requires an assigned apartment.");
            return "redirect:/resident";
        }

        if (!apartment.petsAllowed()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Pets are not allowed in your apartment.");
            return "redirect:/resident";
        }

        if (petName == null || petName.isBlank()
                || animalType == null || animalType.isBlank()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Enter your pet's name and animal type.");
            return "redirect:/resident";
        }

        if (weightLbs != null && weightLbs.signum() <= 0) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Pet weight must be greater than zero.");
            return "redirect:/resident";
        }

        try {
            residentPetDao.createForResident(
                    id.longValue(),
                    petName.trim(),
                    animalType.trim(),
                    breed == null || breed.isBlank() ? null : breed.trim(),
                    weightLbs);
        } catch (DataIntegrityViolationException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "The pet information could not be saved. Check the entered values.");
            return "redirect:/resident";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your pet application was submitted for admin review.");

        return "redirect:/resident";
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
        var apartment = homeService.residentApartment(residentId).orElse(null);
        var charges = billingChargeService.chargesForResidentMonth(
                billingMonth.atDay(1),
                residentId);
        var payments = homeService.residentPayments(residentId);

        BigDecimal additionalChargesTotal = charges.stream()
                .map(charge -> charge.amount() == null
                        ? BigDecimal.ZERO
                        : charge.amount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal baseRent = lease == null || lease.getMonthlyRent() == null
                ? BigDecimal.ZERO
                : lease.getMonthlyRent();

        BigDecimal monthlyBillTotal = baseRent.add(additionalChargesTotal);

        BigDecimal paidThisMonth = payments.stream()
                .filter(payment -> payment.getPaymentMonth() != null)
                .filter(payment -> billingMonth.equals(
                        YearMonth.from(payment.getPaymentMonth())))
                .filter(payment -> payment.getStatus() != null
                        && "confirmed".equalsIgnoreCase(payment.getStatus()))
                .map(payment -> payment.getAmount() == null
                        ? BigDecimal.ZERO
                        : payment.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal amountDueThisMonth = monthlyBillTotal
                .subtract(paidThisMonth)
                .max(BigDecimal.ZERO);

        boolean paidInFull = monthlyBillTotal.compareTo(BigDecimal.ZERO) > 0
                && amountDueThisMonth.compareTo(BigDecimal.ZERO) == 0;

        LocalDate currentDueDate = billingMonth.atDay(3);
        LocalDate nextDueDate = billingMonth.plusMonths(1).atDay(3);

        model.addAttribute("userName", userName);
        model.addAttribute("apartment", apartment);
        model.addAttribute("lease", lease);
        model.addAttribute("payments", payments);
        model.addAttribute("billingMonth", billingMonth.toString());
        model.addAttribute("billingCharges", charges);
        model.addAttribute("baseRent", baseRent);
        model.addAttribute("additionalChargesTotal", additionalChargesTotal);
        model.addAttribute("monthlyBillTotal", monthlyBillTotal);
        model.addAttribute("paidThisMonth", paidThisMonth);
        model.addAttribute("amountDueThisMonth", amountDueThisMonth);
        model.addAttribute("paidInFull", paidInFull);
        model.addAttribute("currentDueDate", currentDueDate.toString());
        model.addAttribute("nextDueDate", nextDueDate.toString());

        return "resident-payments";
    }

    @PostMapping("/resident/profile")
    public String updateProfile(
            HttpSession session,
            @RequestParam String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String secondaryEmail,
            @RequestParam(required = false) String secondaryPhone,
            @RequestParam(required = false) String emergencyContactName,
            @RequestParam(required = false) String emergencyContactPhone,
            @RequestParam String preferredContactMethod,
            RedirectAttributes redirectAttributes) {

        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)
                || !"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/login";
        }

        try {
            homeService.updateResidentProfile(
                    id.longValue(),
                    email,
                    phone,
                    secondaryEmail,
                    secondaryPhone,
                    emergencyContactName,
                    emergencyContactPhone,
                    preferredContactMethod);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your contact information was updated.");
        } catch (DataIntegrityViolationException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "That email address is already being used by another account.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());
        }

        return "redirect:/resident/profile";
    }
}