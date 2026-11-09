package edu.bluemoon.apartments.web;

import java.nio.charset.StandardCharsets;

import edu.bluemoon.apartments.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminAccountController {
    private final AuthService authService;

    public AdminAccountController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/admin/account")
    public String showAdminAccount(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        model.addAttribute("adminName", session.getAttribute("userName"));
        model.addAttribute("adminRole", displayRole(session.getAttribute("userRole")));
        model.addAttribute("adminEmail", session.getAttribute("userEmail"));
        model.addAttribute("employeeId", "BM-EMP-00001");
        model.addAttribute("changePasswordForm", new ChangePasswordForm());

        return "admin-account";
    }

    @PostMapping("/admin/account/change-password")
    public String changeAdminPassword(
            @ModelAttribute("changePasswordForm") ChangePasswordForm form,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        String currentPassword = form.getCurrentPassword();
        String newPassword = form.getNewPassword();
        String confirmPassword = form.getConfirmNewPassword();

        if (currentPassword == null || currentPassword.isBlank()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Enter your current password.");
            return "redirect:/admin/account";
        }

        if (!isValidNewPassword(newPassword)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Your new password must be 12–72 UTF-8 bytes and include "
                            + "an uppercase letter, a lowercase letter, a number, "
                            + "and a special character.");
            return "redirect:/admin/account";
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "The new password and confirmation do not match.");
            return "redirect:/admin/account";
        }

        if (newPassword.equals(currentPassword)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Choose a new password different from your current one.");
            return "redirect:/admin/account";
        }

        Object sessionUserId = session.getAttribute("userId");
        long adminId = ((Number) sessionUserId).longValue();

        boolean changed = authService.changePassword(
                adminId,
                currentPassword,
                newPassword);

        if (!changed) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Your current password is incorrect or the account could not be updated.");
            return "redirect:/admin/account";
        }

        session.invalidate();
        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your password was changed. Please sign in again.");

        return "redirect:/admin/login";
    }

    private boolean isAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");
        String role = String.valueOf(userRole);

        return userId instanceof Number
                && ("admin".equalsIgnoreCase(role)
                        || "super_admin".equalsIgnoreCase(role));
    }

    private boolean isValidNewPassword(String password) {
        if (password == null) {
            return false;
        }

        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        return byteLength >= 12
                && byteLength <= 72
                && password.matches("(?s).*\\p{Lu}.*")
                && password.matches("(?s).*\\p{Ll}.*")
                && password.matches("(?s).*\\d.*")
                && password.matches("(?s).*[^\\p{L}\\p{N}].*");
    }

    private String displayRole(Object roleValue) {
        if ("super_admin".equalsIgnoreCase(String.valueOf(roleValue))) {
            return "Super Admin";
        }

        if ("admin".equalsIgnoreCase(String.valueOf(roleValue))) {
            return "Administrator";
        }

        return "Administrator";
    }
}