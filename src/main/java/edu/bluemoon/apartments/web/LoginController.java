package edu.bluemoon.apartments.web;

import java.time.Duration;

import edu.bluemoon.apartments.data.ResidentAccount;
import edu.bluemoon.apartments.data.ResidentLoginEventDao;
import edu.bluemoon.apartments.service.AuthService;
import edu.bluemoon.apartments.service.RememberMeService;
import edu.bluemoon.apartments.service.ResidentAccessCodeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LoginController {
    private static final String REMEMBER_COOKIE = "BM_REMEMBER";

    private final AuthService authService;
    private final ResidentLoginEventDao loginEventDao;
    private final ResidentAccessCodeService residentAccessCodeService;
    private final RememberMeService rememberMeService;

    public LoginController(
            AuthService authService,
            ResidentLoginEventDao loginEventDao,
            ResidentAccessCodeService residentAccessCodeService,
            RememberMeService rememberMeService) {
        this.authService = authService;
        this.loginEventDao = loginEventDao;
        this.residentAccessCodeService = residentAccessCodeService;
        this.rememberMeService = rememberMeService;
    }

    @GetMapping("/login")
    public String showLogin(
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {

        String token = readRememberCookie(request);
        var account = rememberMeService.authenticateCookie(token);

        if (account.isPresent()) {
            return signIn(
                    account.get(),
                    request,
                    response,
                    redirectAttributes,
                    false,
                    true);
        }

        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(defaultValue = "false") boolean rememberMe,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes,
            Model model) {

        var account = authService.authenticate(email, password);

        if (account.isEmpty()) {
            model.addAttribute("error", "Email or password is incorrect.");
            model.addAttribute("email", email);
            return "login";
        }

        return signIn(
                account.get(),
                request,
                response,
                redirectAttributes,
                rememberMe,
                false);
    }

    @PostMapping("/forgot-password")
    public String resetForgottenPassword(
            @RequestParam String email,
            @RequestParam String code,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes) {

        model.addAttribute("email", email);

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "The new passwords do not match.");
            return "forgot-password";
        }

        if (newPassword.length() < 8 || newPassword.length() > 64) {
            model.addAttribute(
                    "error",
                    "Your new password must be between 8 and 64 characters.");
            return "forgot-password";
        }

        boolean changed = residentAccessCodeService.completePasswordSetup(
                email,
                code,
                newPassword,
                "PASSWORD_RESET");

        if (!changed) {
            model.addAttribute(
                    "error",
                    "The email or reset code is invalid, expired, or already used.");
            return "forgot-password";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your password was changed. You can now sign in.");

        return "redirect:/login";
    }

    @GetMapping("/admin/login")
    public String showAdminLogin() {
        return "admin-login";
    }

    @PostMapping("/admin/login")
    public String adminLogin(
            @RequestParam String email,
            @RequestParam String employeeId,
            @RequestParam String password,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes,
            Model model) {

        var account = authService.authenticateAdmin(
                email,
                employeeId,
                password);

        if (account.isEmpty()) {
            model.addAttribute(
                    "error",
                    "Admin email, employee ID, or password is incorrect.");
            model.addAttribute("email", email);
            model.addAttribute("employeeId", employeeId);
            return "admin-login";
        }

        return signIn(
                account.get(),
                request,
                response,
                redirectAttributes,
                false,
                false);
    }

    @GetMapping("/activate-account")
    public String showActivateAccount() {
        return "activate-account";
    }

    @PostMapping("/activate-account")
    public String activateAccount(
            @RequestParam String email,
            @RequestParam String code,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes) {

        String cleanedEmail = email == null ? "" : email.trim();

        if (newPassword == null || !newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "The passwords do not match.");
            model.addAttribute("email", cleanedEmail);
            return "activate-account";
        }

        if (newPassword.length() < 8 || newPassword.length() > 64) {
            model.addAttribute(
                    "error",
                    "Your password must be between 8 and 64 characters.");
            model.addAttribute("email", cleanedEmail);
            return "activate-account";
        }

        boolean activated = residentAccessCodeService.completePasswordSetup(
                cleanedEmail,
                code,
                newPassword,
                "ACTIVATION");

        if (!activated) {
            model.addAttribute(
                    "error",
                    "The email or activation code is incorrect, expired, or already used.");
            model.addAttribute("email", cleanedEmail);
            return "activate-account";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your account is activated. You can now sign in.");

        return "redirect:/login";
    }

    @GetMapping("/forgot-password")
    public String showForgotPassword() {
        return "forgot-password";
    }

    private String signIn(
            ResidentAccount user,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes,
            boolean rememberMe,
            boolean restoringRememberedLogin) {

        HttpSession session = request.getSession(true);
        request.changeSessionId();

        session.setAttribute("userId", user.id());
        session.setAttribute("userEmail", user.email());
        session.setAttribute("userName", user.fullName());
        session.setAttribute("userRole", user.role());

        if (restoringRememberedLogin) {
            // Keep the existing valid cookie.
        } else if (rememberMe && isResident(user.role())) {
            String token = rememberMeService.createToken(user.id());
            addRememberCookie(response, request, token);
        } else {
            // An unchecked box or admin sign-in should remove any old token.
            rememberMeService.revokeToken(readRememberCookie(request));
            clearRememberCookie(response, request);
        }

        String userAgent = request.getHeader("User-Agent");

        loginEventDao.recordSuccessfulLogin(
                user.id(),
                detectDevice(userAgent),
                detectBrowser(userAgent),
                request.getRemoteAddr(),
                userAgent);

        redirectAttributes.addFlashAttribute(
                "welcomeMessage",
                "Welcome back, " + user.firstName() + "!");

        if ("super_admin".equalsIgnoreCase(user.role())) {
            return "redirect:/admin";
        }

        if ("admin".equalsIgnoreCase(user.role())) {
            return "redirect:/administrator";
        }

        return "redirect:/resident";
    }

    private boolean isResident(String role) {
        return role != null && "resident".equalsIgnoreCase(role);
    }

    private String readRememberCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }

        for (var cookie : request.getCookies()) {
            if (REMEMBER_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }

    private void addRememberCookie(
            HttpServletResponse response,
            HttpServletRequest request,
            String token) {

        String path = request.getContextPath().isBlank()
                ? "/"
                : request.getContextPath();

        ResponseCookie cookie = ResponseCookie
                .from(REMEMBER_COOKIE, token)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .path(path)
                .maxAge(Duration.ofDays(30))
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
    }

    private void clearRememberCookie(
            HttpServletResponse response,
            HttpServletRequest request) {

        String path = request.getContextPath().isBlank()
                ? "/"
                : request.getContextPath();

        ResponseCookie cookie = ResponseCookie
                .from(REMEMBER_COOKIE, "")
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .path(path)
                .maxAge(Duration.ZERO)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
    }

    private String detectDevice(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown device";
        }

        String value = userAgent.toLowerCase();

        if (value.contains("ipad")) {
            return "iPad";
        }
        if (value.contains("iphone")) {
            return "iPhone";
        }
        if (value.contains("android")) {
            return "Android device";
        }
        if (value.contains("windows")) {
            return "Windows computer";
        }
        if (value.contains("macintosh") || value.contains("mac os")) {
            return "Mac computer";
        }
        if (value.contains("linux")) {
            return "Linux computer";
        }

        return "Unknown device";
    }

    private String detectBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown browser";
        }

        String value = userAgent.toLowerCase();

        if (value.contains("edg/")) {
            return "Microsoft Edge";
        }
        if (value.contains("opr/") || value.contains("opera")) {
            return "Opera";
        }
        if (value.contains("firefox/")) {
            return "Mozilla Firefox";
        }
        if (value.contains("chrome/")) {
            return "Google Chrome";
        }
        if (value.contains("safari/")) {
            return "Safari";
        }

        return "Unknown browser";
    }

    @GetMapping("/logout")
    public String logout(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession session) {

        rememberMeService.revokeToken(readRememberCookie(request));
        clearRememberCookie(response, request);
        session.invalidate();

        return "redirect:/";
    }
}