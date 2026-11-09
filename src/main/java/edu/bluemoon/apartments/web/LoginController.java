package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.data.ResidentAccount;
import edu.bluemoon.apartments.data.ResidentLoginEventDao;
import edu.bluemoon.apartments.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LoginController {
    private final AuthService authService;
    private final ResidentLoginEventDao loginEventDao;

    public LoginController(
            AuthService authService,
            ResidentLoginEventDao loginEventDao
    ) {
        this.authService = authService;
        this.loginEventDao = loginEventDao;
    }

    @GetMapping("/login")
    public String showLogin() {
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        var account = authService.authenticate(email, password);

        if (account.isEmpty()) {
            model.addAttribute("error", "Email or password is incorrect.");
            model.addAttribute("email", email);
            return "login";
        }

        return signIn(account.get(), request, redirectAttributes);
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
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        var account = authService.authenticateAdmin(
                email,
                employeeId,
                password
        );

        if (account.isEmpty()) {
            model.addAttribute(
                    "error",
                    "Admin email, employee ID, or password is incorrect."
            );
            model.addAttribute("email", email);
            model.addAttribute("employeeId", employeeId);
            return "admin-login";
        }

        return signIn(account.get(), request, redirectAttributes);
    }

    private String signIn(
            ResidentAccount user,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();

        session.setAttribute("userId", user.id());
        session.setAttribute("userEmail", user.email());
        session.setAttribute("userName", user.fullName());
        session.setAttribute("userRole", user.role());

        String userAgent = request.getHeader("User-Agent");

        loginEventDao.recordSuccessfulLogin(
                user.id(),
                detectDevice(userAgent),
                detectBrowser(userAgent),
                request.getRemoteAddr(),
                userAgent
        );

        redirectAttributes.addFlashAttribute(
                "welcomeMessage",
                "Welcome back, " + user.firstName() + "!"
        );

        if ("super_admin".equalsIgnoreCase(user.role())) {
            return "redirect:/admin";
        }

        if ("admin".equalsIgnoreCase(user.role())) {
            return "redirect:/administrator";
        }

        return "redirect:/resident";
    }

    private String detectDevice(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown device";
        }

        String value = userAgent.toLowerCase();

        if (value.contains("ipad")) return "iPad";
        if (value.contains("iphone")) return "iPhone";
        if (value.contains("android")) return "Android device";
        if (value.contains("windows")) return "Windows computer";
        if (value.contains("macintosh") || value.contains("mac os")) {
            return "Mac computer";
        }
        if (value.contains("linux")) return "Linux computer";

        return "Unknown device";
    }

    private String detectBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown browser";
        }

        String value = userAgent.toLowerCase();

        if (value.contains("edg/")) return "Microsoft Edge";
        if (value.contains("opr/") || value.contains("opera")) return "Opera";
        if (value.contains("firefox/")) return "Mozilla Firefox";
        if (value.contains("chrome/")) return "Google Chrome";
        if (value.contains("safari/")) return "Safari";

        return "Unknown browser";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}