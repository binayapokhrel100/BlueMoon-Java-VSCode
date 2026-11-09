package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SecurityController {

    private final AuthService authService;

    public SecurityController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/resident/security/password")
    public String changeResidentPassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        return changePassword(
                "resident",
                "/resident/security",
                currentPassword,
                newPassword,
                confirmPassword,
                session,
                redirectAttributes);
    }

    @PostMapping("/administrator/account/password")
    public String changeAdministratorPassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        return changePassword(
                "admin",
                "/administrator/account",
                currentPassword,
                newPassword,
                confirmPassword,
                session,
                redirectAttributes);
    }

    private String changePassword(
            String requiredRole,
            String redirectPath,
            String currentPassword,
            String newPassword,
            String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return "redirect:/login";
        }

        if (!requiredRole.equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        if (newPassword.length() < 8) {
            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "Your new password must be at least 8 characters.");
            return "redirect:" + redirectPath;
        }

        if (newPassword.length() > 64) {
            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "Your new password must be 64 characters or fewer.");
            return "redirect:" + redirectPath;
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "The new password and confirmation do not match.");
            return "redirect:" + redirectPath;
        }

        boolean changed = authService.changePassword(
                id.longValue(),
                currentPassword,
                newPassword);

        if (!changed) {
            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "The current password is incorrect. Please try again.");
            return "redirect:" + redirectPath;
        }

        redirectAttributes.addFlashAttribute(
                "passwordSuccess",
                "Your password has been changed.");

        return "redirect:" + redirectPath;
    }
}