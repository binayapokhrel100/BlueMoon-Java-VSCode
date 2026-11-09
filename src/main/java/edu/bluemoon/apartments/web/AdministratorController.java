package edu.bluemoon.apartments.web;

import java.util.List;
import java.util.Locale;

import edu.bluemoon.apartments.data.AdminResident;
import edu.bluemoon.apartments.service.AdminService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdministratorController {
    private final AdminService adminService;

    public AdministratorController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/administrator")
    public String dashboard(HttpSession session, Model model) {
        if (!isAdministrator(session)) {
            return redirectForRole(session);
        }

        model.addAttribute("adminName", session.getAttribute("userName"));
        return "administrator-dashboard";
    }

    @GetMapping("/administrator/residents")
    public String residentSearch(
            @RequestParam(defaultValue = "") String q,
            HttpSession session,
            Model model) {
        if (!isAdministrator(session)) {
            return redirectForRole(session);
        }

        String search = q.trim().toLowerCase(Locale.ROOT);

        List<AdminResident> residents = adminService.residents().stream()
                .filter(resident -> search.isBlank()
                        || contains(resident.getFirstName(), search)
                        || contains(resident.getLastName(), search)
                        || contains(resident.getEmail(), search)
                        || contains(resident.getPhone(), search)
                        || contains(resident.getUnitNumber(), search))
                .toList();

        model.addAttribute("adminName", session.getAttribute("userName"));
        model.addAttribute("query", q);
        model.addAttribute("residents", residents);
        return "administrator-residents";
    }

    private boolean contains(String value, String search) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(search);
    }

    private boolean isAdministrator(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object role = session.getAttribute("userRole");

        return userId instanceof Number
                && "admin".equalsIgnoreCase(String.valueOf(role));
    }

    private String redirectForRole(HttpSession session) {
        Object role = session.getAttribute("userRole");

        if ("super_admin".equalsIgnoreCase(String.valueOf(role))) {
            return "redirect:/admin";
        }

        return "redirect:/admin/login";
    }
}